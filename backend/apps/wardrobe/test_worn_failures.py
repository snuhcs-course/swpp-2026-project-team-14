# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
"""Photo registration when something goes wrong: bad requests, a busy or failing AI, interrupted work, lost files."""
from datetime import timedelta
import json
from pathlib import Path
import tempfile
from unittest.mock import MagicMock, patch
from urllib.error import HTTPError, URLError
import uuid

from django.conf import settings
from django.core.files.base import ContentFile
from django.test import SimpleTestCase, TestCase, override_settings
from django.utils import timezone

from apps.users.auth import issue_token
from apps.users.models import User
from . import analysis, cutouts
from .analysis import AnalysisError
from .models import Garment, WornGeneration, WornPhoto
from .test_worn_batch import candidates, source
from .tests import attributes, envelope
from .views import ANALYSIS_SLOTS

PHOTOS = '/api/wardrobe/worn-photos/'


@override_settings(OPENROUTER_API_KEY='test-key')
class WornFailureTests(TestCase):
    def setUp(self):
        self.user = User.objects.create_user('worn_failures', 'test-password')
        _, token = issue_token(self.user)
        self.client.defaults['HTTP_AUTHORIZATION'] = f'Bearer {token}'
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        setting = override_settings(MEDIA_ROOT=directory.name)
        setting.enable()
        self.addCleanup(setting.disable)

    def upload(self, *, raw=None, kind='image/jpeg', key=None, **detect):
        with patch('apps.wardrobe.worn_detection.detect', **(detect or {'return_value': candidates()})):
            return self.client.post(PHOTOS + '?request_id=' + (key or str(uuid.uuid4())), source() if raw is None else raw,
                                    content_type=kind)

    def post(self, path, data, kind='application/json'):
        return self.client.post(path, data if isinstance(data, (str, bytes)) else json.dumps(data), content_type=kind)

    def ready_photo(self):
        photo = self.upload().json()
        return photo, f"{PHOTOS}{photo['id']}/"

    def draft(self):
        photo, path = self.ready_photo()
        item = self.post(path + 'prepare/', {'candidate_ids': [photo['candidates'][0]['id']]}).json()['items'][0]
        return item, f"/api/wardrobe/items/{item['id']}/generation/", WornGeneration.objects.get(garment_id=item['id'])

    def assertError(self, response, status, code):
        self.assertEqual((response.status_code, response.json()['error']), (status, code))

    def test_unusable_uploads_are_refused_before_any_ai_call(self):
        with patch('apps.wardrobe.worn_detection.detect') as detect:
            for status, code, kwargs in [(415, 'IMAGE_REQUIRED', {'kind': 'text/plain'}),
                                         (400, 'INVALID_REQUEST_ID', {'key': 'not-a-uuid'}),
                                         (400, 'INVALID_IMAGE', {'raw': b'not an image'})]:
                with self.subTest(code):
                    response = self.client.post(PHOTOS + '?request_id=' + kwargs.get('key', str(uuid.uuid4())),
                                                kwargs.get('raw', source()), content_type=kwargs.get('kind', 'image/jpeg'))
                    self.assertError(response, status, code)
            detect.assert_not_called()
        self.assertFalse(WornPhoto.objects.exists())

    def test_a_busy_server_says_so_and_a_failed_detection_is_kept_for_the_user(self):
        with patch.object(ANALYSIS_SLOTS, 'acquire', return_value=False):
            self.assertError(self.upload(), 429, 'AI_BUSY')
        for error, code in [(AnalysisError('AI_TIMEOUT', 504), 'AI_TIMEOUT'), (RuntimeError(), 'DETECTION_FAILED')]:
            with self.subTest(code):
                result = self.upload(side_effect=error).json()
                self.assertEqual((result['status'], result['error']), ('failed', code))
                self.assertError(self.post(f"{PHOTOS}{result['id']}/prepare/", {'candidate_ids': ['x']}), 409, 'DETECTION_NOT_READY')

    def test_detection_interrupted_by_a_restart_does_not_hang_forever(self):
        photo, path = self.ready_photo()
        WornPhoto.objects.filter(pk=photo['id']).update(status='detecting', created_at=timezone.now())
        self.assertEqual(self.client.get(path).json()['status'], 'detecting')
        WornPhoto.objects.filter(pk=photo['id']).update(created_at=timezone.now() - timedelta(minutes=4))
        self.assertEqual(self.client.get(path).json()['error'], 'DETECTION_INTERRUPTED')

    def test_photos_are_private_and_a_lost_file_is_not_a_server_error(self):
        photo, path = self.ready_photo()
        crop = f"{path}candidates/{photo['candidates'][0]['id']}/image/"
        for url in (path + 'image/', crop):
            response = self.client.get(url)
            self.assertEqual((response.status_code, response['Cache-Control']), (200, 'no-store'))
            response.close()
        self.assertError(self.client.get(f'{path}candidates/{uuid.uuid4()}/image/'), 404, 'IMAGE_NOT_FOUND')
        _, other = issue_token(User.objects.create_user('someone_else', 'test-password'))
        self.assertEqual(self.client.get(path + 'image/', HTTP_AUTHORIZATION=f'Bearer {other}').status_code, 404)
        row = WornPhoto.objects.get(pk=photo['id'])
        row.image.storage.delete(row.image.name)
        for url in (path + 'image/', crop):
            self.assertError(self.client.get(url), 404, 'IMAGE_NOT_FOUND')

    def test_malformed_selections_and_saves_change_nothing(self):
        photo, path = self.ready_photo()
        chosen = photo['candidates'][0]['id']
        for body in ({'candidate_ids': []}, {'candidate_ids': [chosen, chosen]}, {'candidate_ids': [1]}, {}, [], 'x' * 50_000):
            self.assertError(self.post(path + 'prepare/', body), 400, 'INVALID_CANDIDATES')
        self.assertError(self.post(path + 'prepare/', {'candidate_ids': [chosen]}, 'text/plain'), 400, 'INVALID_CANDIDATES')
        item = self.post(path + 'prepare/', {'candidate_ids': [chosen]}).json()['items'][0]
        row = {'id': item['id'], 'image_choice': 'crop', 'attributes': item['attributes'], 'dimensions': None, 'notes': '', 'labels': None}
        for rows in ([], [{}], [dict(row, image_choice='other')], [row]):  # the last one has no confirmed labels
            self.assertEqual(self.post(path + 'save/', {'items': rows}).status_code, 400)
        self.assertFalse(Garment.objects.filter(saved=True).exists())

    def test_a_failed_preparation_leaves_no_files_behind(self):
        photo, path = self.ready_photo()
        files = lambda: sorted(f for f in Path(settings.MEDIA_ROOT).rglob('*') if f.is_file())
        before = files()
        with patch('apps.wardrobe.worn_photo_views.WornGeneration.objects.create', side_effect=RuntimeError()):
            with self.assertRaises(RuntimeError):
                self.post(path + 'prepare/', {'candidate_ids': [photo['candidates'][0]['id']]})
        self.assertEqual(files(), before)
        self.assertFalse(Garment.objects.exists())

    def test_an_interrupted_or_unsaved_generation_can_be_tried_again(self):
        item, path, row = self.draft()
        WornGeneration.objects.filter(pk=row.pk).update(status='running', started_at=timezone.now() - timedelta(minutes=4))
        self.assertEqual(self.client.get(path).json()['error'], 'GENERATION_INTERRUPTED')
        with patch('apps.wardrobe.worn.segment', return_value=(b'segment', b'mask', False)), \
                patch('apps.wardrobe.worn.generate', return_value=(source(), None)), \
                patch('apps.wardrobe.worn_views.ContentFile', side_effect=OSError('disk full')):
            result = self.post(path, {'request_id': str(uuid.uuid4())}).json()
        self.assertEqual((result['status'], result['error']), ('failed', 'GENERATION_STORAGE_FAILED'))
        self.assertError(self.post(path, {'request_id': 'x'}), 400, 'INVALID_GENERATION_REQUEST')

    def test_a_review_needs_a_valid_choice_and_a_finished_photo(self):
        item, path, row = self.draft()
        path = f"/api/wardrobe/items/{item['id']}/review/"
        self.assertError(self.post(path, {'choice': 'maybe'}), 400, 'INVALID_REVIEW')
        self.assertError(self.post(path, {'choice': 'generated'}), 409, 'GENERATION_NOT_READY')
        WornGeneration.objects.filter(pk=row.pk).update(status='running')
        self.assertError(self.post(path, {'choice': 'crop'}), 409, 'REVIEW_NOT_AVAILABLE')

    def test_comparison_photos_are_served_only_when_they_exist(self):
        item, _, row = self.draft()
        path = f"/api/wardrobe/items/{item['id']}/worn-image/"
        shown = self.client.get(path + 'original/')
        self.assertEqual((shown.status_code, shown['Cache-Control']), (200, 'no-store'))
        shown.close()
        self.assertError(self.client.get(path + 'candidate/'), 404, 'IMAGE_NOT_FOUND')
        self.assertError(self.client.get(path + 'other/'), 404, 'IMAGE_NOT_FOUND')
        row.original.storage.delete(row.original.name)
        self.assertError(self.client.get(path + 'original/'), 404, 'IMAGE_NOT_FOUND')


class CutoutFailureTests(TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        setting = override_settings(MEDIA_ROOT=directory.name)
        setting.enable()
        self.addCleanup(setting.disable)
        self.owner = User.objects.create_user('cutout_failures', 'test-password')

    def garment(self, **values):
        return Garment.objects.create(user=self.owner, attributes=attributes(), image=ContentFile(source(), name='a.jpg'),
                                      **{'saved': True, **values})

    def code(self, garment, **kwargs):
        with self.assertRaises(AnalysisError) as error:
            cutouts.ensure_cutout(garment, **kwargs)
        return error.exception.code

    def test_drafts_oversized_photos_and_a_busy_job_are_refused(self):
        self.assertEqual(self.code(self.garment(saved=False)), 'IMAGE_TARGET_UNCLEAR')
        garment = self.garment()
        with patch.object(cutouts, 'MAX_IMAGE_BYTES', 10):
            self.assertEqual(self.code(garment), 'IMAGE_TOO_LARGE')
        job = cutouts._jobs[uuid.UUID(str(garment.pk)).int % len(cutouts._jobs)]
        with job:
            self.assertEqual(self.code(garment, wait=.01), 'SEGMENTATION_BUSY')

    @patch('apps.wardrobe.cutouts.render', return_value=b'png')
    def test_a_lost_cutout_is_made_again_and_one_for_a_deleted_garment_is_dropped(self, render):
        garment = self.garment()
        cutouts.ensure_cutout(garment)
        garment.cutout.storage.delete(garment.cutout.name)
        self.assertEqual(cutouts.ensure_cutout(garment), b'png')
        self.assertEqual(render.call_count, 2)
        doomed = self.garment()

        def deleted_meanwhile(*_):
            Garment.objects.filter(pk=doomed.pk).delete()
            return b'png'
        render.side_effect = deleted_meanwhile
        cutouts.ensure_cutout(doomed)
        self.assertFalse(doomed.cutout.storage.exists(doomed.cutout.name))

    @patch('apps.wardrobe.cutouts.close_old_connections')
    def test_the_background_job_logs_failures_instead_of_raising(self, _):
        for error, level in ((AnalysisError('IMAGE_TARGET_UNCLEAR', 422), 'INFO'), (RuntimeError(), 'ERROR')):
            garment = self.garment()  # an unclear photo is remembered, so each case needs its own garment
            with patch('apps.wardrobe.cutouts.render', side_effect=error), self.assertLogs('apps.wardrobe.cutouts', level):
                cutouts._run(garment.pk)
        cutouts._run(uuid.uuid4())  # already deleted


class VisionRequestFailureTests(SimpleTestCase):
    def code(self, call, *args, **kwargs):
        with self.assertRaises(AnalysisError) as error:
            call(*args, **kwargs)
        return error.exception.code

    def test_network_failures_have_safe_codes(self):
        for error, code in [(TimeoutError(), 'AI_TIMEOUT'), (URLError(TimeoutError()), 'AI_TIMEOUT'),
                            (URLError('down'), 'AI_UNAVAILABLE'), (ConnectionResetError(), 'AI_UNAVAILABLE'),
                            (HTTPError('u', 429, '', {}, None), 'AI_RATE_LIMITED'), (HTTPError('u', 500, '', {}, None), 'AI_PROVIDER_ERROR')]:
            opener = MagicMock()
            opener.open.side_effect = error
            with self.subTest(code), patch('apps.wardrobe.analysis.build_opener', return_value=opener):
                self.assertEqual(self.code(analysis._send_request, MagicMock()), code)

    def test_unusable_images_settings_and_replies_are_refused(self):
        self.assertEqual(self.code(analysis.prepare_image, b''), 'INVALID_IMAGE')
        with patch.object(analysis, 'MAX_IMAGE_PIXELS', 10):
            self.assertEqual(self.code(analysis.prepare_image, source()), 'IMAGE_TOO_LARGE')
        self.assertEqual(self.code(analysis.analyze_image, source(), ''), 'AI_NOT_CONFIGURED')
        self.assertEqual(self.code(analysis.analyze_image, source(), 'key', target_category='hat'), 'INVALID_TARGET')
        with patch('apps.wardrobe.analysis.model_name', return_value=''):
            self.assertEqual(self.code(analysis.analyze_image, source(), 'key'), 'AI_MODEL_UNAVAILABLE')
        for reply in (b'[]', b'{"choices": []}', b'x' * (analysis.MAX_RESPONSE_BYTES + 1), envelope({'image_status': 'other', 'attributes': None}),
                      envelope({'image_status': 'unclear', 'attributes': {}})):
            self.assertEqual(self.code(analysis._parse_response, reply), 'AI_INVALID_RESPONSE')
