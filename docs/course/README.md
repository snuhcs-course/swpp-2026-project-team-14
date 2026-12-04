# 수업 과제 정리 (SWPP 2026 · Team 14)

강의자료와 과제 가이드라인, 팀 논의 기록을 한곳에 정리한 문서 묶음이다.
코드 문서(`docs/body-analysis`, `docs/wardrobe`, `docs/recommendation`)는 "어떻게 만들었는지"를 다루고,
이 폴더는 "교수님·조교님이 무엇을 언제 어떤 형식으로 요구하는지"와 "팀이 무엇을 결정했는지"를 다룬다.

| 문서 | 내용 |
|---|---|
| [submissions.md](submissions.md) | 제출물별 요구사항 전체. 가이드라인 원문 기준. 파일명 규칙, 반드시 들어가야 하는 항목, 이터레이션별 일정 |
| [decisions.md](decisions.md) | 팀 결정 기록. 아이디어 변천, 기술 스택, 역할 분담, 모델 선택, 조교 피드백 |
| [iteration-3-status.md](iteration-3-status.md) | 현재 이터레이션(10/23~11/06) 스케줄 작업 번호·담당, Iteration 2에서 남은 것 |
| [iteration-2-status.md](iteration-2-status.md) | Iteration 2(10/09~10/23) 당시 점검표 |
| [lecture-notes.md](lecture-notes.md) | 강의 요약과 문서·코드에 반영할 원칙 |
| [ai-handoff.md](ai-handoff.md) | 다른 AI에게 넘길 프로젝트 전체 맥락(영어): 팀, 수업 규칙, 구조, 결정, 지금까지의 이력, Iteration 3 브리프 |

## 지금 기준 한 줄 요약 (2026-10-28)

- **Iteration 2는 끝났다.** 채팅(PR #28)과 커버리지(PR #30)까지 `main`에 들어갔고 `iteration-2-demo`도 갱신됐다.
- **Iteration 3 (10/23~11/06), PM 문동건.** Heuristic Evaluation은 11/04(수), HE APK는 11/03(화) 23:59까지다(10/28 확정, 강의자료의 11/01·11/02 일정에서 바뀜).
- Iteration 3 브리프와 그룹별 범위는 [ai-handoff.md](ai-handoff.md) 11절에 있다. 최종 스케줄(20개 작업, 담당 확정)은 팀 Google Sheet가 원본이고 [iteration-3-status.md](iteration-3-status.md)에 옮겨 두었다. 이 폴더의 xlsx 파일들은 이전 초안이다.
- [iteration-2-status.md](iteration-2-status.md)는 Iteration 2 당시 점검표라 지금 상태와 다르다.

## 원본 자료 위치

강의자료·가이드라인 원본은 저장소에 넣지 않는다. iCloud 공유 폴더에 있다.

```
소프트웨어 개발의 원리와 실습/
├── Week *.pdf                      # 강의 노트
├── tutorial/Tutorial *.pdf         # 실습 자료 (Tutorial 07이 테스트)
├── [SWPP-2026] Project Schedule.pdf
└── project/
    ├── guideline/                  # 과제 가이드라인 1~5 + proposal 예시
    ├── iteration 1/                # 제출본, 목업, 와이어프레임, DB 스키마 노트
    └── iteration 2/                # 이번 이터레이션 공지, Tutorial 07
```
