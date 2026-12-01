<p align="center">
  <img src="frontend/app/src/main/res/drawable-nodpi/stylemate_icon.png" alt="StyleMate wardrobe icon" width="112" />
</p>

<h1 align="center">StyleMate</h1>

<p align="center"><strong>Your wardrobe, styled for you.</strong></p>

<p align="center">
  <a href="https://m.onestore.co.kr/v2/ko-kr/app/0001012451">Get it on ONE store</a> ·
  <a href="https://github.com/snuhcs-course/swpp-2026-project-team-14/releases/latest">Download APK</a> ·
  <a href="https://github.com/snuhcs-course/swpp-2026-project-team-14/wiki">Project Wiki</a> ·
  <a href="LICENSE">MIT License</a>
</p>

StyleMate is an Android app for people who want to spend less time deciding what to wear. Build a digital wardrobe from photos, get outfit recommendations for your weather and preferences, refine them through chat, and preview the result with virtual try-on.

Developed by **Team 14** for Software Development Principles and Practice at Seoul National University, Fall 2026. The app interface is in Korean.

## Screenshots

| Select clothes from a photo | Review before saving | Your wardrobe | Virtual try-on result |
| :---: | :---: | :---: | :---: |
| <img src="docs/readme/photo-selection.png" alt="Selecting a cardigan and jeans detected in a worn photo" width="190" /> | <img src="docs/readme/registration-review.png" alt="Reviewing extracted garment images and editable attributes" width="190" /> | <img src="docs/readme/wardrobe.png" alt="The wardrobe with saved clothes and category filters" width="190" /> | <img src="docs/readme/virtual-fitting-result.png" alt="A completed virtual fitting of a cardigan and jeans" width="190" /> |

## Features

- **Photo wardrobe:** identify garments and suggest names, categories and colours. Separate clothes from a worn photo with virtual try-off, review the generated images and attributes, and save selected items.
- **Body profile:** estimate body measurements from front and side photos and your height.
- **Outfit recommendations:** combine clothes you own using the weather, your style preferences and an optional body profile.
- **Chat-based editing:** ask for changes in natural language, keep selected garments locked, and see why an outfit was suggested.
- **Codi Book:** save outfits, revisit them and leave feedback on recommendations.
- **Virtual try-on:** preview an outfit on your own photo or a built-in virtual model, with background generation and a completion notification.
- **Matching items:** find complementary items and open product searches for clothes you may want to add.

## Getting Started

### Prerequisites

**To use the app**

- An Android phone running **Android 8.0 or later** (API 26+) and an internet connection.
- An account created in the app. Body analysis and wardrobe registration can be skipped during onboarding.
- Photos for the features you want to try: a clothing or worn-outfit photo for registration, front and side photos plus height for body analysis, and a personal photo or built-in model for virtual try-on.

The camera is used when taking photos. AR garment measurement requires an ARCore-supported device; other app features can be used without ARCore. Calendar and notification permissions are requested for the corresponding features.

**To build from source**

- Android Studio with Android SDK **36** and **JDK 21**. The repository includes the Gradle wrapper.
- Kotlin and other Android dependencies are resolved by Gradle; see the [version catalog](frontend/gradle/libs.versions.toml).
- For a self-hosted backend: **Python 3.12**, **MySQL 8.4**, and a server-side **OpenRouter API key**. Docker builds prepare the local inference models. A GPU is not required by the current runtime.

### Installation

Install StyleMate from **[ONE store](https://m.onestore.co.kr/v2/ko-kr/app/0001012451)**, or download the signed `.apk` from [GitHub Releases](https://github.com/snuhcs-course/swpp-2026-project-team-14/releases/latest).

Open the app, sign up or log in, and complete your style preferences. Add tops and bottoms to your wardrobe to start outfit recommendations. Body analysis is optional.

### Build the Android app

```bash
git clone --branch main https://github.com/snuhcs-course/swpp-2026-project-team-14.git
cd swpp-2026-project-team-14/frontend
./gradlew -Pstylemate.apiBaseUrl=http://swpp26t14.147-46-242-169.sslip.io assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `.\gradlew.bat` instead of `./gradlew`. To use the deployed backend in Android Studio, open `frontend/`, add `stylemate.apiBaseUrl=http://swpp26t14.147-46-242-169.sslip.io` to `frontend/local.properties`, sync Gradle, and run the `app` configuration.

The command above connects to the team's deployed backend. For a local backend, set `stylemate.apiBaseUrl` in `frontend/local.properties` or pass it with `-P`: use `http://10.0.2.2:8000` for the Android emulator, or follow the [USB and Wi-Fi connection instructions](docs/wardrobe/local-development.md#6-android-연결) for a physical device.

### Run your own backend

1. Prepare a MySQL database and user, then copy `backend/.env.example` to `backend/.env`.
2. Set `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `DJANGO_SECRET_KEY`, `DJANGO_ALLOWED_HOSTS` and `OPENROUTER_API_KEY`. Set `CHAT_PROVIDER=openrouter` to use OpenRouter for chat as well. Keep API keys on the server.
3. Prepare the MediaPipe, HRNet and SegFormer models. The [Dockerfile](backend/Dockerfile) downloads and verifies the required files during the build; native Python setup is described in the [backend guide](backend/README.md) and [model preparation instructions](docs/wardrobe/local-development.md#4-모델-준비).
4. Run `python manage.py migrate`, then `python manage.py runserver 0.0.0.0:8000` from `backend/` in the configured Python environment. The Docker image uses Gunicorn instead of the development server.

Protected service APIs require an authenticated account and a configured MySQL database. Registration, login and `GET /healthz/` are public. Deployment configuration is in [`infra/`](infra/) and the [school server guide](docs/deployment/school-cpu.md).

## Technology

| Layer | Stack |
| --- | --- |
| Android app | Kotlin, Jetpack Compose, Material 3, WorkManager, OkHttp; ARCore for garment measurement |
| Backend | Python 3.12, Django, Gunicorn |
| Local model inference | MediaPipe, ONNX Runtime, NumPy, OpenCV |
| Application database | MySQL 8.4 |
| Deployment | Docker, Kubernetes/k3s, Argo CD, GitHub Actions |

## APIs and AI Models

### Hosted AI services

The following model IDs are the defaults in the `main` source. Vision, try-off and chat models can be changed through server configuration; virtual try-on currently uses a fixed model ID.

| Feature | Provider and model | Implementation |
| --- | --- | --- |
| Garment attributes and worn-photo detection | Google via OpenRouter: `google/gemini-3.5-flash-lite` | [Vision settings](backend/config/settings.py), [garment analysis](backend/apps/wardrobe/analysis.py) |
| Virtual try-off image generation | Google via OpenRouter: `google/gemini-2.5-flash-image` | [Try-off generation](backend/apps/wardrobe/worn.py) |
| Natural-language chat requests | Google via OpenRouter: `google/gemini-3.1-flash-lite`; direct Gemini API also supported as `gemini-3.1-flash-lite` | [Provider selection](backend/recommendation/chat_intent.py) |
| Virtual try-on | Google via OpenRouter: `google/gemini-nano-banana-2.1`, 2K output | [Fitting generation](backend/apps/fittings/generation.py) |

Sources: [OpenRouter model catalog](https://openrouter.ai/models), [Google Gemini documentation](https://ai.google.dev/gemini-api/docs). API use is governed by the [OpenRouter terms](https://openrouter.ai/terms) and the applicable [Google Gemini terms](https://ai.google.dev/gemini-api/terms).

### Local models

| Model and source | Use in StyleMate | Upstream licence or terms |
| --- | --- | --- |
| [MediaPipe Pose Landmarker Heavy / BlazePose GHUM](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker) — Google | Body landmarks and person segmentation for measurement estimation | [MediaPipe Apache-2.0](https://github.com/google-ai-edge/mediapipe/blob/master/LICENSE); [model card](https://storage.googleapis.com/mediapipe-assets/Model%20Card%20BlazePose%20GHUM%203D.pdf) |
| [GarmentIQ HRNet](https://huggingface.co/lygitdata/garmentiq) — lygitdata | Garment landmarks for measurement assistance | [MIT](https://github.com/lygitdata/GarmentIQ/blob/6eba6d65f462647b48e9eed24440d609e9e671d6/LICENSE) |
| [SegFormer B2 Clothes](https://huggingface.co/mattmdjaga/segformer_b2_clothes/blob/584abc1e1d260e23c0fc627c5217a09b2b461046/README.md) — mattmdjaga / NVIDIA | Garment segmentation before virtual try-off generation | [NVIDIA SegFormer licence](https://github.com/NVlabs/SegFormer/blob/master/LICENSE): non-commercial research and evaluation use |
| StyleMate recommendation models — Team 14 | Outfit compatibility statistics, calibration and a masked-attribute Transformer | Trained using K-Fashion; see the data attribution below and [recommendation documentation](docs/recommendation/README.md) |
| StyleMate measurement correction and clothing classifier — Team 14 | Body-measurement correction and clothing-condition estimation | Trained on synthetic Anny bodies; see the data attribution below |

### Other services and data APIs

| Source | Use in StyleMate | Attribution and terms |
| --- | --- | --- |
| [Open-Meteo](https://open-meteo.com/) | Current weather and forecasts for outfit recommendations | Weather data by Open-Meteo, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); [data licence](https://open-meteo.com/en/licence). The [free API terms](https://open-meteo.com/en/terms) cover non-commercial use. StyleMate derives weather bands from the returned values. |
| [Nominatim](https://nominatim.org/) / OpenStreetMap | Place search for selecting the weather region | © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), ODbL. The public service has a [usage policy](https://operations.osmfoundation.org/policies/nominatim/) covering attribution, identification, caching and rate limits. |
| [Musinsa](https://www.musinsa.com/search/goods) | Opens external product search results for matching items | Links to the retailer's search page; product data is not supplied through a Musinsa API. |

## Database and Dataset Sources

| Resource and source | Use in StyleMate | Licence or data terms |
| --- | --- | --- |
| [MySQL Community Server 8.4](https://dev.mysql.com/doc/refman/8.4/en/) — Oracle / MySQL contributors | Stores accounts, body profiles, garments, outfits and feedback | [GPL-2.0 with the upstream additional permissions](https://github.com/mysql/mysql-server/blob/8.4/LICENSE). The database server is a separate backend service. |
| [K-Fashion Image dataset](https://www.aihub.or.kr/aihubdata/data/view.do?dataSetSn=51) — AI Hub / NIA; built by Opinionlive | Training and validation of the outfit recommendation models and compatibility statistics | [AI Hub data-use policy](https://www.aihub.or.kr/intrcn/guid/usagepolicy.do?currMenu=151&topMenu=105). The project credits AI Hub/NIA for the data. Raw dataset images and annotations are excluded from this repository and the deployed runtime. |
| Team-generated synthetic bodies based on [NAVER Anny](https://github.com/naver/anny) | Training and benchmarking the body-measurement correction and clothing classifier | [Anny licensing](https://github.com/naver/anny#license): Apache-2.0 code and CC0 base body assets; see upstream notices for individual assets. |

The application schema and Django migrations are developed by Team 14. Automated API tests use an isolated in-memory SQLite database. Account data and user-uploaded photos are separate from the training datasets.

## Project Documentation

- [GitHub Wiki](https://github.com/snuhcs-course/swpp-2026-project-team-14/wiki) — requirements, design, testing and iteration deliverables
- [Backend setup and API overview](backend/README.md)
- [Wardrobe implementation](docs/wardrobe/wardrobe-spec.md)
- [Recommendation and chat](docs/recommendation/README.md)
- [Body analysis](docs/body-analysis/02-design.md)
- [Virtual try-on](docs/tryon/README.md)
- [Deployment and monitoring](docs/deployment/school-cpu.md)

## Team

- [Hyeon U Jeong](https://github.com/jhu-01)
- [Dongkun Moon](https://github.com/moondongkun)
- [Juhyeon Choi](https://github.com/cheeze-hyeon)
- [Kihwan Kim](https://github.com/LOV-ING-U)

## License

StyleMate's original source code is licensed under the **[MIT License](LICENSE)**.

Third-party code, libraries, model weights, datasets and API services retain their own licences and terms, including the model and data conditions listed above. The MIT licence for StyleMate does not replace those conditions.

The app icon and built-in illustrative images were created by Team 14 with Codex ImageGen. The screenshots above were captured from the app. App text uses the device's system font.

