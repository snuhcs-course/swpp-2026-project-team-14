# 강의 요약과 적용할 원칙

`소프트웨어 개발의 원리와 실습/` 루트의 강의 노트와 `tutorial/` 실습 자료를 정리했다.
가이드라인처럼 강제 사항은 아니지만, **문서와 코드가 강의에서 가르친 용어·형식을 따르면 평가가 수월하다.**

| 주차 | 주제 | 우리 프로젝트에 쓰이는 지점 |
|---|---|---|
| 1 | Course Overview | 이터레이션 구조, 평가 항목 |
| 2-1 | Software Process | 왜 이터레이션마다 문서를 갱신하는지 |
| 2-2 | Project Overview | 이터레이션별 제출물 정의, AI Collaboration Report 항목의 원 출처 |
| 3-1, 3-2 | Project Management | 스케줄표, PM 로테이션, 공수 추정 |
| 4-1 | Requirements and Specifications | user story, acceptance criteria, 와이어프레임 |
| 4-S | Formative Study | 사용자 조사 방법. Iteration 3 Heuristic Evaluation 대비 |
| 5-1 | Version Control (GIT) | 브랜치 전략, PR 흐름 |
| 5-2 | Software and Code Quality | 코드 품질, 복잡도, 리뷰 |
| 5-2 | Specifications in Agentic Coding | AI 에이전트에게 명세를 주는 방법 |
| 6 | Testing (Part I) | oracle, RIP 모델, 테스트 레벨, test double. **공유 폴더에 PDF가 없다** (영상 강의였다). Week 7 앞부분 recap으로 내용 확인 가능 |
| 7-1 | Testing (Part II) | **테스트 케이스 설계, 커버리지, 뮤테이션, CI/CD** |
| 8-1 | Testing (Part III) | **AI가 쓴 테스트의 oracle 문제, 에이전트 시스템 평가** |
| 8-2 | Usability | 사용성 평가. Iteration 3~5 대비 |
| Tutorial 07 | Testing | 실습 코드. Iteration 2 테스트 작성의 직접적 참고 자료 |

---

## 1. 테스트 (Week 6~8) — 지금 가장 중요한 부분

### 다섯 가지 질문

강의는 테스트를 다섯 질문으로 정리한다. Testing Documentation을 쓸 때 이 틀을 그대로 쓰면 좋다.

| 질문 | 내용 | 주차 |
|---|---|---|
| Q1 | 무엇이 올바른가? (oracle, fault vs. failure, V&V) | 6 |
| Q2 | 어느 규모에서? (unit / integration / E2E, test double) | 6 |
| Q3 | 어떤 입력으로? (equivalence, boundary, pairwise, control flow, state) | 7 |
| Q4 | 얼마나 하면 충분한가? (coverage, subsumption, mutation) | 7 |
| Q5 | 언제 어디서? (automation, regression, TDD, CI/CD) | 7 |

### 테스트 케이스 설계 (Week 7-1)

입력 공간 기준(블랙박스)

- **Equivalence testing**: 입력을 프로그램이 같게 다루는 클래스로 분할한다. 분할은
  disjoint·complete·nonempty여야 한다. 출력으로도 분할할 수 있다
- **Boundary testing**: 각 클래스의 경계에서 테스트한다. 0, min/max, 빈 집합, 빈 문자열,
  null, `>` vs `>=` 혼동, off-by-one, overflow. 경계 위·바로 안·바로 밖 세 지점
- **Pairwise testing**: 모든 조합 대신 모든 값 쌍을 한 번 이상 덮는다

코드·동작 기준(화이트박스)

- **Control-flow**: statement / branch / condition / path coverage
- **State-based**: 상태·이벤트·가드·전이. 유효한 전이와 거부되어야 하는 이벤트를 모두 테스트

정확한 기대 출력을 쓰기 어려울 때

- **Property-based**: 모든 입력에 대한 성질을 선언한다 (`reverse(reverse(xs)) == xs`)
- **Metamorphic**: 관련된 입력들의 출력 사이 관계를 확인한다
  (검색에 필터를 추가하면 결과는 부분집합)

> **우리 프로젝트에 바로 맞는 것**: 추천 엔진과 라벨링은 "정답 코디"를 쓰기 어렵다.
> metamorphic 관계가 잘 맞는다 — 옷을 하나 고정하면 결과에 그 옷이 포함되어야 하고,
> 옷장에 옷을 추가하면 후보가 줄어들 수 없고, 체형이 커지면 작은 옷이 추천에서 빠져야 한다.
> 치수 계산은 boundary testing이 맞는다(사진 가로 픽셀이 4의 배수가 아닐 때 MediaPipe가
> 서버를 죽인 PR #15 버그가 정확히 경계 케이스였다).

### 분할을 적어 둘 것

강의는 테스트 전략을 **주석으로 기록하고 테스트 이름을 그 부분집합 이름으로 짓기**를 권한다.
리뷰어가 테스트를 다 읽지 않고도 빠진 클래스를 찾을 수 있다.

```kotlin
// Testing strategy for ShoppingCart.total()
// partition on items: 0, 1, >1
// partition on sum: 0, 1..49,999, 50,000, >50,000
// cover each part (not every combination)

@Test fun total_noItems_returnsZero()
@Test fun total_oneItemJustBelowThreshold_noDiscount()
@Test fun total_manyItemsAtThreshold_appliesDiscount()
```

### 커버리지 (Week 7-1)

- 커버리지 = 실행된 요소 / 전체 요소. statement와 branch가 가장 흔하다
- **Google 가이드라인: 60% acceptable, 75% commendable, 90% exemplary**
- 레벨: C0 statement → C1 branch → C1+ condition → MC/DC → C2 path
- **Condition coverage는 branch coverage를 subsume하지 않는다**
- Cyclomatic complexity = 결정 지점 + 1. NIST 권고는 메서드당 **CC < 10**
- **커버리지는 올바름이 아니다.** assertion이 0개여도 100% 커버리지가 나온다.
  커버리지는 "테스트 안 된 영역을 찾는 데" 쓰고 품질 증명서로 쓰지 않는다

> Testing Documentation의 Plan에 목표를 쓸 때 이 숫자들을 근거로 인용하면 자연스럽다.
> 또 "왜 UI는 낮고 로직은 높은가"를 설명하라고 가이드라인이 요구하는데,
> 커버리지의 한계를 언급하면서 쓰면 설명이 된다.

### AI가 쓴 테스트 (Week 8-1) — 우리 상황 그대로

핵심 주장: **생성은 확장되지만 검증은 확장되지 않는다.**

- **Coupled oracle 문제**: 모델이 구현을 잘못 짜고, 그 구현을 보고 테스트를 만들면
  코드와 테스트가 서로 동의하면서 둘 다 명세를 위반한다. CI는 초록색인데 요구사항은 깨져 있다
- 강의 예시: 명세가 "5만원 **이상** 10% 할인"인데 구현이 `> 50_000`이고 테스트도
  `total_atThreshold_noDiscount`로 통과한다. **명세에서 가져온 oracle(45,000 기대)만 잡아낸다**
- 해결: oracle을 에이전트 밖에서 가져온다 — 명세, 계약, 참조 데이터, 사람
- 생성된 테스트는 **검토 대상 산출물이지 ground truth가 아니다**
- 확인된 실패는 영구 regression 테스트로 만든다

> 우리 코드는 상당 부분이 AI 생성이고 PR #23에서 101개 파일에 그 사실을 주석으로 표시했다.
> Testing Documentation에서 **"AI가 만든 테스트의 oracle을 어디서 가져왔는지"**를 한 단락
> 적으면 강의 내용을 정확히 반영한 셈이 된다. 실제로 그런 사례가 이미 있다 —
> PR #26의 `Instant.parse` 버그는 기존 응답 테스트가 잡지 못했고, 실제 Django 응답
> 형식(= 외부 oracle)으로 테스트를 다시 써서 잡았다.

### Flaky 테스트

신뢰를 깨는 것으로 강의가 따로 다룬다.
PR #26 기록에 "온보딩 영속성 테스트가 한 번 실패하고 코드 변경 없이 단독 실행·재실행에서
통과했다"는 사례가 있다. **이건 flaky 테스트 후보다.** Testing Documentation의 Results에
"known failing or skipped tests with justification" 항목이 있으므로 여기에 적는 것이 맞다.

---

## 2. 코드 품질 (Week 5-2)

- 복잡도를 낮게 유지한다 (CC < 10)
- 리뷰 가능한 단위로 PR을 나눈다
- 우리 팀 규칙(이슈 → 브랜치 → PR의 Summary/Changes/Test Result)이 이미 이 방향이다

## 3. Agentic coding에서의 명세 (Week 5-2)

- 에이전트에게는 "무엇을 만들지"가 아니라 **"무엇이 완료인지"**를 줘야 한다
- 성공 기준은 명세에 고정하고, 에이전트는 코드와 테스트만 반복한다
- AI Collaboration Report의 e) prompt revision 항목이 정확히 이 연습이다.
  Iteration 1·2 보고서의 before/after 사례들이 모두 "목표를 더 좁게 명시했더니 나아졌다"는 패턴이다

## 4. 사용성 (Week 8-2, Week 4-Supplementary)

Iteration 3의 **Heuristic Evaluation(11/02)** 과 Iteration 5의 Alpha·Beta 테스트에서 쓰인다.
지금 할 일은 없지만, 10/07 조교 피드백의 **"task completion time 같은 지표로 평가하라"**
가 여기에 연결된다. 추천을 받아 코디를 확정하기까지 걸리는 시간을 재는 방식이 될 것이다.

## 5. Tutorial 자료

`tutorial/` 폴더에 실습 자료가 있다. Iteration 2에서 직접 참고할 것은 **Tutorial 07. Testing**이다
(`project/iteration 2/`에도 같은 파일이 들어 있다). 그 외:

- Tutorial 02: Codex로 백엔드 개발 + 클라우드
- Tutorial 03: 에이전트 기초
- Tutorial 05: 센서와 ML 추론 — 체형 분석·AR 측정과 관련
- Tutorial 06: SDD (명세 주도 개발)
