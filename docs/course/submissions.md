# 제출물 요구사항

가이드라인 원문(`project/guideline/1~5`)과 이터레이션 공지 기준으로 정리했다.
**파일명 규칙을 틀리면 감점**이라고 공지에 명시되어 있다.

## 1. 일정

| 구간 | 기간 | 마일스톤 |
|---|---|---|
| Pre-iteration + Iteration 1 | 09/21 ~ 10/09 | 제출 완료 |
| **Iteration 2** | **10/09 ~ 10/23** | 중간발표 자료 10/19, 마감 **10/23(금) 23:59** |
| Iteration 3 | 10/23 ~ 11/06 | Heuristic Evaluation 11/02 |
| Iteration 4 | 11/06 ~ 11/20 | User Acceptance Test 11/16 |
| Iteration 5 | 11/20 ~ 12/04 | Alpha·Beta 테스트 |

## 2. Iteration 2 제출물

### GitHub Wiki

| 페이지 | 상태 | 요구사항 |
|---|---|---|
| Requirements & Specifications | 이번 이터레이션 변경사항 반영해 갱신 | 가이드라인 2 |
| Design Documentation | 이번 이터레이션 변경사항 반영해 갱신 | 가이드라인 3 |
| **Testing Documentation** | **신규 생성** | 가이드라인 4. Design Documentation과 **별도 페이지**여야 한다 |
| Daily Standup Meeting Log | 회의마다 계속 갱신 | 양식은 팀 자율, Iteration 1에서 정한 형식 유지 |
| AI Collaboration Report – Iteration 2 | 이터레이션 종료 시 작성 | 가이드라인 5 |

위키 문서는 모두 **영어**로 작성한다.

### `iteration-2-demo` 브랜치

별도 브랜치를 만들고 동작하는 데모 코드를 푸시한다. 브랜치 루트의 `README.md`에 다음을 넣는다.

- **How to run your demo**: 셋업·실행 방법, 사용한 개발·실행 환경
- **What your demo demonstrates**: 구현한 기능, Iteration 2의 주요 진척
- **A short demo video**: 핵심 기능이 동작하는 영상. 편집 품질은 보지 않는다

### eTL 제출 ZIP

`team14-iter2.zip` 안에 정확히 다음 5개를 넣는다.

| 파일명 | 내용 |
|---|---|
| `team14-iter2-reqspec.pdf` | Requirements & Specifications |
| `team14-iter2-design.pdf` | Design Documents |
| `team14-iter2-testing.pdf` | **Testing Documentation (신규)** |
| `team14-iter2-schedule.xlsx` | Project Schedule |
| `team14-iter2-AI-collaboration-report.pdf` | AI Collaboration Report |

Prompt Log는 위키 하위 페이지로 두고 PDF에는 링크만 남긴다(Iteration 1에서 그렇게 처리했다).
eTL 제출본이 해당 이터레이션의 공식 기준이 된다. 마감 이후 GitHub 쪽은 계속 갱신해도 된다.

## 3. Requirements & Specifications (가이드라인 2)

반드시 포함할 항목.

- **Document Revision History**: 주요 갱신마다 버전 올리고 변경 내용 기재. 오타 수정은 생략
- **Project Abstract**: 한 단락(200단어)
- **Customer**: 일반 사용자층과 구체적 고객 유형
- **Competitive Landscape**: 경쟁 서비스 대비 차별점. O/X 표 사용 가능
- **Functional Requirements**
  - User Story는 Connextra 형식: `As a <role>, I can/want <capability>, so that <benefit>`
  - 프로젝트 종료까지 최소 5개. 각 스토리마다 user acceptance criteria 1개 이상
  - acceptance criteria는 Given-When-Then 구조
  - **Iteration 3까지 UAT용 핵심 user story를 고르면 이후 변경 불가.** 나머지는 추가·삭제·수정 가능
  - user story에 명세한 기능은 프로젝트 종료까지 전부 구현해야 한다
- **Non-functional Requirements**: 응답 지연, 확장성, 보안 등 수치로 쓸 수 있는 항목
- **User Interface Requirements**: 와이어프레임. (i) 사용자 입력을 화살표로 표시한 화면 전환 순서, (ii) 실패 케이스 처리를 반드시 담는다. 각 화면의 기능·허용/비허용 입력·클릭 결과가 드러나야 하고, 그림으로 부족하면 문장으로 설명한다

## 4. Design Documentation (가이드라인 3)

개발팀을 위한 문서다. **테스트 계획과 결과는 여기 쓰지 않는다**(Testing Documentation으로 분리).

- **Document Revision History**
- **System Design**
  - **System Architecture**: 주요 컴포넌트, 관계와 인터페이스, 데이터 흐름. 글보다 그림. client-server, MVVM 같은 표준 패턴 사용. 외부 라이브러리 명시. **중요한 아키텍처 결정과 근거**(왜 on-device가 아니라 client-server인지, 왜 WebSocket이 아니라 REST인지 등)
  - **Design Details**: 핵심 데이터 구조·API·데이터 모델. 클래스 다이어그램 권장, DB가 있으면 스키마나 ER 다이어그램. 알고리즘과 AI 모델 같은 앱 고유 컴포넌트 설명. 구현 수준의 설계 결정과 근거
- **Design Patterns (Iteration 5)**: 적용한 디자인 패턴 목록과 그중 2개 이상 상세 기술(파일/클래스, 동기와 대안 비교, 이점, 핵심 로직 코드 조각, 주요 구성요소 역할)

## 5. Testing Documentation (가이드라인 4) — 이번에 신규

각 절은 **Plan(무엇을·어떻게·누가·어떤 기준으로)** 과 **Results(실제 측정값)** 두 부분으로 쓴다.
아직 해당 안 되는 절은 제목만 두고 "to be completed in Iteration N"이라고 적어 둔다.

> **Plan은 약속이다.** 제출한 계획 항목을 조용히 고쳐 쓰면 안 된다. 목표를 바꿔야 하면
> 원래 목표를 남기고 옆에 수정된 목표를 덧붙이고, 그 이터레이션 Results에 이유를 쓴다.

| 이터레이션 | 신규 요구 | 계속 갱신 |
|---|---|---|
| **2** | Test Responsibility & Schedule / Unit & Integration Testing (plan + 첫 results) | — |
| 3 | AI Module Testing (임계값 사전 선언 + 첫 results), Acceptance Testing (plan) | Unit & Integration |
| 4 | Acceptance Testing (results) | Unit & Integration, AI Module |
| 5 | Alpha & Beta Testing (plan·실행·results) | 위 전부 |

### Test Responsibility & Schedule (Iteration 2)

- **Who**: 컴포넌트(또는 아키텍처 레이어)마다 테스트 작성·유지 담당자 이름. 신규 코드 정책도 명시(예: 기능 작성자가 같은 PR에 테스트를 넣는다)
- **When**: 테스트 실행 시점(매 PR/푸시 CI, main 병합 전, nightly, 이터레이션 말). **PR 병합 전 반드시 통과해야 하는 테스트**를 지정

### Unit & Integration Testing (Iteration 2부터)

**Plan**
- **Frameworks**: 컴포넌트별 테스트 프레임워크, 모킹 라이브러리, 커버리지 도구 (예: JUnit + MockK + JaCoCo, pytest + pytest-cov)
- **Coverage goals by architectural pattern**: 아키텍처에 맞춰 레이어별 목표를 따로 잡고 **왜 다른지 설명**(UI는 낮게, 비즈니스 로직은 높게)
- **Scope & exclusions**: 커버리지에서 의도적으로 뺀 것(생성 코드, 서드파티 UI, 테스트 유틸)과 외부 의존성 격리 방법(mock, fake, 테스트 DB)
- **Reproducible commands**: 다른 개발자가 복붙해서 같은 리포트를 얻을 수 있는 정확한 명령과 필요 환경(Python/Node 버전, 환경변수)

**Results** (매 이터레이션 갱신)
- 테스트 날짜, 커밋 해시(또는 태그), 사용한 명령
- 컴포넌트별 커버리지를 목표와 비교한 **표** + 커버리지 리포트 **스크린샷**
- 테스트 수, pass/fail 수, 실패·스킵된 테스트와 그 사유. 목표 미달이면 이유와 대응 계획

권장 표 형식:

| Component | Frameworks | Target | Actual | Date | Command / Report |
|---|---|---|---|---|---|
| ViewModel | JUnit, MockK, JaCoCo | 80% | 83% | 10/31 | `./gradlew jacocoTestReport` |
| API Server | pytest, pytest-cov | 90% | 87% | 10/31 | `pytest --cov=api` |

### AI Module Testing (Iteration 3부터) — 미리 준비할 것

- **고정 평가셋**: 저장소에 커밋된 파일에 **최소 30개 케이스**(입력 + 기대 동작/정답 라벨). 경로를 명시. 제출 후 추가는 되지만 삭제·수정은 안 된다
- **Ground truth & 평가 설계**: 정답을 얻기 어려우면 과제에 맞는 평가 방법을 정하고 **사전에 조교와 상의**. 팀 내 라벨링, 사람 판단 수집, 사용자 스터디 등. 누가 라벨·평점을 매겼는지 기록
- **케이스별 판정 방법**: 스키마 검증, 키워드/루브릭, 수치 허용오차, 고정 루브릭 LLM-as-judge, 고정 척도 사람 평가 등. **완전 문자열 일치만으로는 안 된다**
- **임계값 사전 선언**: 결과를 보기 전에 선언하고 평가셋·임계값을 결과보다 먼저 커밋한다. 커밋 히스토리를 확인할 수 있다
- **테스트 설정과 명령**: 모델 이름·버전, temperature/seed, 프롬프트 버전, 실행 명령

### Acceptance Testing (Iteration 3 plan, Iteration 4 results)

- UAT용 user story 최소 5개. **Iteration 3 이후 수정 불가**
- 각 스토리의 구체적 acceptance criteria와 테스터가 따를 절차
- 결과는 스토리별 pass/fail, 날짜, 테스터, 기준 이탈 사항

### Alpha & Beta Testing (Iteration 5)

Alpha는 수업 내 외부인(다른 팀·조교)이 관찰 가능한 환경에서, Beta는 외부 사용자가 자기 기기에서 팀 없이 수행한다.
Alpha를 먼저 돌리고 심각한 문제를 고친 뒤 beta 빌드를 낸다.

### 보조 사항

- 분석 방법과 결과가 다른 곳(위키 페이지, 저장소 리포트)에 이미 있으면 **링크로 대체 가능**. 단 "pass rate 91%, threshold met" 같은 한 줄 요약은 이 문서에 남긴다
- 커버리지 스크린샷 등 이미지는 저장소 `docs/images` 폴더로 관리할 수 있다

## 6. AI Collaboration Report (가이드라인 5 v1.1)

- 이터레이션당 1개, 이터레이션 종료 시 작성
- **한 페이지(대략 500~700단어).** 프롬프트 로그가 길면 위키 하위 페이지로 빼고 본문엔 분석만 남긴다. 에이전트 응답 전문이나 전체 대화 기록은 넣지 않는다
- **팀 문서다.** 돌아가며 작성하되 **모든 구성원이 자기 입력 프롬프트와 AI 출력·수동 수정 메모를 제공**해야 하고, 이터레이션 단위 findings를 뽑을 때 각자의 대화 기록을 팀이 함께 검토한다
- 페이지명은 `AI Collaboration Report – Iteration N`, 사이드바에서 전부 링크
- 반드시 다루어야 하는 6개 항목
  - **a) Where AI was used**: 어떤 기능·파일·작업, 어떤 도구/모델. **의도적으로 AI를 쓰지 않은 곳도 명시**
  - **b) Prompt history**: 실제 보낸 입력 프롬프트를 **그대로 인용**. 다듬지 않는다. 실패한 어설픈 프롬프트가 가장 쓸모 있는 기록이다
  - **c) What AI did well**: 파일·PR·대략 절약 시간 같은 근거가 있는 구체 사례. 일반적 칭찬은 안 된다
  - **d) Where hallucinations occurred**: 모델이 뭐라고 주장했고, 왜 틀렸고, 어떻게 잡았고, 비용이 얼마였는지
  - **e) Which prompts you revised**: before → after와 왜 나아졌는지
  - **f) What you fixed by hand and why**: 왜 프롬프트를 멈추고 직접 고쳤는지
- **구체적이고 검증 가능하게.** 파일 경로+줄번호, 커밋 해시, PR 번호, 이슈 링크
- 보고서에서 언급한 수동 수정 근처에 짧은 주석을 달아 두면 좋다(예: `AI-generated; manually fixed by Alice, 2026-03-14`). 모든 AI 생성 코드를 표시할 필요는 없다
- **정직이 완성도보다 낫다.** "이번엔 AI를 안 썼다", "출력이 쓸모없어서 다시 썼다" 둘 다 완전한 답이다. AI를 얼마나 썼는지가 아니라 얼마나 명확히 성찰했는지로 평가한다
- 다음 이터레이션에 다르게 할 것 1~2줄(선택이지만 강력 권장)
- 대화 기록 검토에는 수업에서 제공한 [AI Agent Session Exporter](https://github.com/snuhcs-course/session-exporter)를 쓸 수 있다. 내보내기 전에 민감 정보가 없는지 확인한다

## 7. Project Schedule (xlsx)

구글 시트로 관리하고 이터레이션마다 xlsx로 내보낸다. 열 구성:

`Itr No. · ID · DESCRIPTION · TYPE · DEADLINE · PLANNED HOURS · ACTUAL END DATE · HUMAN HOURS · AGENT HOURS · STATUS · UNEXPECTED · FINAL COMMIT ID · 참여자별 역할(PM/Worker/Participant) · Prog/Non-Prog Hrs`

- 작업마다 **HUMAN HOURS와 AGENT HOURS를 분리**해서 기록한다
- 완료된 작업은 **FINAL COMMIT ID**를 채운다
- PM은 이터레이션마다 로테이션한다
