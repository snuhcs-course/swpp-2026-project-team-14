# Iteration 3 진행 상황 (10/23 ~ 11/06, PM 문동건)

2026-10-28 기준. 전체 브리프(제출물, 그룹별 범위, 작업 규칙, 완료 기준)는 [ai-handoff.md](ai-handoff.md) 11절에 있다. 이 문서는 확정된 스케줄 표와 아직 남은 일을 정리한다.

## 0. Heuristic Evaluation 공지 (10/29 수신)

HE는 **11/4(수) 수업 시간**이다. 평가자 4~5명이 usability heuristics로 앱을 평가하고, TA와 교수님도 참여한다.

| 준비물 | 내용 | 마감 |
|---|---|---|
| APK | 설치해서 실행할 수 있는 APK를 **ZIP으로 압축해 eTL에 제출**한다 | 11/3(화) 23:59 |
| 배부 기기 | 제출한 APK로 팀 기기에 설치하고 정상 실행을 미리 확인한다 | HE 전 |
| 노트북 | 팀별 2대 | 11/4 |
| 더미 데이터·테스트 계정 | 평가자가 앱 컨셉과 주요 흐름을 바로 볼 수 있게 준비한다 | HE 전 |
| 서버 | 평가 시간 동안 서버를 켜 두고, 평가 기기에서 접속되는지 미리 확인한다 | 11/4 |
| 개인 기기 | 평가 인원이 늘 때를 대비해 개인 Android 기기에도 설치해 온다. 갤럭시가 아닌 기기나 추가 기기는 따로 문의한다(여분이 있을 때만 대여) | 11/4 |

템플릿은 `project/iteration 3/Week 10. HE Template.xlsx`(iCloud)다.

- 시트는 8개다(R1 Evaluator 1~4, R2 Evaluator 1~4). 라운드 2개에 평가자 4명씩으로 보인다.
- 각 시트에서 Nielsen 10개 휴리스틱마다 Severity(0 No problem ~ 4 Usability catastrophe 드롭다운), 이유(Reason for Ratings), 개선 제안(Suggestions/Recommendations)을 쓰고, 마지막 행에 Additional Comments를 쓴다.
- 공지는 템플릿을 "참고하여 앱을 개선"하라고 한다. HE 전에 팀이 템플릿으로 먼저 자체 점검하면 좋다.
- HE 후에는 평가자별 severity를 합쳐서 3~4부터 고친다(P18). 기한 안에 못 고친 것은 wiki에 계획으로 남긴다.

## 1. 스케줄 표 (최종, 2026-10-28)

팀 Google Sheet의 Schedule 시트 28~47행이 원본이다. `docs/course/`에 있는 xlsx 파일 두 개(`... - Iteration 3.xlsx`, `... (new).xlsx`)는 이전 초안이라 이 표와 다르다. 쓰지 말 것.

10/28 Downloads 내보내기로 확인한 결과: 담당자 열이 맞고, U~X 함수가 모든 행에서 자기 행을 가리킨다. Metrics 함수와 차트 5개도 정상이고 오류 셀은 없다.

| ID | 작업 | 종류 | 마감 | 계획(h) | 담당 |
|---|---|---|---|---|---|
| P1 | Iteration 3 kickoff meeting | Team meeting - iteration kickoff | 10/23 | 1 | 전원 (10/28 완료, 1h) |
| P2 | Heuristic Evaluation | Milestone - HE | 11/2 | 1.25 | 전원 |
| P3 | Review midterm feedback and finalise the Iteration 3 plan | Team meeting - iteration review | 10/28 | 1 | 전원 (10/28 완료, 1h) |
| P4 | Implement virtual try-on (CatVTON, FASHN VTON 1.5, Google Vertex AI Virtual Try-On) | Programming - features | 11/3 | 8 | 정현우 |
| P5 | AI module test: recommendation model and API latency | Testing - unit | 11/4 | 2 | 정현우 |
| P6 | Add ViewModel unit tests (Auth, GuestImport) | Testing - unit | 11/4 | 1 | 정현우 |
| P7 | Multi-garment registration from a worn-outfit photo (try-off, e.g. TEMU-VTOFF) | Programming - features | 11/3 | 6 | 최주현 |
| P8 | Add photo registration as an option in the onboarding wardrobe step | Programming - features | 11/3 | 3 | 최주현 |
| P9 | AI module test: garment analysis and body analysis | Testing - unit | 11/4 | 2 | 최주현 |
| P10 | Add ViewModel unit tests (Wardrobe, GarmentAnalysis) | Testing - unit | 11/4 | 1 | 최주현 |
| P11 | Show recommendation reasons and add an in-chat satisfaction rating | Programming - features | 11/3 | 2 | 김기환 |
| P12 | Outside-wardrobe product recommendation and "match this item" | Programming - features | 11/3 | 2 | 김기환 |
| P13 | AI module test: chat | Testing - unit | 11/4 | 2 | 김기환 |
| P14 | Add ViewModel unit tests (Chat, Home) | Testing - unit | 11/4 | 1 | 김기환 |
| P15 | Build the Heuristic Evaluation APK | Milestone - preparation | 11/4 | 1.5 | 김기환 |
| P16 | Mid-iteration check-in | Project Management - update | 11/1 | 0.5 | PM + 전원 |
| P17 | Write the acceptance test plan and update requirement, design and testing documents | Documentation | 11/5 | 2 | PM + 전원 |
| P18 | Integrate Iteration 3 features, fix HE issues & test integrated user flow | Testing - integration | 11/5 | 1 | PM + 전원 |
| P19 | Prepare the iteration-3-demo branch and AI collaboration report | Deployment - working demo | 11/5 | 1 | PM + 전원 |
| P20 | Iteration review & retrospective | Team meeting - iteration review | 11/6 | 1 | PM + 전원 |

혼자 맡은 계획 시간은 정현우 11h, 최주현 12h, 김기환 8.5h다.

그룹별 범위(3D 마네킹 피팅, 평소 사진으로 옷 등록, 추천 이유·만족도·상품 추천)는 ai-handoff.md 11절의 "Product work"에 있다.

## 2. 남은 확인 사항

- **HE 날짜 확정 (10/29 공지):** HE는 11/4(수)이고 APK(ZIP) 제출은 11/3(화) 23:59다. Week 2-2 강의자료의 11/1·11/2 일정은 바뀌었다. 스케줄에서 P2를 11/2에서 11/4로, P15를 11/4에서 11/3으로 고친다. P8·P11(HE에 보여 줄 화면)은 11/3 그대로 둔다.
- **조교 미팅(11/04) 행이 없다.** 넣을지는 PM이 정한다.
- **P12(2h)와 P4(8h)는 계획보다 오래 걸릴 가능성이 크다.** 팀은 계획 시간을 그대로 두고 실제 시간으로 기록하기로 했다.
- **AI 모듈 테스트(P5, P9, P13)는 평가셋과 통과 기준을 결과보다 먼저 커밋한다.** 커밋 기록을 확인할 수 있다.
- **ViewModel 테스트(P6, P10, P14)는 실제 JVM 테스트 코드다.** `kotlinx-coroutines-test`로 작성하고 위키에 커버리지를 기록한다. Iteration 2의 개선 조치다(33.9 % / 30.0 %, 목표 60 % / 40 %).
- **P12의 상품을 try-on으로 보여 주는 부분은 P4가 끝나야 한다.** 그 전에는 채팅으로 먼저 보여 준다.
- **P4의 피팅 모델들은 2D 이미지 한 장을 만든다.** 마네킹을 정면·측면·후면으로 렌더링해서 각각 입히는 방법이 있다. 3D가 준비되지 않으면 Iteration 4로 넘긴다(10/28 회의).

## 3. Iteration 2에서 남은 것 (10/27 GitHub 확인, 10/28 스케줄 반영)

| 항목 | 상태 |
|---|---|
| `main` = `558e0bc`, `develop` = `9ebba23` | `main`이 배포 봇 커밋 2개만 앞서고 코드는 같다. 로컬 `develop`은 22커밋 뒤져 있었다(`git pull --ff-only`). |
| 열린 이슈·PR | 없다. Iteration 3 이슈는 아직 하나도 만들지 않았다. |
| `backend/.coverage`, `backend/coverage.json` | 아직 `develop`에 커밋돼 있다. `.gitignore`에는 있으니 `git rm --cached`로 지우면 된다. |
| 원격 `29-test-coverage` 브랜치 | 머지됐는데 남아 있다. |
| 스케줄 Iteration 2 P17(킥오프) | 해결됐다. 10/14, 1h로 채워졌다. |
| AI Collaboration Report – Iteration 2 | 약 8,100단어다. 가이드라인은 한 페이지(500~700단어)다. Iteration 3 리포트는 처음부터 길이를 지킨다. |
| 위키 `AI-Collaboration-Report-–` | Iteration 1 리포트 복사본이 남아 있다. 지울지는 팀이 정한다. |
| Design Documentation | 채팅을 "implemented on `develop`"이라고 적은 줄이 있다. 지금은 `main`에 있다. |
| Testing Documentation §3, §4 | "To be completed in Iteration 3"으로 비어 있다. 이번 이터레이션에 채울 부분이다. |
| Meeting Log | 10/28 회의 기록이 올라갔는지 확인할 것. 10/26 발표 Q&A는 아직 없었다(10/27 기준). |
