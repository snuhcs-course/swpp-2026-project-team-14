# StyleMate – AI Fashion Partner · Iteration 5 Demo

SWPP 2026 Fall · Team 14 ([Hyeon U Jeong](https://github.com/jhu-01), [Dongkun Moon](https://github.com/moondongkun), [Kihwan Kim](https://github.com/LOV-ING-U), [Juhyeon Choi](https://github.com/cheeze-hyeon))

StyleMate is an Android app that uses the user's wardrobe, body profile and preferences to suggest outfits. Iteration 5 improves outfit browsing, recommendation and chat feedback, virtual fitting, release connectivity and beta-test instrumentation.

This submission uses `main` at [`a327430`](https://github.com/snuhcs-course/swpp-2026-project-team-14/commit/a327430a4bb68ffc4808472d022986944db7c8f6), verified on 3 December 2026. App version: **0.2.4** (`versionCode 6`). Submission branch: `iteration-5-demo`; tracking issue: [#144](https://github.com/snuhcs-course/swpp-2026-project-team-14/issues/144).

## Demo video

The Iteration 5 recording has not been attached yet. **Try the demo** below describes the current walkthrough.

---

## What this demo demonstrates

### Features implemented

- **Accounts and profiles:** required sign-in, account-owned wardrobes and outfits, style preferences, and optional body measurements from front/side photos and height.
- **Photo wardrobe and try-off:** identify garments in a garment-only photo or a photo of one person, select garments, generate standalone images, review attributes and save. Browse the hanging wardrobe, search/filter items and open garment details. AR/manual measurement is a separate registration path.
- **Outfit recommendations and Codi Book:** weather-aware outfits from owned garments, alternatives with explanations, refresh, feedback and saved outfits. Start a recommendation from a selected garment to keep it included.
- **Conversational editing:** keep selected garments locked, send conditions or a free-text request, read the reason for the change and save the result. Place/date requests use forecast context when available.
- **Matching and wardrobe analysis:** find partners for one garment or identify missing items across the wardrobe, inspect supporting owned garments and open Musinsa searches.
- **Virtual fitting:** use a gallery photo or a built-in body-matched model, follow generation progress, reopen the result and save it to the gallery. Completion notifications follow the user's setting and permission.
- **Beta evaluation:** feature timing, failures, outfit duplicates, satisfaction prompts and crash/ANR diagnostics support the beta evaluation.

### Major progress made during Iteration 5

| Area | Iteration 4 | Iteration 5 |
| --- | --- | --- |
| Release and connectivity | School HTTP endpoint used by debug builds | Release HTTP exception limited to the school host, gateway verification before API requests, updated launcher artwork and version 0.2.4 ([#88](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/88), [#90](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/90), [#92](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/92), [#128](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/128)) |
| Account data flow | Required sign-in with legacy guest-import code retained | Removed guest-snapshot import and consolidated the account-based flow ([#96](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/96)) |
| Recommendations and chat | Outfit alternatives, edits and saving | Less repetition on refresh, immediate explanations and duplicate outfit-save prevention ([#94](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/94)) |
| Wardrobe and outfit UI | Monochrome cards and garment browsing | Hanging wardrobe rail, background-free cutouts, styled layouts and press-to-spread outfit previews ([#107](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/107), [#109](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/109), [#112](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/112), [#125](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/125)) |
| Context and selection | General recommendations and region selection | Recommendations anchored to a selected garment, searchable map-based regions and corrected same-name place selection ([#118](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/118), [#125](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/125), [#127](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/127)) |
| Virtual fitting | Background generation and result viewing | Progress stages, scan-reveal loading, person/full-body checks, improved retry/result handling and parallel garment-photo downloads ([#94](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/94), [#98](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/98), [#114](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/114), [#116](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/116)) |
| Beta evaluation and reliability | Regression tests and evaluation scripts | Usage metrics and CSV exports, satisfaction prompts, crash/ANR diagnostics, server alerts and daily-backup configuration ([#100](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/100), [#104](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/104), [#111](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/111), [#120](https://github.com/snuhcs-course/swpp-2026-project-team-14/pull/120)) |

Known limitations in this demo:
- Vision, free-text chat and image generation need server-side provider credentials, internet access and available credit. Image generation can take tens of seconds.
- Fitting jobs use a process-local queue; restarting the backend can interrupt unfinished jobs.
- The deployed API uses the school HTTP exception. Release builds block other cleartext destinations.
- Physical AR measurement requires an ARCore-supported phone. The validation below used an emulator for app interactions.

---

## How to run the demo

### Environment we used

| Component | Environment |
| --- | --- |
| OS | Windows 11 |
| Android development | Android Studio, SDK platform 36, build tools 36.0.0 |
| Java and build | JDK 21, Gradle wrapper 9.3.1, AGP 9.1.1 |
| App testing / supported OS | Android API 36 x86_64 emulator; minimum Android 8.0 (API 26) |
| Backend | Python 3.12, Django 5.2.17, MySQL 8.4, ONNX Runtime and MediaPipe; CPU execution |
| Deployment | Docker/Gunicorn, K3s and Argo CD on the school server |
| External APIs | OpenRouter for vision/chat/image generation; Open-Meteo for weather; Nominatim/OpenStreetMap for place search |

An Android phone or emulator is sufficient for the main walkthrough. Allow camera access when taking photos; calendar and notification permissions are used by their corresponding features. Models run on the backend, so the phone does not need a model download or dedicated GPU.

### Option A: use the deployed server

Store page: [StyleMate on ONE store](https://m.onestore.co.kr/v2/ko-kr/app/0001012451). To run the exact submission source:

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

The application ID is `com.swpp.stylemate`. A CI-built debug APK is also available from [the main Frontend CI run](https://github.com/snuhcs-course/swpp-2026-project-team-14/actions/runs/46062513571), under `stylemate-debug-apk`.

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

Prepare two outfit photos showing one person with different tops and bottoms; one can include an open coat. For body analysis, prepare front and side photos of the same person and enter height. A built-in model can be used for fitting without a personal photo.

1. **Register/sign in:** create an account and choose fit and mood preferences. A new account starts with an empty wardrobe.
2. **Body profile (optional):** enter height and select front/side photos, analyse and review the measurements. You can continue with recommendations without body analysis.
3. **Add clothes:** open **옷장 → 등록하기 → 사진으로 등록**, select an outfit photo, review the detected clothes, choose images and save. Repeat with the second photo to prepare alternatives. The validation used two tops, two bottoms and one outerwear item.
4. **Home and Codi Book:** inspect the recommended outfit, swipe between alternatives, read its explanation, refresh and save. Open the Codi Book to check the saved entry.
5. **Chat:** open **대화로 수정하기**, lock the bottom and request `하의는 그대로 두고 상의를 더 밝게 바꿔줘`. Check the changed top, retained bottom and explanation, then save the result.
6. **Garment-based recommendations and matching:** open a garment and request an outfit including it. Also inspect its matching suggestions and the wardrobe analysis, then open a Musinsa search. Overall wardrobe analysis needs at least four garments including a top and bottom.
7. **Virtual fitting:** from an outfit, open **가상 피팅**, choose a gallery photo or enter gender/height/weight for a virtual model, follow progress and save the generated result to the gallery.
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

Fresh validation on **3 December 2026**, against the same application source as this branch:

| Check | Result |
| --- | --- |
| Android builds and lint | Debug, AndroidTest and Release built; lintDebug: 0 errors, 44 warnings and 5 hints; lintVitalRelease passed |
| Android JVM tests | 466 passed, no failures or skips |
| Backend | 330 pytest cases passed, 1 model-file-dependent case skipped; 330 Django tests passed |
| Real pose model | Main code loaded the checksum-verified MediaPipe heavy model and ran a blank-image CPU inference successfully |
| Migrations | No changes detected |
| Selected device tests | 70 run: 65 passed, 5 failed due to stale UI paths/text or an invalid weather fixture |
| Release network policy and live connection | 6/6 passed on a non-debuggable release APK signed with a temporary test key |
| School-server API and app walkthrough | Account/profile, five-garment registration, one real try-off, body analysis, recommendation, locked chat editing, outfit saving, virtual fitting and gallery saving succeeded |

The selected device suites were `AuthenticationFlowTest`, `OnboardingTest`, `ChatScreenTest`, `WornRegistrationTest`, `WornPreviewTest`, `PhotoFittingTest`, `FittingFlowTest` and `FittingWorkerTest`. Failures came from the old logout path, an authentication fixture returning user JSON for weather requests, the old registration/upload labels and a non-unique `처리 중` selector. Actual logout, registration navigation and photo-picker opening succeeded in the manual walkthrough. Malformed HTTP 200 weather JSON still needs stronger exception handling.

Automated backend tests used isolated SQLite and mocked paid providers. The separate live walkthrough used a new test account and synthetic UAT photos on the school server. Body analysis also returned the expected errors for no-person photos, height below the accepted range and a missing side photo. Physical AR measurement and real-person measurement accuracy were not evaluated in this run. The server health response does not identify the deployed commit; these live checks establish compatibility with this snapshot, while local tests ran the pinned source directly.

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

Requirements, design and testing documents are on the [GitHub Wiki](https://github.com/snuhcs-course/swpp-2026-project-team-14/wiki). The [main snapshot README](https://github.com/snuhcs-course/swpp-2026-project-team-14/blob/a327430a4bb68ffc4808472d022986944db7c8f6/README.md#apis-and-ai-models) lists API, model and dataset sources. Original project code uses the [MIT License](LICENSE); third-party components retain their own terms.
