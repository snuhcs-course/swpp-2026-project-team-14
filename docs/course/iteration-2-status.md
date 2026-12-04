# Iteration 2 현황과 남은 일

**기간 10/09 ~ 10/23 · 마감 2026-10-23(금) 23:59 · 작성 기준 2026-10-19**

점검 대상: `origin/main`, `origin/develop`, GitHub 이슈·PR, 위키(`*.wiki.git`), 팀 대화.

---

## 1. 한눈에 보기

| 항목 | 상태 | 담당 |
|---|---|---|
| 로그인 & 온보딩 | 완료 (PR #26) | 정현우 |
| 옷장 기반 코디 추천 + 라벨링 + 코디북 | 완료 (PR #25) | 문동건 |
| 상·하의 데이터셋 재학습 비교 (P21) | 완료. 기존 모델 유지 결정 | 문동건 |
| 인프라 학교 CPU 서버 이전 + APK v0.1.0 | 완료 (PR #27) | 김기환 |
| 중간발표 자료 | 완료 (10/18) | 김기환 |
| **채팅(대화형 코디 수정)** | **미완성** | 최주현 |
| **Testing Documentation 위키 페이지** | **없음. 이번에 신규 요구** | 미정 |
| **`iteration-2-demo` 브랜치 + README + 영상** | **없음** | 미정 |
| Requirements & Specifications 갱신 | 추천 기능 구현과 불일치 | 미정 |
| Design Documentation 갱신 | 추천·인프라 내용이 낡음 | 미정 |
| Meeting Log | 마지막 기록이 10/12 | 최주현 |
| AI Collaboration Report – Iteration 2 | 정현우님 파트만 있음 | 전원 |
| Project Schedule xlsx | Iteration 2 행 확인 필요 | 전원 |

---

## 2. 반드시 해야 하는 일 (없으면 감점)

### 2.1 Testing Documentation 위키 페이지 — 가장 큰 공백

이번 이터레이션에 **새로 요구되는 항목**이고 아직 페이지가 없다.
Design Documentation과 **별도 페이지**여야 하며, 요구 항목은 두 절이다.

**(a) Test Responsibility & Schedule**

- 컴포넌트/레이어별 테스트 담당자 이름
- 신규 코드 정책 (예: 기능 작성자가 같은 PR에 테스트를 넣는다 — 지금 실제로 그렇게 하고 있다)
- 테스트 실행 시점과 **PR 병합 전 반드시 통과해야 하는 테스트** 지정

**(b) Unit & Integration Testing (plan + 첫 results)**

지금 있는 것:

| 영역 | 테스트 | 실행 방법 |
|---|---|---|
| 백엔드 엔진·파이프라인 | `backend/tests/` — 체형 분석 7개 + 추천 6개 테스트 모듈 | `pytest -q` (`pytest.ini` → `testpaths = tests`) |
| 백엔드 Django 앱 | `apps/wardrobe/tests.py`, `apps/outfits/tests.py`, `apps/users/{tests,test_imports,test_migrations,test_security}.py` | `python manage.py test <app> --settings=config.test_settings` |
| 안드로이드 단위 테스트 | `app/src/test/java/` 14개 파일 | `./gradlew testDebugUnitTest` |
| 안드로이드 계측 테스트 | `app/src/androidTest/java/` 12개 파일 | 기기/에뮬레이터 필요 |

PR #26 기록에 적힌 당시 스위트 규모는 Django 111개, pytest 142개, 안드로이드 단위 테스트 108개다
(그 기능으로 새로 추가된 수가 아니라 전체 합계). Results에 쓸 숫자는 다시 돌려서 확인해야 한다.

**선행 작업 2개가 필요하다. 커버리지 수치와 스크린샷이 요구사항인데 도구가 없다.**

1. **백엔드 커버리지 도구 없음.** `backend/requirements-dev.txt`에 `pytest`만 있다.
   `pytest-cov`를 추가하고 `pytest --cov` 명령을 확정해야 한다.
2. **안드로이드 커버리지 도구 없음.** `frontend/app/build.gradle.kts`에 JaCoCo 설정이 없다.
   `jacocoTestReport` 태스크를 추가해야 한다.

**CI 결함도 같이 고치는 게 좋다.**

- `backend-ci.yaml` 47행이 `manage.py test apps.wardrobe apps.outfits`만 돌린다.
  **PR #26에서 추가된 `apps/users` 테스트 4개 파일이 CI에서 한 번도 실행되지 않는다**
  (`test_security.py` 포함). `apps.users`를 명령에 추가해야 한다.
- 계측 테스트(`androidTest`)는 CI에서 돌지 않는다. 의도된 제외라면 Plan의
  "Scope & exclusions"에 그렇게 적는다.

커버리지 목표는 레이어별로 다르게 잡고 **왜 다른지** 쓴다. 강의에서 인용한 Google 가이드라인은
60% acceptable / 75% commendable / 90% exemplary다. UI는 낮게, 추천 엔진·라벨링 같은
순수 로직은 높게 잡는 것이 자연스럽다.

> **주의: Plan은 약속이다.** 한 번 제출한 목표는 조용히 고치면 안 된다. 바꿔야 하면
> 원래 목표를 남기고 옆에 새 목표를 붙이고 Results에 이유를 쓴다. 그래서 **첫 목표를
> 지킬 수 있는 수준으로 잡는 것**이 중요하다.

### 2.2 `iteration-2-demo` 브랜치

현재 원격 브랜치는 `main`, `develop`, `feature/login`, `feature/wardrobe`,
`24-wardrobe-recommendation`, `misc-crawling`, `iteration-1-demo`, `3-fail`뿐이다.
`iteration-2-demo`가 없다.

- 어느 브랜치에서 딸 것인지 정해야 한다. Iteration 1에서는 `main → iteration-1-demo`로 했다.
  지금 `main`은 로그인 API만 남긴 버전이고 `develop`은 비로그인 API가 섞여 있다.
- 루트 `README.md`에 실행 방법·실행 환경·구현한 기능·Iteration 2 진척·데모 영상.
- 영상에 넣을 핵심 플로우: 회원가입/로그인 → 온보딩 → 체형 분석 → 옷 등록(AR 측정 + 분석 +
  라벨 확인) → 오늘의 코디 3개 → 코디북 저장.
- **Gemini 분석 실패가 재발할 수 있다.** 10/17에 두 명이 같은 증상을 겪었고 모델을
  `3.5 flash lite` 계열로 바꿔서 넘겼다. 촬영 전에 동작하는 모델로 맞춰 두는 게 안전하다.

### 2.3 eTL ZIP

`team14-iter2.zip` = reqspec.pdf + design.pdf + **testing.pdf** + schedule.xlsx + AI-collaboration-report.pdf.
파일명 규칙은 [submissions.md](submissions.md) 참고. 이름 틀리면 감점이다.

---

## 3. 문서 갱신이 필요한 부분

### 3.1 Design Documentation — 추천 기능이 "planned"로 남아 있다

rev 0.3(10/16)까지 갱신됐지만 **이번 이터레이션의 가장 큰 구현이 반영되지 않았다.**

| 위치 | 현재 내용 | 실제 |
|---|---|---|
| 25행 아키텍처 다이어그램 | `Home · outfit recommendation · conversational editing · products (planned)` | 추천·코디북은 PR #25에서 구현됨 |
| 31행 | `recommendation / chat apps (planned)` | `backend/recommendation/`, `backend/apps/outfits/` 존재 |
| 59행 | 추천·대화형 수정·상품 추천이 `planned` | 추천은 구현 완료(채팅만 미구현) |
| 83행 · 137행 | `k3s runs on the Azure VM (2 vCPU, 8 GiB)` | 10/18에 학교 CPU 서버로 이전 (PR #27) |
| Design Details | 추천 절이 아예 없다 | `docs/recommendation/README.md`, `api.md`에 내용이 있다 |

채워야 할 것:

- 추천 엔진 구조: 후보 필터 → 조합 점수 → 배색 → 다양성(MMR), `search.py`의 `mode="wardrobe"` 경로.
- **사용한 모델과 선택 근거** (10/07 조교 피드백에서 명시적으로 요구했다):
  K-Fashion 마스킹 셀프어텐션 + PMI 궁합 통계, 왜 slot-based baseline이 아니라 이 조합인지,
  P21 재학습 비교 결과(48.5% vs 48.8%)와 기존 모델 유지 결정.
- 라벨링 설계: 치수 + 체형 → 핏·기장·소매·계절 라벨, 사용자 확인 단계를 둔 이유.
- `Outfit` / `OutfitItem` 테이블과 `(outfit_id, slot)` 제약, 신발을 코디 멤버에서 뺀 이유.
- 배포 대상 변경(Azure VM → 학교 CPU 서버)과 `infra/apps/`의 추가 매니페스트
  (`config.yaml`, `ingress.yaml`, `mysql.yaml`, `storage.yaml`).
- `docs/recommendation/`은 한국어다. 위키는 영어여야 하므로 그대로 복사하면 안 된다.

### 3.2 Requirements & Specifications — 구현된 화면과 다르다

§4.3은 rev 0.3(10/09, 최주현)에 작성되어 **PR #25(10/12)보다 앞선다.**
user story와 acceptance criteria 자체는 일반적으로 써 두어 대체로 맞지만, 다음이 어긋난다.

- §6.3이 `Today's Outfit / AI / Wardrobe / My Style` 4탭으로 적혀 있다.
  실제 구현은 홈 · 옷장 · 코디북 · 마이프로필이다.
- **추천이 한 벌이 아니라 3개** 제시되는 점, **좋아요/별로예요 피드백**,
  **코디북 저장**, 날씨 연동이 명세에 없다.
- 옷 등록 흐름 변경(상의·아우터 앞면 사진 추가, 라벨 확인 단계)이 §4.2에 반영되지 않았다.
- US-O5(외부 상품 추천)는 미구현이다. 조교가 extension으로 두는 것도 고려하라고 했으니,
  범위를 명시적으로 정리해 두는 편이 좋다.
- US-O2·O3(채팅)은 아직 미구현이다. user story는 유지하되 구현 상태를 분명히 한다.

> **Iteration 3까지 UAT용 user story를 확정하면 이후 변경 불가**다. 지금 명세를 구현과
> 맞춰 두면 다음 이터레이션에 고정할 때 안전하다.

### 3.3 Meeting Log — 10/12 이후 기록 없음

지금 09/30, 10/07, 10/12 세 건이다. Iteration 2 기간(10/09~10/23)에 10/12 한 건뿐이다.
가이드라인은 "회의마다 계속 갱신"을 요구한다.
최소한 10/16 PR #26 공유, 10/17~10/18 배포·발표자료 논의, 10/19 중간발표 제출은 기록이 필요하다.
10/12 회의의 Action Items도 지금은 결과를 적을 수 있다(무신사 크롤링 결과, 데이터셋 검토, 모델 재학습 결과).

### 3.4 AI Collaboration Report – Iteration 2 — 한 명 분량만 있다

현재 rev 0.1(10/16, 정현우)로 **로그인/온보딩만** 다룬다. 가이드라인은
"팀 문서이고 모든 구성원이 자기 프롬프트와 메모를 제공해야 한다"고 못박았다.

빠진 파트:

- **문동건**: 추천 모델 연결, K-Fashion 전처리·학습, P21 재학습 비교, 라벨링.
- **김기환**: 인프라 학교 서버 이전, 로그인 API 정리, APK 릴리스.
- **최주현**: 무신사 크롤링, 채팅 작업.

`Iteration 2 – Prompt Log`에도 정현우님 섹션만 있고 "다른 구성원이 같은 구조로 추가할 수 있다"고
적혀 있다. 6개 항목(a~f)을 각자 채워야 한다. 특히 **d) hallucination**과
**f) 직접 고친 부분**은 공란으로 두면 감점 요소다.

### 3.5 위키 정리

- **`AI Collaboration Report –` 라는 제목의 페이지가 남아 있다.** Iteration 1 보고서와
  내용이 같은 373행짜리 중복 페이지로, 사이드바에 링크되어 있지 않다. 페이지 이름 변경
  과정에서 생긴 잔재로 보인다. 지우는 게 좋다.
- `Directory Structure` 페이지가 실제 구조와 다르다. 쓰지 않는 `inference/`,
  존재하지 않는 `infra/bootstrap/`·`docs/architecture.md`가 적혀 있고 한국어다.
  갱신하거나 내리는 편이 낫다.

---

## 4. 코드·운영상 정리할 것

### 4.1 `main`과 `develop`이 갈라져 있다

```text
origin/main = origin/develop + 3 commits
  a695449  feat: reduce api(login) and fix infra
  7e905fa  Merge pull request #27
  0a3a216  deploy: backend sha-7e905fa...
```

`develop`에는 비로그인 API 제거와 학교 서버용 인프라 수정이 **없다.**
팀 규칙은 `develop → main` 단방향인데 지금은 `main`이 앞서 있다.
`main`을 `develop`으로 역병합하지 않으면 다음 PR이 비로그인 API를 되살리거나 충돌한다.

로컬 `develop`도 `origin/develop`보다 1커밋 뒤처져 있다(PR #26 미반영).

### 4.2 이슈 추적이 끊겼다

이슈가 9개뿐이고 전부 닫혀 있다. 최신이 #24다.
**PR #26, #27은 연결된 이슈가 없다** — 팀 규칙 "모든 브랜치는 이슈를 하나 이상 할당받는다"에 어긋난다.
남은 작업에 이슈를 만들어 두면 Testing Documentation의 "Test Plan"과 스케줄표
FINAL COMMIT ID 채우기에도 바로 쓸 수 있다.

만들 만한 이슈:

- `Feat: 대화형 코디 수정(채팅) 구현`
- `Feat: 옷 삭제 기능` (10/17에 없는 것으로 확인됨)
- `Add: 백엔드·안드로이드 커버리지 리포트 설정`
- `Fix: CI에서 apps.users 테스트 실행`
- `Docs: Testing Documentation 위키 페이지 작성`
- `Fix: Gemini 분석 실패 재시도·모델 설정화`

### 4.3 기타

- **옷 삭제 기능 없음.** 데모에서 옷을 잘못 등록하면 되돌릴 수 없다.
- **Gemini 분석 실패.** 모델 이름을 설정으로 빼고 재시도·폴백을 넣는 것을 권한다.
- **무신사 크롤링(`misc-crawling`)은 `robots.txt`가 봇을 차단한다.** 추천 품질 향상
  목적이고 필수가 아니므로, 계속할지 판단이 필요하다. 문서에 쓸 때도 데이터 출처와
  이용약관을 분명히 적는 편이 안전하다.
- **크레덴셜이 카카오톡에만 있다.** 학교 CPU 서버 SSH 개인키, GPU 계정 비밀번호,
  OpenRouter 팀 키가 대화에 평문으로 올라와 있다. 저장소·위키·제출 문서에 들어가지 않도록
  주의한다. 이미 커밋된 적이 있는지 한 번 확인해 두면 좋다.

---

## 5. 다음 이터레이션 대비 (미리 해 두면 편한 것)

Iteration 3(10/23~11/06)에 새로 요구되는 항목이다. 지금 쌓아 두면 유리하다.

- **AI Module Testing**: 저장소에 커밋된 **최소 30개 고정 평가셋**이 필요하다.
  추천 모델은 이미 K-Fashion 검증셋으로 4지선다 정답률을 재고 있으니 그 일부를 고정 파일로
  떼어내면 된다. 다만 **임계값을 결과보다 먼저 커밋**해야 하고 커밋 히스토리를 확인당할 수 있다.
  정답 산출이 어려운 부분(코디 품질, 채팅 응답)은 **사전에 조교와 평가 방법을 상의**하라고 명시되어 있다.
- **Acceptance Testing plan**: UAT용 user story 5개 이상을 고르면 이후 수정 불가다.
- **Heuristic Evaluation 11/02**가 Iteration 3 기간 안에 있다.
