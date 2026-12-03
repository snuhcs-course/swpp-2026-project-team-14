# AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
"""The clothing segmentation and everything built on it, with a stand-in for the ONNX model."""
from decimal import Decimal
import hashlib
from io import BytesIO, StringIO
import json
from pathlib import Path
import tempfile
from types import SimpleNamespace
from unittest.mock import MagicMock, patch
from urllib.error import URLError

from django.core.management import CommandError, call_command
from django.test import SimpleTestCase, override_settings
import numpy as np
from PIL import Image

from apps.fittings import person
from . import cutouts, landmarks, worn
from .analysis import AnalysisError

TOP, PANTS, HAIR, FACE, LEG = 4, 6, 2, 11, 12


def photo(size=(300, 400), colour='#804020'):
    output = BytesIO()
    Image.new('RGB', size, colour).save(output, 'JPEG')
    return output.getvalue()


class FakeModel:
    """Answers like SegFormer: 18 label planes, with the given label in each (top, bottom, left, right) box."""
    def __init__(self, *boxes):
        self.planes = np.zeros((18, 100, 100), np.float32)
        self.planes[0] = .5
        for label, top, bottom, left, right in boxes:
            self.planes[label, top:bottom, left:right] = 1

    def get_inputs(self):
        return [SimpleNamespace(name='pixel_values')]

    def run(self, _, inputs):
        assert inputs['pixel_values'].shape == (1, 3, 512, 512)
        return [self.planes[None]]


def model(*boxes):
    return patch('apps.wardrobe.worn.segmenter', return_value=FakeModel(*boxes))


class SegmentTests(SimpleTestCase):
    def code(self, call, *args):
        with self.assertRaises(AnalysisError) as error:
            call(*args)
        return error.exception.code

    def test_only_the_selected_garment_is_cut_out(self):
        with model((TOP, 20, 50, 20, 80), (PANTS, 50, 90, 20, 80)):
            segmented, mask, partly_hidden = worn.segment(photo(), {'category': 'bottom', 'subcategory': 'jeans'})
        mask = Image.open(BytesIO(mask))
        self.assertEqual(mask.size, (300, 400))
        left, top, right, bottom = mask.getbbox()
        self.assertTrue(abs(top - 200) < 8 and abs(bottom - 360) < 8, mask.getbbox())
        self.assertEqual(Image.open(BytesIO(segmented)).size, (right - left, bottom - top))
        self.assertFalse(partly_hidden)

    def test_a_garment_with_large_gaps_is_marked_as_partly_hidden(self):
        with model((TOP, 10, 90, 10, 25), (TOP, 10, 25, 10, 90)):
            self.assertTrue(worn.segment(photo(), {'category': 'top'})[2])

    def test_a_photo_without_the_garment_or_a_failing_model_has_its_own_error(self):
        with model((HAIR, 0, 20, 0, 100)):
            self.assertEqual(self.code(worn.segment, photo(), {'category': 'top'}), 'IMAGE_TARGET_UNCLEAR')
        with patch('apps.wardrobe.worn.segmenter', side_effect=RuntimeError('no memory')):
            self.assertEqual(self.code(worn.segment, photo(), {'category': 'top'}), 'SEGMENTATION_FAILED')

    def test_a_missing_or_altered_model_file_is_never_loaded(self):
        worn.segmenter.cache_clear()
        self.addCleanup(worn.segmenter.cache_clear)
        with tempfile.TemporaryDirectory() as directory, patch('onnxruntime.InferenceSession') as load:
            path = Path(directory) / 'model.onnx'
            self.assertEqual(self.code(worn.segmenter, str(path)), 'SEGMENTATION_NOT_CONFIGURED')
            path.write_bytes(b'altered')
            self.assertEqual(self.code(worn.segmenter, str(path)), 'SEGMENTATION_MODEL_INVALID')
            load.assert_not_called()
            with patch.object(worn, 'MODEL_SHA256', hashlib.sha256(b'altered').hexdigest()):
                self.assertIs(worn.segmenter(str(path)), load.return_value)

    def test_the_display_cutout_uses_the_same_model(self):
        image = Image.open(BytesIO(photo()))
        with model((TOP, 20, 80, 20, 80), (FACE, 0, 15, 40, 60)):
            mask = cutouts.clothing_mask(image, {'category': 'top', '_display_source': 'direct'})
        self.assertEqual(mask.size, image.size)
        self.assertEqual(mask.getpixel((150, 200)), 255)
        self.assertEqual(mask.getpixel((150, 20)), 0)  # the face is not clothing


class StudioPhotoTests(SimpleTestCase):
    def picture(self, background, garment, box=(60, 60, 140, 160)):
        image = Image.new('RGB', (200, 220), background)
        image.paste(garment, box)
        return image

    def test_the_colour_shortcut_is_only_for_a_clear_garment_on_a_light_even_backdrop(self):
        mask = cutouts.contrast_mask(self.picture('white', '#202020'))
        self.assertEqual(mask.getbbox(), (60, 60, 140, 160))
        for name, image in {
            'dark backdrop': self.picture('#303030', 'white'),
            'coloured backdrop': self.picture('#ffc8b4', 'black'),
            'pale garment': self.picture('white', '#d8d8d8'),
            'tiny garment': self.picture('white', 'black', (90, 90, 100, 100)),
        }.items():
            with self.subTest(name):
                self.assertIsNone(cutouts.contrast_mask(image))
        two = self.picture('white', 'black', (10, 60, 80, 160))
        two.paste('black', (120, 60, 190, 160))
        self.assertIsNone(cutouts.contrast_mask(two))  # two separate pieces are not one garment
        uneven = self.picture('white', 'black')
        uneven.paste('#606060', (0, 0, 200, 40))
        self.assertIsNone(cutouts.contrast_mask(uneven))

    def test_refining_keeps_the_mask_on_a_busy_background_or_without_a_garment(self):
        noise = Image.fromarray(np.random.default_rng(1).integers(0, 255, (120, 100, 3), np.uint8))
        mask = Image.new('L', noise.size, 255)
        self.assertIs(cutouts.refine_on_plain_backdrop(noise, mask), mask)
        empty = Image.new('L', (200, 220))
        self.assertIs(cutouts.refine_on_plain_backdrop(self.picture('white', 'black'), empty), empty)

    def test_a_photo_with_almost_no_garment_is_refused(self):
        thin = Image.new('L', (200, 220))
        thin.paste(255, (0, 0, 200, 4))
        thin.paste(255, (0, 0, 4, 220))
        with patch('apps.wardrobe.cutouts.clothing_mask', return_value=thin), self.assertRaises(AnalysisError) as error:
            output = BytesIO()
            self.picture('white', 'black').save(output, 'PNG')
            cutouts.render(output.getvalue(), {'category': 'top', '_display_source': 'worn_crop'})
        self.assertEqual(error.exception.code, 'IMAGE_TARGET_UNCLEAR')


@override_settings(OPENROUTER_API_KEY='test-key')
class GeneratedPhotoTests(SimpleTestCase):
    """No request leaves the machine: the opener is replaced."""
    def generate(self, body=None, error=None):
        response = MagicMock()
        response.__enter__.return_value.read.return_value = body
        opener = MagicMock()
        opener.open.side_effect = error
        opener.open.return_value = response
        with patch('apps.wardrobe.worn.build_opener', return_value=opener):
            return worn.generate(photo(), b'segment', b'mask', {'category': 'top'})

    def reply(self, usage):
        import base64
        return json.dumps({'data': [{'b64_json': base64.b64encode(photo()).decode()}], 'usage': usage}).encode()

    def test_an_unusable_price_is_left_empty_but_the_photo_is_kept(self):
        self.assertEqual(self.generate(self.reply({'cost': .039}))[1], Decimal('.039'))
        for usage in ({}, {'cost': -1}, {'cost': 'NaN'}, {'cost': 'free'}):
            with self.subTest(usage):
                image, cost = self.generate(self.reply(usage))
                self.assertIsNone(cost)
                self.assertTrue(image)

    def test_provider_failures_have_safe_codes(self):
        cases = [('GENERATION_TIMEOUT', {'error': TimeoutError()}), ('GENERATION_UNAVAILABLE', {'error': URLError('down')}),
                 ('GENERATION_UNAVAILABLE', {'error': ConnectionResetError()}),
                 ('GENERATION_INVALID_IMAGE', {'body': b'x' * (16 * 1024 * 1024 + 1)}),
                 ('GENERATION_INVALID_IMAGE', {'body': b'{"data": []}'}), ('GENERATION_INVALID_IMAGE', {'body': b'not json'})]
        for code, kwargs in cases:
            with self.subTest(code), self.assertRaises(AnalysisError) as error:
                self.generate(**kwargs)
            self.assertEqual(error.exception.code, code)

    @override_settings(OPENROUTER_API_KEY='')
    def test_without_a_key_nothing_is_requested(self):
        with patch('apps.wardrobe.worn.build_opener') as opener, self.assertRaises(AnalysisError) as error:
            worn.generate(photo(), b'segment', b'mask', {'category': 'top'})
        self.assertEqual(error.exception.code, 'GENERATION_NOT_CONFIGURED')
        opener.assert_not_called()


class FittingPhotoTests(SimpleTestCase):
    def test_the_photo_decides_whether_a_fitting_may_start(self):
        person_boxes = [(HAIR, 0, 8, 40, 60), (FACE, 8, 20, 40, 60), (TOP, 20, 50, 30, 70), (PANTS, 50, 80, 30, 70)]
        with model(*person_boxes, (LEG, 80, 98, 35, 65)):
            self.assertIsNone(person.check(photo(), True))
        with model((HAIR, 0, 8, 40, 60), (FACE, 8, 20, 40, 60), (TOP, 20, 100, 10, 90)):
            self.assertIsNone(person.check(photo(), False))
            self.assertEqual(person.check(photo(), True), 'FULL_BODY_REQUIRED')
        with model((TOP, 10, 90, 10, 90)):
            self.assertEqual(person.check(photo(), False), 'PERSON_REQUIRED')

    def test_a_check_that_cannot_run_never_blocks_a_fitting(self):
        with patch('apps.wardrobe.worn.segmenter', side_effect=AnalysisError('SEGMENTATION_NOT_CONFIGURED', 503)):
            self.assertIsNone(person.check(photo(), True))
        with patch('apps.wardrobe.worn.segmenter', side_effect=RuntimeError()), self.assertLogs('apps.fittings.person', 'ERROR'):
            self.assertIsNone(person.check(photo(), True))


class LandmarkModelTests(SimpleTestCase):
    def load(self, directory, *, revision=landmarks.MODEL_REVISION, digest=None, shape=(1, 294, 96, 72)):
        Path(directory, 'hrnet.onnx').write_bytes(b'weights')
        Path(directory, 'manifest.json').write_text(json.dumps(
            {'sha256': digest or hashlib.sha256(b'weights').hexdigest(), 'revision': revision}), encoding='utf-8')
        loaded = MagicMock()
        loaded.get_inputs.return_value = [SimpleNamespace(shape=[1, 3, 384, 288])]
        loaded.get_outputs.return_value = [SimpleNamespace(shape=list(shape))]
        with override_settings(WARDROBE_MODEL_DIR=directory), patch.object(landmarks, '_session', None), \
                patch('onnxruntime.InferenceSession', return_value=loaded):
            return landmarks.session() is loaded and landmarks.session() is loaded

    def test_only_the_expected_model_is_used(self):
        with tempfile.TemporaryDirectory() as directory:
            self.assertTrue(self.load(directory))
            for wrong in ({'revision': 'other'}, {'digest': '0' * 64}, {'shape': (1, 10, 96, 72)}):
                with self.subTest(wrong), self.assertRaises(AnalysisError) as error:
                    self.load(directory, **wrong)
                self.assertEqual(error.exception.code, 'LANDMARK_NOT_CONFIGURED')


class PrepareModelCommandTests(SimpleTestCase):
    def run_command(self, path, content, expected):
        response = MagicMock()
        response.__enter__.return_value = BytesIO(content)
        output = StringIO()
        command = 'apps.wardrobe.management.commands.prepare_worn_model.'
        with override_settings(WORN_SEGMENTATION_MODEL=path), patch(command + 'MODEL_SHA256', hashlib.sha256(expected).hexdigest()), \
                patch(command + 'urlopen', return_value=response) as download:
            call_command('prepare_worn_model', stdout=output)
        return output.getvalue(), download

    def test_the_model_is_downloaded_once_and_verified(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / 'models' / 'worn.onnx'
            self.assertIn('downloaded and verified', self.run_command(path, b'weights', b'weights')[0])
            self.assertEqual(path.read_bytes(), b'weights')
            message, download = self.run_command(path, b'weights', b'weights')
            self.assertIn('already verified', message)
            download.assert_not_called()

    def test_a_wrong_download_leaves_the_existing_model_alone(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / 'worn.onnx'
            path.write_bytes(b'old')
            with self.assertRaises(CommandError):
                self.run_command(path, b'tampered', b'weights')
            self.assertEqual(path.read_bytes(), b'old')
