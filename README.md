# StyleMate – AI Fashion Partner · Iteration 5 Demo

SWPP 2026 Fall · Team 14 ([Hyeon U Jeong](https://github.com/jhu-01), [Dongkun Moon](https://github.com/moondongkun), [Kihwan Kim](https://github.com/LOV-ING-U), [Juhyeon Choi](https://github.com/cheeze-hyeon))

StyleMate is an Android app that uses the user's wardrobe, body profile and preferences to suggest outfits. Iteration 5 improves outfit browsing, recommendation and chat feedback, virtual fitting, release connectivity and beta-test instrumentation.

This submission uses `main` at [`bf0a63a`](https://github.com/snuhcs-course/swpp-2026-project-team-14/commit/bf0a63a480afbcf00a23f5d66d783b62a64716d4), refreshed on **4 December 2026** after [PR #158](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/158). App version: **0.2.5** (`versionCode 7`). Submission branch: `iteration-5-demo`; tracking issue: [#159](https://github.com/snuhcs-course/swpp-2026-project-team-14/issues/159).

## Demo video

The Iteration 5 recording has not been attached yet. **Try the demo** below describes the current walkthrough.

---

## What this demo demonstrates

### Features implemented

- **Accounts and profiles:** required sign-in, account-owned wardrobes and outfits, and onboarding through style preferences, body analysis and initial wardrobe registration. Front/side photos and height produce measurements with editable values and measurement-based frame/silhouette guidance.
- **Photo wardrobe and try-off:** select up to five garment-only or one-person outfit photos, analyse them sequentially, and review/save the selected garments together. Generate standalone garment images, preserve unfinished drafts and confirm photo replacement. Browse the hanging wardrobe, adjust the card grid, search/filter items and open garment details. AR/manual measurement is a separate registration path.
- **Outfit recommendations and Codi Book:** weather-aware outfits from owned garments, alternatives with explanations, refresh, feedback and saved outfits. Start a recommendation from a selected garment to keep it included.
- **Conversational editing and saving:** keep selected garments locked, send conditions or a free-text request, and read the reason for the change. Ask chat to save the current outfit, or combine an edit and save request. Place/date requests use forecast context when available.
- **Matching and wardrobe analysis:** find partners for one garment or identify missing items across the wardrobe, inspect supporting owned garments and open Musinsa searches.
- **Virtual fitting:** use a gallery photo or let the app select a body-matched reference from 49 bundled photos covering male/female height and build variations, follow generation progress, reopen the result and save it to the gallery. Completion notifications follow the user's setting and permission.
- **Connection recovery:** consistent offline/server-unavailable messages, retry actions and connectivity-aware reloads.
- **Beta evaluation:** feature timing, failures, outfit duplicates, satisfaction prompts and crash/ANR diagnostics support the beta evaluation.

### Major progress made during Iteration 5

| Area | Iteration 4 | Iteration 5 |
| --- | --- | --- |
| Release and connectivity | School HTTP endpoint used by debug builds | Release HTTP exception limited to the school host, gateway verification, version 0.2.5 and connection-recovery screens ([#88](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/88), [#90](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/90), [#134](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/134), [#146](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/146)) |
| Account data flow | Required sign-in with legacy guest-import code retained | Account-based onboarding, removed guest import, and preservation of completed onboarding and unfinished registration work ([#96](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/96), [#151](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/151), [#156](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/156)) |
| Recommendations and chat | Outfit alternatives, edits and saving | Less repetition, immediate explanations, duplicate-save prevention and natural-language outfit saving ([#94](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/94), [#137](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/137)) |
| Photo registration | One source photo at a time | Up to five photos, sequential analysis, combined garment review/save and explicit draft-replacement confirmation ([#136](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/136), [#151](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/151), [#156](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/156)) |
| Body profile | Measurements and short insights | Measurement-based frame/silhouette guidance, practical styling examples and validated measurement editing ([#136](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/136), [#138](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/138), [#140](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/140)) |
| Wardrobe and outfit UI | Monochrome cards and garment browsing | Hanging wardrobe rail, background-free cutouts, styled layouts and press-to-spread outfit previews ([#107](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/107), [#109](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/109), [#112](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/112), [#125](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/125)) |
| Context and selection | General recommendations and region selection | Recommendations anchored to a selected garment, searchable map-based regions and corrected same-name place selection ([#118](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/118), [#125](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/125), [#127](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/127)) |
| Virtual fitting | Background generation and result viewing | Progress stages, scan-reveal loading, input checks, retry/result handling, parallel garment-photo downloads and 49 bundled body references ([#98](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/98), [#114](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/114), [#116](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/116), [#143](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/143)) |
| Beta evaluation and reliability | Regression tests and evaluation scripts | Usage metrics and CSV exports, satisfaction prompts, crash/ANR diagnostics, server alerts and daily-backup configuration ([#100](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/100), [#104](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/104), [#111](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/111), [#120](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/120)) |
| Regression hardening | Existing UI and API checks | Stabilized keyboard-dependent tests, safe handling of unreadable recommendation/weather replies, and expanded backend failure/body-result coverage ([#148](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/148), [#150](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/150), [#154](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/154), [#156](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/156)) |

Known limitations in this demo:
- Vision, free-text chat and image generation need server-side provider credentials, internet access and available credit. Image generation can take tens of seconds.
- Fitting jobs use a process-local queue; restarting the backend can interrupt unfinished jobs.
- The deployed API uses the school HTTP exception. Release builds block other cleartext destinations.
- Automatic cutouts can reject unclear original-photo crops with `IMAGE_TARGET_UNCLEAR`, leaving a missing outfit preview while the original image remains stored; see the [recorded preview issue](https://github.com/snuhcs-course/swpp-2026-project-team-14/releases/tag/v0.2.5).
- Physical AR measurement requires an ARCore-supported phone. The validation below used an emulator for app interactions.

---

## How to run the demo

### Environment we used

| Component | Environment |
| --- | --- |
| OS | Windows 11 |
| Android development | Android Studio, SDK platform 36, build tools 36.0.0 |
| Java and build | JDK 21, Gradle wrapper 9.3.1, AGP 9.1.1 |
| App testing / supported OS | API 35 x86_64 emulator in current CI; API 36 in the earlier local walkthrough; minimum Android 8.0 (API 26) |
| Backend | Python 3.12, Django 5.2.17, MySQL 8.4, ONNX Runtime and MediaPipe; CPU execution |
| Deployment | Docker/Gunicorn, K3s and Argo CD on the school server |
| External APIs | OpenRouter for vision/chat/image generation; Open-Meteo for weather; Nominatim/OpenStreetMap for place search |

An Android phone or emulator is sufficient for the main walkthrough. Allow camera access when taking photos; calendar and notification permissions are used by their corresponding features. Models run on the backend, so the phone does not need a model download or dedicated GPU.

### Option A: use the deployed server

Store page: [StyleMate on ONE store](https://m.onestore.co.kr/v2/ko-kr/app/0001012451). The published [v0.2.5 package](https://github.com/snuhcs-course/swpp-2026-project-team-14/releases/tag/v0.2.5) corresponds to the 3 December source `8807ddf`. Use this branch or the current main CI APK for the updated submission, including the features integrated in PR #158:

1. Clone the submission branch and open `frontend/` in Android Studio:

   ```powershell
   git clone --branch iteration-5-demo --single-branch https://github.com/snuhcs-course/swpp-2026-project-team-14.git
   cd swpp-2026-project-team-14
   ```

2. Install SDK platform 36 and build tools 36.0.0. Let Android Studio create `frontend/local.properties` with your SDK path. Build from `frontend/`, explicitly selecting the school API:

   ```powershell
   cd frontend
   .\gradlew.bat -Pstylemate.apiBaseUrl=http://swpp26t14.147-46-242-169.sslip.io assembleDebug
   ```

3. Start an Android emulator or connect an unlocked USB-debugging phone, then install:

   ```powershell
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

The application ID is `com.swpp.stylemate`. A CI-built debug APK is also available from [the current main Frontend CI run](https://github.com/snuhcs-course/swpp-2026-project-team-14/actions/runs/47298602309), under `stylemate-debug-apk`.

The API is `http://swpp26t14.147-46-242-169.sslip.io`; its health endpoint returns `{"status":"ok"}`. The app verifies the school's gateway before API calls. The hosted backend follows deployment of `main`; option B runs this snapshot's backend locally. Rebuild after changing the API address.

### Option B: run everything locally

**1. Start the backend** (PowerShell, from the repository root)

Prepare a MySQL database and application user, then create the Python environment:

```powershell
cd backend
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Fill in `backend/.env`: `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `DJANGO_SECRET_KEY` and `OPENROUTER_API_KEY`. Set `CHAT_PROVIDER=openrouter`. Set `DJANGO_ALLOWED_HOSTS` for the address you use; the example already lists localhost, 127.0.0.1 and 10.0.2.2. Keep credentials out of Git. Authentication and account-owned service data require MySQL.

Prepare the pose and clothing-segmentation models:

```powershell
New-Item -ItemType Directory -Force models | Out-Null
curl.exe --fail -L -o models/pose_landmarker_heavy.task https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_heavy/float16/latest/pose_landmarker_heavy.task
if ((Get-FileHash models/pose_landmarker_heavy.task -Algorithm SHA256).Hash.ToLowerInvariant() -ne '64437af838a65d18e5ba7a0d39b465540069bc8aae8308de3e318aad31fcbc7b') { throw 'Pose model checksum mismatch' }
.\.venv\Scripts\python.exe manage.py prepare_worn_model
```

Export the garment landmark model in a separate environment:

```powershell
py -3.12 -m venv private/model-export-venv
.\private\model-export-venv\Scripts\python.exe -m pip install torch==2.6.0 --index-url https://download.pytorch.org/whl/cpu
.\private\model-export-venv\Scripts\python.exe -m pip install onnx==1.19.0
.\private\model-export-venv\Scripts\python.exe scripts/prepare_landmarks.py
```

The model scripts download pinned weights and verify checksums. Recommendation models are included; the original K-Fashion dataset is unnecessary for execution. Initial model downloads and export need extra time and disk space.

```powershell
.\.venv\Scripts\python.exe manage.py migrate
$env:DJANGO_DEBUG = '1'
.\.venv\Scripts\python.exe manage.py runserver 127.0.0.1:8000 --noreload
```

Keep the server terminal open and check `http://127.0.0.1:8000/healthz/`. The [Dockerfile](backend/Dockerfile) prepares the models during image build. See [backend setup](backend/README.md), [wardrobe development](docs/wardrobe/local-development.md) and [deployment](docs/deployment/school-cpu.md) for database, model and storage details.

**2. Run the app**

Set the debug API address in `frontend/local.properties`, or pass `-Pstylemate.apiBaseUrl=...` when building:

| Connection | API base URL |
| --- | --- |
| Android emulator | `http://10.0.2.2:8000` |
| USB phone with reverse forwarding | `http://127.0.0.1:8000` |

For USB, run this in another terminal and repeat it after reconnecting:

```powershell
adb -d reverse tcp:8000 tcp:8000
```

Build and install as in option A, using the local API address. USB reverse must remain active for the phone to reach the PC's loopback address.

### Try the demo

Prepare **four photos**: a front and side photo of the same person, plus two outfit photos with different tops and bottoms; one outfit can include an open coat. Have the person's height ready. The front photo can be reused for fitting, or choose a bundled virtual model.

1. **Register/sign in:** create an account and choose fit and mood preferences. Continue through body analysis and first-garment registration during onboarding. Existing accounts with saved clothes can proceed to Home.
2. **Body profile:** enter height and select front/side photos, analyse and review the measurements and frame/silhouette guidance. Confirm valid edits if needed. The current new-account onboarding continues through this step.
3. **Add clothes:** during onboarding, or through **옷장 → 등록하기 → 사진으로 등록**, select the two outfit photos together (up to five source photos are supported), review the detected clothes and save the selected garments. Aim for two tops, two bottoms and one outerwear item. Test replacement/retry controls with the visible draft confirmation if desired.
4. **Home and Codi Book:** inspect the recommended outfit, swipe between alternatives, read its explanation, refresh and save. Open the Codi Book to check the saved entry.
5. **Chat:** open **대화로 수정하기**, lock the bottom and request `하의는 그대로 두고 상의를 더 밝게 바꿔줘`. Check the changed top, retained bottom and explanation, then request `이 코디 저장해줘` and check the Codi Book.
6. **Garment-based recommendations and matching:** open a garment and request an outfit including it. Also inspect its matching suggestions and the wardrobe analysis, then open a Musinsa search. Overall wardrobe analysis needs at least four garments including a top and bottom.
7. **Virtual fitting:** from an outfit, open **가상 피팅**, choose a gallery photo or let the app select a body-matched reference from the 49 bundled presets. Enter gender/height/weight when requested, follow progress and save the generated result to the gallery.
8. **Account navigation:** open **MY → 계정 설정 → 로그아웃**, confirm and check that the login screen returns.

### Tests

From the repository root (PowerShell):

```powershell
cd backend
.\.venv\Scripts\python.exe -m pytest -q
.\.venv\Scripts\python.exe manage.py test apps.users apps.wardrobe apps.outfits apps.fittings apps.usage --settings=config.test_settings --noinput
.\.venv\Scripts\python.exe manage.py makemigrations --check --dry-run --settings=config.test_settings
cd ..\frontend
.\gradlew.bat -Pstylemate.apiBaseUrl=http://swpp26t14.147-46-242-169.sslip.io assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
.\gradlew.bat assembleRelease
```

Latest recorded CI results, **4 December 2026**: [Backend CI](https://github.com/snuhcs-course/swpp-2026-project-team-14/actions/runs/47298602304) and [Frontend CI](https://github.com/snuhcs-course/swpp-2026-project-team-14/actions/runs/47298602309), both successful.

| Check | Result |
| --- | --- |
| Android builds | Debug, AndroidTest and Release builds passed |
| Android JVM tests | 504/504 passed, no failures or skips |
| Backend | 393 pytest cases passed, 1 model-file-dependent case skipped; 365 Django tests passed: 758 passes in total |
| Container checks | Production-image model loading/inference and health checks passed |
| Migrations | No changes detected |
| Selected device tests | 48/48 passed on the API 35 emulator, no failures or skips |
| Release network policy | 3/3 passed on a non-debuggable release APK signed with a temporary test key |

These CI runs checked out `bbee0cc`; its app and backend sources match this branch's `bf0a63a` baseline. The difference is the deployment-image reference in `infra/apps/backend.yaml`. The 48 device cases are the selected `PhotoFittingTest`, `UsageDisplayTest`, `HomeRegionSelectionTest`, `FittingWorkerTest`, `FittingFlowTest` and `StabilityDeviceTest` suites. They are separate from broader manual device runs.

Automated backend tests use isolated SQLite and controlled provider responses. The skipped pytest smoke test requires a pose-model file in the checkout; the separate Docker image job passed its model checks.

**Earlier live walkthrough — 3 December 2026, source `a327430`:** a new test account and synthetic UAT photos were used on the school server for account/profile operations, five-garment registration, one real try-off generation, body analysis, recommendations, locked chat editing, outfit saving, virtual fitting and gallery saving. This is historical evidence for the earlier snapshot; the latest-source results above come from CI. Physical AR and real-person measurement accuracy have separate evaluation requirements.

---

## Repository layout

| Path | Contents |
| --- | --- |
| `frontend/` | Android screens, repositories, stores and tests |
| `backend/` | Django API, body analysis, recommendation models, wardrobe and fitting services |
| `backend/eval/` | Fixed AI evaluation cases, rubrics and results |
| `backend/loadtest/` | Recommendation API load-test scripts |
| `infra/` | Kubernetes manifests managed by Argo CD |
| `docs/` | Design, API, development, deployment and screenshot assets |

Requirements, design and testing documents are on the [GitHub Wiki](https://github.com/snuhcs-course/swpp-2026-project-team-14/wiki). The [main snapshot README](https://github.com/snuhcs-course/swpp-2026-project-team-14/blob/bf0a63a480afbcf00a23f5d66d783b62a64716d4/README.md#apis-and-ai-models) lists API, model and dataset sources. Original project code uses the [MIT License](LICENSE); third-party components retain their own terms.
