# StyleMate 저작권 및 라이선스: 추가·수정 사항

`team14-copyright-licenses.pdf`(2026-11-25)를 `main`의 실제 코드(`backend/requirements.txt`, `backend/Dockerfile`, `frontend/app/build.gradle.kts`, `frontend/gradle/libs.versions.toml`, 앱 리소스)와 대조한 결과다.
표는 원본과 같은 열(항목명 · 출처·제작자 · 라이선스·이용 조건 · 사용 위치)로 썼으므로 해당 표에 그대로 붙이면 된다.
**[확인 필요]**로 표시한 칸은 코드만으로 확정할 수 없어 담당자 확인이 필요하다.

---

## 1. 새 표: 앱(Android) 라이브러리

원본에는 서버 라이브러리만 있고, APK에 포함되는 라이브러리가 없다.

| 항목명 | 출처·제작자 | 라이선스·이용 조건 | 사용 위치 |
|---|---|---|---|
| ARCore 1.48.0 | Google | Google APIs 서비스 약관 및 ARCore 추가 약관. 앱 안에 ARCore 사용 고지 필요(§4.1) | 옷 AR 치수 측정 |
| AndroidX Core 1.17.0, Activity Compose 1.10.1, Lifecycle 2.9.2 | Google / Android Open Source Project | Apache-2.0 | 앱 화면 수명주기, ViewModel |
| Jetpack Compose (BOM 2025.08.00), Material 3 | Google / Android Open Source Project | Apache-2.0 | 앱 화면 전체 UI |
| Material Icons (Compose material-icons-core) | Google | Apache-2.0 | 앱 아이콘(별, 추가, 날씨 등) |
| WorkManager 2.10.5 | Google / Android Open Source Project | Apache-2.0 | 가상 피팅 백그라운드 작업 |
| ExifInterface 1.4.1 | Google / Android Open Source Project | Apache-2.0 | 사진 회전 정보 읽기 |
| OkHttp 4.12.0 (Okio 포함) | Square | Apache-2.0 | 서버 API 통신 |
| Kotlin 2.2.10 표준 라이브러리, kotlinx-coroutines 1.10.2 | JetBrains | Apache-2.0 | 앱 코드 전반, 비동기 처리 |

테스트에만 쓰는 JUnit 4.13.2(EPL-1.0), MockWebServer(Apache-2.0), org.json(Public Domain)은 APK에 포함되지 않으므로 생략해도 된다.

---

## 2. 기존 표에 추가할 행

### 2.1 앱 자료

| 항목명 | 출처·제작자 | 라이선스·이용 조건 | 사용 위치 |
|---|---|---|---|
| 앱 아이콘 벡터 11종(`res/drawable/ic_*.xml`: 대화 조건, 옷, 기록, 잠금, 별 등) | **[확인 필요]** Team 14 직접 제작 또는 Google Material Symbols | 자체 제작이면 해당 없음 / Material Symbols이면 Apache-2.0 | 채팅·코디북·옷장 화면 버튼 |
| 서버 더미 옷장·체형 사진 | Team 14 / AI 이미지 생성 | 자체 제작(AI 생성). K-Fashion 이미지 미포함 | HE·UAT 평가용 계정의 옷장·체형 예시 **[확인 필요: 현재 서버에 남아 있는지]** |

### 2.2 서버 라이브러리

| 항목명 | 출처·제작자 | 라이선스·이용 조건 | 사용 위치 |
|---|---|---|---|
| MediaPipe 설치 시 함께 설치되는 패키지(absl-py, flatbuffers, protobuf, matplotlib, sounddevice 등) | 각 프로젝트 기여자 | absl-py·flatbuffers: Apache-2.0 / protobuf: BSD-3-Clause / matplotlib: Matplotlib License(PSF 기반) / sounddevice: MIT | MediaPipe 실행에 필요(직접 호출하지 않음) |
| Python 3.12 (Docker 기본 이미지 `python:3.12-slim`) | Python Software Foundation / Debian | PSF License / Debian 패키지별 라이선스 | 서버 실행 환경 |
| MySQL 서버 | Oracle | GPL-2.0 (서버 내부에서만 사용, 배포하지 않음) | 계정·옷장·코디 데이터 저장 |

---

## 3. 기존 행 수정

| 항목 | 현재 | 수정 |
|---|---|---|
| 이미지 (Team 14 / Codex ImageGen) | 라이선스·이용 조건: "자체 제작" | "자체 제작(AI 생성 이미지). OpenAI 이용약관에 따라 생성물 권리는 이용자(Team 14)에게 있음" |
| mysqlclient 2.2.7 | 출처·제작자: "PyMySQL / mysqlclient contributors" | "mysqlclient contributors". PyMySQL은 별개 프로젝트다(GitHub 조직 이름만 같음). 이용 조건 칸에 "서버 내부에서만 사용, 배포하지 않음" 추가 |
| SegFormer B2 Clothes | 이용 조건: "비상업적 연구·평가 목적" | 그대로 두되, 사용 근거를 덧붙인다. 예: "무료 수업 프로젝트로 비상업적 연구·평가 목적에 한해 사용. 상업적 배포 시 모델 교체 필요". 원스토어 공개 배포가 이 조건에 맞는지는 **[팀 판단 필요]** |
| GarmentIQ HRNet | 라이선스: MIT | 코드는 MIT 맞음. 가중치 `lygitdata/garmentiq`의 `hrnet.pth` 라이선스와 학습 데이터셋 조건은 **[확인 필요]**. 비상업 데이터셋으로 학습한 경우 조건을 함께 적는다 |
| Open-Meteo 날씨 데이터 | CC BY 4.0, 출처 표기 | "데이터: CC BY 4.0, 출처 표기 및 링크 필요 / 무료 API: 비상업적 이용, 하루 10,000회 미만" |
| Gemini 계열 API | OpenRouter 약관 / Google 약관 | OpenRouter 키가 없으면 Gemini API를 직접 호출하므로 "Google Gemini API 추가 이용약관"도 함께 적는다 |

---

## 4. 앱·README에 넣어야 하는 고지 문구

문서에는 "출처 표기"라고 적혀 있지만, 현재 앱과 README에는 해당 문구가 없다.

### 4.1 ARCore (필수, 앱 안에 눈에 잘 띄게)

Google은 앱의 메인 메뉴나 안내 화면에 다음과 같은 고지를 두도록 요구한다. 정확한 최신 문구는 [ARCore 사용자 개인정보 요구사항](https://developers.google.com/ar/develop/privacy-requirements)에서 확인한다.

> This application runs on Google Play Services for AR (ARCore), which is provided by Google and governed by the Google Privacy Policy.
>
> 이 앱은 Google이 제공하는 Google Play 서비스 AR(ARCore)을 사용하며, ARCore 사용에는 Google 개인정보처리방침이 적용됩니다.

넣을 위치 제안: MY → 계정 설정 아래 "정보·라이선스" 화면, 그리고 AR 측정 화면을 처음 열 때.

### 4.2 Open-Meteo (CC BY 4.0, 날씨가 표시되는 곳 근처에 링크와 함께)

> Weather data by Open-Meteo.com (https://open-meteo.com/)
>
> 날씨 정보: Open-Meteo.com (CC BY 4.0)

넣을 위치 제안: 홈 날씨 줄을 눌렀을 때 나오는 지역 선택 화면 하단, 또는 "정보·라이선스" 화면.

### 4.3 K-Fashion (AI Hub 출처 표기)

AI Hub 데이터 이용 시 요구하는 출처 문구를 README와 앱 "정보·라이선스" 화면에 넣는다. 아래는 형식 예시이며, **정확한 문구는 데이터 신청 시 받은 이용 안내나 AI Hub K-Fashion 데이터셋 페이지의 '출처 표기' 문구로 바꿔야 한다.**

> 이 앱의 코디 추천 모델은 과학기술정보통신부와 한국지능정보사회진흥원(NIA)의 지원으로 구축된 AI Hub 'K-Fashion 이미지' 데이터를 활용하여 학습했습니다. (https://www.aihub.or.kr)

### 4.4 오픈소스 라이선스 화면

Apache-2.0 라이브러리를 APK로 배포할 때는 라이선스 사본과 NOTICE를 함께 제공해야 한다. MY에 "오픈소스 라이선스" 항목을 두고 §1 표의 라이브러리와 라이선스 전문을 보여 준다. Google의 `oss-licenses-plugin`으로 자동 생성하거나 직접 목록을 넣으면 된다.

---

## 5. 확인 결과 수정할 필요 없는 항목

Django 5.2.17(BSD-3-Clause), Gunicorn 26.2.0(MIT), MediaPipe 1.0.1(Apache-2.0), NumPy 2.4.6(BSD-3-Clause), Pillow 12.3.0(MIT-CMU), ONNX Runtime 1.23.2(MIT), python-dotenv 1.2.3(BSD-3-Clause), OpenCV(Apache-2.0 / 패키징 MIT), PyTorch 2.6.0(BSD-3-Clause), ONNX 1.19.0(Apache-2.0), MediaPipe Pose Landmarker Heavy(Apache-2.0), Anny 기반 합성 체형 데이터(Anny 코드 Apache-2.0, 기본 모델 자산 CC0-1.0)는 실제 사용 버전·라이선스와 일치한다.
