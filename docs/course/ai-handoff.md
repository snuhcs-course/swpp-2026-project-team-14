# StyleMate: context for another AI assistant

As of **2026-10-28**, early in Iteration 3 (schedule final, owners assigned). Written for an AI agent that is new to the project.

- Sections 1–9 give the background.
- Section 10 summarises the long Claude Code session this file comes from.
- Section 11 is the Iteration 3 brief.

Treat anything marked *(unverified)* as something to check before relying on it.

---

## 1. The project in one paragraph

StyleMate ("Your AI Fashion Partner") is the team project of **team 14 ("0103")** in *Software Development Principles and Practice* (SWPP), 2026 Fall, SNU HCS Lab (Prof. Youngki Lee).

It is an **Android app with a Django backend** for ordinary university students. The app:

- learns the user's body from two photos,
- digitises their wardrobe with AR measurement and AI garment analysis,
- recommends outfits **only from clothes the user owns**, using a model trained on the AI Hub K-Fashion dataset,
- lets the user edit an outfit by chatting.

The course grades the **development process**: wiki documents, schedule, demo branches, PM rotation, testing evidence and AI-use reports. The final product counts too, but process is what is assessed throughout.

## 2. Team

| Member | GitHub | Main areas so far | Iteration 3 role |
|---|---|---|---|
| Dongkun Moon (문동건), the user of this session | `moondongkun` | Body analysis (Iter 1), recommendation model and outfit APIs (Iter 2), coverage tooling and Testing Documentation | **PM** |
| Ki Hwan Kim (김기환) | `LOV-ING-U` (commits also as "KKH") | Infrastructure, CI/CD, deployment, auth and account APIs (PR #27), APK releases; Iteration 2 PM | Worker |
| Hyeon U Jeong (정현우) | `jhu-01` | Wardrobe: AR capture, HRNet landmarks, Gemini garment analysis; login and onboarding (PR #26) | Worker |
| Juhyeon Choi (최주현) | `cheeze-hyeon` | Planning, wireframes, Iteration 1 PM; chat / conversational outfit editing (PR #28); proposed the virtual try-on models | Worker |

PM rotation (from the schedule's Overview sheet):

| Iteration | PM |
|---|---|
| 1 | 최주현 |
| 2 | 김기환 |
| 3 | **문동건** |
| 4 | 정현우 |
| 5 | 정현우 |

The team chats in **KakaoTalk**. Most discussion, including informal code review, happened there.

## 3. Course structure and rules

### Timeline

| Phase | Dates | Milestone |
|---|---|---|
| Pre-iteration + Iteration 1 | 09/21 – 10/09 | Proposal 09/18, refined proposal 09/25 |
| Iteration 2 (Implementation & Testing) | 10/09 – 10/23 | Midterm presentation 10/21 and 10/26 (team 14 presented 10/26) |
| **Iteration 3 (Advanced Testing and Evaluation)** | **10/23 – 11/06** | **HE APK due Tue 11/03 23:59; Heuristic Evaluation Wed 11/04** (moved from the slides' 11/01–11/02); TA meeting Wed 11/04 |
| Iteration 4 (Hardening) | 11/06 – 11/20 | UAT APK due Fri 11/13; UAT 11/16 and 11/18 |
| Iteration 5 (Release and Beta Testing) | 11/20 – 12/04 | Alpha / beta testing |
| Post | – | Final submission Wed 12/09 23:59; final presentation (poster) Mon 12/14 |

Sources: Week 1 Course Overview p.23–24 and Week 2-2 Project Overview p.8. Both are in the iCloud folder listed in section 12.

### Every iteration

- **Wiki pages kept up to date, in English:**
  - Requirements & Specifications
  - Design Documentation
  - Testing Documentation (from Iteration 2)
  - Meeting Log
  - AI Collaboration Report – Iteration N, with an "Iteration N – Prompt Log" subpage
- **`iteration-N-demo` branch:** a root README (how to run, environment, features, progress, known limitations) and a short demo video.
- **Project schedule:**
  - Kept in Google Sheets and exported as xlsx.
  - Every task records human hours and agent hours separately, plus a final commit ID.
- **eTL ZIP:** `team14-iterN.zip` containing:
  - `team14-iterN-reqspec.pdf`
  - `team14-iterN-design.pdf`
  - `team14-iterN-testing.pdf`
  - `team14-iterN-schedule.xlsx`
  - `team14-iterN-AI-collaboration-report.pdf`
  - The Prompt Log is linked, not attached. **Wrong file names cost points.**
- **TA check-in** once per iteration: a working increment, documents, schedule vs. plan, git activity, AI use.

### Guideline details that matter

- **Requirements:**
  - User stories in Connextra form with Given-When-Then acceptance criteria.
  - **The UAT user stories chosen by the end of Iteration 3 cannot change afterwards**, and every feature in the stories must be built.
- **Testing Documentation:**
  - Iteration 2 added Test Responsibility & Schedule and Unit/Integration (plan and results).
  - Iteration 3 adds **AI Module Testing**: a frozen set of at least 30 cases, thresholds committed **before** results (git history may be checked), no exact-string-only judging. It also adds the **Acceptance Testing plan**.
  - Plans are commitments: a changed target keeps the original next to it, with a reason.
- **AI Collaboration Report:**
  - One page, about 500–700 words, six items, as a team document.
  - The TA confirmed that prompts may be **edited into a structured form** instead of quoted verbatim.
  - Code written by AI carries a header comment such as `# AI-generated with Claude Code (…), <date>, reviewed by <name>`.
- **Distilled notes** (in Korean) are in the repo at `docs/course/`: `submissions.md`, `decisions.md`, `lecture-notes.md`, `iteration-2-status.md`. Read these before the PDFs.

## 4. Product and architecture (on `main`, 10/23)

### Features

- **Accounts:** login is required. ID/password only, with no social login or password recovery.
  - Eight-step onboarding with a style profile (preferred fits, moods, colours).
  - Manual import of old on-device data.
- **Body analysis:**
  - Front and side photos plus height (required); weight and gender optional.
  - On the server: MediaPipe pose and person mask → geometric widths and depths → cm.
  - Then a learned ridge correction and a loose-clothing detector.
  - The result screen shows a body figure, measurements and neutral insights.
  - Photos are deleted after analysis.
- **Wardrobe:**
  - AR capture with ARCore (back side) proposes measurement points; HRNet garment-landmark ONNX runs on the server.
  - Tops and outerwear also get a front photo.
  - Gemini (`gemini-3.5-flash-lite`) suggests name, category, colours and details.
  - The app computes **recommendation labels** (fit, length, sleeve, season) from the garment's measurements and the body; the user confirms them.
- **Recommendation** (`backend/recommendation`, `apps/outfits`):
  - Candidate filtering → compatibility from PMI statistics and a **masked self-attention transformer** (K-Fashion, ONNX) → body/fit, colour, season/weather (Open-Meteo) and taste scores → MMR for diversity.
  - Home screen shows "오늘의 코디" (today's outfits); 코디북 (Codibook) holds saved outfits; likes and dislikes feed per-account taste weights.
  - Fill-in-the-blank score (4 options): **app 48.8 %**, PMI alone 44.5 %, chance 25 %.
  - The top+bottom-only retrain (Iteration 2, P21) scored 48.5 %, so it was rejected.
- **Chat** (PR #28): conversational outfit editing that keeps locked items and constraints as structured state and uses the recommendation engine.

### Stack and deployment

| Part | Details |
|---|---|
| Android | Kotlin, Jetpack Compose |
| Backend | Django REST, MySQL 8.4, garment photos on a PVC |
| Deployment | k3s with Argo CD (GitOps). GitHub Actions builds the image, pushes it to GHCR, and Argo CD tracks `main`. **A push to `main` that touches `backend/` redeploys automatically** (bot commits titled `deploy: backend sha-…`). |
| Server history | OCI → GCP → AWS were abandoned → Azure for Students VM (Iteration 1) → **SNU course CPU server** (from 10/18, PR #27) |
| Extra resources | A GPU server (`gpu16`) and an OpenRouter team key with a $100 limit were assigned. **Credentials exist only in KakaoTalk and must never be committed.** |

**The GPU server matters for virtual try-on in Iteration 3.** Earlier in this session I said "our server is CPU-only". That is true of the deployment server, but `gpu16` exists *(availability unverified)*.

## 5. Repository

GitHub: `snuhcs-course/swpp-2026-project-team-14` (public). Wiki: the same repo's wiki.

```
backend/   Django: apps/{users, body_profiles, wardrobe, outfits}, body_analysis/ (pipeline),
           recommendation/ (engine, models/), scripts/ (offline: benchmark, K-Fashion training), tests/
frontend/  Android app: com.swpp.stylemate.{data/(chat, recommendation, wardrobe), ui/(chat, home, profile, wardrobe, components, theme)}
infra/     Argo CD app + k8s manifests (backend, mysql, storage, ingress, config)
docs/      body-analysis/, deployment/, login/, recommendation/, wardrobe/   (+ untracked docs/course/ on the user's PC)
.github/workflows/  backend-ci.yaml, frontend-ci.yaml, backend-release.yaml
AGENTS.md  instructions written for the login feature (Korean); may be outdated
```

### Branches and flow

- `main` ← `develop` ← per-issue branches named `<issue#>-short-name`.
- Merge feature PRs into `develop` with a **merge commit** (no squash, so `develop` and `main` keep the same history). Merge `develop` → `main` at the end of an iteration.
- Demo branches: `iteration-1-demo`, `iteration-2-demo`.
- Leftover: `29-test-coverage` (merged and safe to delete).
- **Merges into `develop` do not auto-close issues.** The default branch is `main`, so close issues by hand.

### Formats (team convention)

| Item | Format |
|---|---|
| Issue | `[Prefix] Verb …` (Feat / Fix / Add / Refactor / Docs / Misc), body **Background / Requirement / Test Plan** |
| PR | `#issue: Title (Pn)`, body **Summary / Changes / Test Result** (checklist) |
| Commit | `prefix: suffix` (feat, fix, add, refactor, docs, etc) |

Schedule P-numbers go in titles and requirement lines. Recent issues and PRs are written in English; older ones in Korean.

### Tests and coverage (commands in `backend/README.md` and the wiki Testing Documentation)

- **Backend:** `pytest` (142 tests) and the Django runner (`manage.py test apps.users apps.wardrobe apps.outfits --settings=config.test_settings`, 110 tests).
  - coverage.py via pytest-cov writes one combined data file.
  - Statements 94.3 %, branches 86.1 %.
- **Android:**
  - JVM unit tests: 95.
  - Device tests: 42, of which 3 are opt-in live-server tests.
  - JaCoCo via AGP: `createDebugUnitTestCoverageReport`; `-PandroidTestCoverage createAggregatedCoverageReport` for unit and device tests together.
  - Per-layer script: `frontend/scripts/coverage_by_layer.py`.
  - ViewModel coverage is below target: 33.9 % / 30.0 % against 60 % / 40 %.
- CI posts the coverage tables in the run summary and uploads the HTML reports.
- **Committed by mistake:** `backend/.coverage` and `backend/coverage.json` came in with commit `0daa9f5` ("bump app version"). They should be removed from git; both are already in `backend/.gitignore`.

### PR history

| PR | What |
|---|---|
| #12, #15, #16 | Body analysis |
| #18, #20 | Wardrobe |
| #21 | Iteration 1 demo |
| #23 | AI code markers |
| #25 | Recommendation (P20, P21) |
| #26 | Login and onboarding |
| #27 | Login-required app, Gemini 3.5 Flash-Lite, 3 Gi memory, server move |
| #28 | Chat |
| #30 | Coverage tooling (P29, issue #29) |
| #32 | `develop` → `main` |

## 6. Decisions and constraints to respect

### Product

- Recommend **only from the user's own wardrobe**. K-Fashion is training data and must not be shown as products. Outside-wardrobe product recommendation is planned for Iteration 3 with its own data source.
- No shoes or hats: K-Fashion has none.
- A front photo is required for tops and outerwear.
- One fit control in the editor.
- No care-label photo.
- K-Fashion terms are kept as-is (no friendly display names).
- Neutral body-insight wording (no "비만"-style labels).

### Data and law

- **Never commit K-Fashion / AI Hub data**, cut-outs or preprocessed files. AI Hub forbids redistribution and the repo is public. The data lives in `kfashion_dataset/` (gitignored) and `C:\Users\dongk\Downloads\K-Fashion 이미지`.
- Musinsa crawling is not allowed: its robots.txt blocks bots.
- **Men's-data experiment (test only, never in git):**
  - Uses AI Hub "연도별 패션 선호도" (dataSetSn 71446) with Gemini auto-labelling.
  - Waits for the user's AI Hub application and a check of the terms.
  - Plan: `~/.claude/plans/wobbly-zooming-sutton.md`.

### Privacy and security

- User photos are deleted after processing; virtual try-on needs explicit consent.
- **Never print or commit secrets.** That covers `backend/.env` and the Gemini key.
- A KakaoTalk chat export once contained SSH private keys and API keys in plain text. Never copy chat exports into the repo, the wiki or an AI prompt verbatim.

### Process

- Show issue and PR text to the user before posting. Push only with the user's OK.
- **Do not add AI attribution** (Co-Authored-By, "Generated with …") to commits, issues or PRs.
- Do not edit teammates' code or wiki sections without asking; report problems to the owner instead. Bulk wiki edits touch only the user's parts.

## 7. History so far

### Iteration 1 (09/21 – 10/09)

- **Topic:** chosen over senior-phishing and diet ideas. The target was narrowed to ordinary university students and the core to "my wardrobe → outfits", with AI extensions.
- **TA feedback:**
  - 09/22: sharpen the difference from Acloset, Whering and Indyx; keep conversational edits as structured state; treat external shopping as an extension.
  - 10/07: keep the search space small, focus on recommendation variety, evaluate with task time and latency, document the model choices.
- **Body analysis (P9, P10, Dongkun):** described under Features in section 4; synthetic benchmark accuracy 98.7 % (underwear) / 81.5 % (loose clothes), with synthetic bodies so optimistic.
- **Wardrobe (P11, P12, Hyeon U).**
- **Infrastructure and GitOps (Ki Hwan).**
- **Process:** first wiki pages, `iteration-1-demo`, AI report and prompt log.

### Iteration 2 (10/09 – 10/23, PM Ki Hwan)

- **Login and onboarding** (PR #26, Hyeon U), then the **login-required app and infra fixes** (PR #27, Ki Hwan).
- **Recommendation integrated into the app** (PR #25, Dongkun): body-based garment labels, outfit tables and APIs, home and Codibook, the front-photo step. The top+bottom retrain was compared and rejected.
- **Chat** (PR #28, Juhyeon).
- **Coverage tooling and the first Testing Documentation** (PR #30, Dongkun; Ki Hwan fixed two unstable tests and the layer filter in review).
- **Midterm presentation** on 10/26.
- **TA feedback 10/21:**
  - Remove member names from wiki headings.
  - Make the diagrams readable in light mode.
  - Archive the fill-in-the-blank questions, add baselines (untrained model, plain LLM), and show the reasons behind each recommendation.
  - Measure latency; use body data beyond filtering.
  - Set up review pairs.
- **Midterm Q&A (10/26) → Iteration 3 plans:**
  - Register clothes from a worn-outfit photo (try-off model).
  - The evaluation is agreement with dataset labels, plus satisfaction collected through chat.
  - Virtual try-on, possibly a 3D side view.
  - Outside-wardrobe products linked to style and budget, plus "match this item".

## 8. Current state (2026-10-28)

- **Repo (checked 10/27):** `main` = `558e0bc`, `develop` = `9ebba23`; `iteration-2-demo` is updated. No Iteration 3 issues, branches or PRs yet.
- **Iteration 3 schedule is final** in the team Google Sheet (Schedule rows 28–47, P1–P20):
  - Groups and owners: group 1 (P4–P6) 정현우, group 2 (P7–P10) 최주현, group 3 (P11–P15) 김기환. The rest are PM and team rows.
  - The full table is in section 11 and in `docs/course/iteration-3-status.md`.
  - A 10/28 export (`Downloads\[SWPP-2026] Project Schedule.xlsx`) was checked: owner columns, all U–X formulas, the Metrics formulas and the 5 charts are correct, with no error cells.
  - The two xlsx files in `docs/course/` are superseded drafts; do not use them.
- **Open items:**
  - HE is Wed 11/04 and the APK is due Tue 11/03 23:59. In the sheet, move P2 from 11/2 to 11/4 and P15 from 11/4 to 11/3.
  - Freeze the AI evaluation sets and commit thresholds by about 10/30, before running any evaluation.
  - Pick the UAT stories.
  - Decide whether to add a row for the 11/04 TA meeting (there is none).
  - Remove the committed coverage artifacts.
  - Delete the remote `29-test-coverage` branch.
  - The user's local `develop` is behind `origin/develop` (`git pull --ff-only`).
  - Confirm the participants of the 10/21 Meeting Log entry.
  - Condense the Iteration 2 AI report to one page (after all members' parts are in).
  - The stray wiki page `AI-Collaboration-Report-–` looks like a copy of the Iteration 1 report.

## 9. Environment notes (the user's Windows PC)

| Item | Detail |
|---|---|
| Repo path | `C:\Users\dongk\Desktop\소개원실 프로젝트`. The path is Korean, so Gradle unit tests fail with `ClassNotFoundException`. Fix: `subst S: "<repo>\frontend"`, run Gradle from `S:\`, or work in an ASCII-path worktree. |
| JDK | `JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"` (JBR 21; no java on PATH). |
| Android SDK | `C:\Users\dongk\AppData\Local\Android\Sdk`. `local.properties` needs `sdk.dir` with forward slashes. |
| Emulator | AVD `Medium_Phone` (API 36). Headless: `-no-window -gpu swiftshader_indirect`. In Git Bash set `MSYS_NO_PATHCONV=1` for adb. The user's phone is a Galaxy S22. |
| Backend venv | `backend\.venv` (Python 3.11.9). Set `PYTHONIOENCODING=utf-8` (cp949 console). No local MySQL: the APIs return 503; tests use SQLite settings. |
| Windows limits | Python fails on paths over 260 characters. `scripts/recalc.py`-style tools that need Unix sockets do not work. LibreOffice is not installed. |
| Schedule xlsx | Has 5 charts on the Metrics sheet. **openpyxl drops charts on save**, so edit the sheet XML directly. In the Schedule sheet, IDs restart at P1 every iteration; columns N–Q are 김기환, 문동건, 정현우, 최주현; U–X hold formulas that feed Metrics. |
| Tools | `gh` CLI signed in as `moondongkun`. Headless Chrome at `C:\Program Files\Google\Chrome\Application\chrome.exe` was used to render diagrams and screenshots. |

## 10. What this Claude Code session did (09/23 – 10/27, condensed)

### Iteration 1

- Researched and built the body-analysis feature end to end (P9, P10): backend pipeline, synthetic benchmark, learned correction, clothing detector, Android screens.
- Fixed the CI and Docker problems that came up (libEGL, memory).
- Wrote the user's wiki parts, the `iteration-1-demo` README and the Iteration 1 AI report.

### Iteration 2

- **Recommendation engine:**
  - K-Fashion analysis and preprocessing.
  - PMI plus the team's masked transformer.
  - A prototype engine and demo page.
  - Integrated into the app in PR #25: labels, outfit APIs, home and Codibook, front photo.
- **P21:** ran the retrain experiment and rejected it.
- **Real-phone test:** set up the phone run for the demo video.
- **Men's-data feasibility:** a plan and scripts kept outside git.
- **Documents:**
  - Course-guideline digests (`docs/course/`).
  - The user's sections of the Iteration 2 AI report and Prompt Log (R01–R63).
  - Requirements and Design 0.5–0.7.

### End of Iteration 2 (10/20 – 10/22)

- Aligned 현우's AI report layout with the user's, at the user's request.
- Deleted merged branches (teammates' only with their OK) and created `iteration-2-demo`.
- Posted English code reviews on PR #2, #18, #20, #26, #27 and #28; the drafts came from the KakaoTalk discussions.
- Removed member names from the wiki headings.
- Diagrams:
  - Redrew diagrams for light mode.
  - **Restored 현우's seven diagrams after learning they were his.**
  - Redrew the user's five diagrams as hand-placed SVG/PNG with right-angle connectors (wiki `b4fc1c4`).
- Added coverage tooling (PR #30) and filled the Testing Documentation:
  - targets per layer,
  - results, including emulator device tests,
  - screenshots (the first versions were kept at the user's request).
- Found two problems in teammates' tests and reported them rather than fixing them: an OnboardingTest label mismatch, and a flaky import test caused by Windows clock resolution.
- **Mistake made by the AI:** the layer script excluded every class whose name starts with "R". 기환 caught it in review.
- Merged PR #30 into `develop` (base changed from `main`; merge commit) and closed #29.
- Wrote the 10/21 Meeting Log entry from the TA feedback.
- Added the end-of-iteration rows to the user's AI report section and Prompt Log (R49–R63).

### Iteration 3 start (10/27)

- Turned the midterm Q&A into a plan and wrote 33 Iteration 3 tasks into the schedule xlsx by editing its XML, which keeps the charts.
- Fixed formula errors already in the sheet:
  - U28 pointed at the wrong row and U29 was `#REF!`.
  - Row 27 had no U–X formulas, so Metrics counted 9 completed Iteration 2 tasks instead of 10.
- Checked the course calendar, which then said HE on Mon 11/02 with the APK due Sun 11/01. On 10/28 this moved to HE on Wed 11/04 with the APK due Tue 11/03.
- Wrote the Iteration 3 brief (section 11).

### Iteration 3 planning (10/28)

- Organised the course archives and the team chat; the existing `docs/course/` notes already covered every lecture and guideline.
- Rebuilt the schedule twice as drafts (44 rows, then 22), and the user simplified it further. The user then finalised the 20-row version in the Google Sheet and assigned the groups.
- Explained the try-on options. GPU models (CatVTON, FASHN, Vertex VTO) need `gpu16` or a hosted API, and the app should call only our backend so keys stay server-side. Alternatives are a Gemini image model or a 2D overlay on the body figure.
- Clarified the programming categories: features = new user-facing work, integration = connecting an existing model or service, other = setup or tooling.
- Checked the final export and its formulas; found and reported an off-by-one bug in column U, which the user fixed.
- The user prefers a simple schedule in the Iteration 2 style: a few broad rows per developer, the PM kept out of development rows, one owner per task, and setup never split from the work that depends on it.

### Working style the user expects

- **Language:**
  - Replies in Korean unless the user writes in English.
  - Wiki and GitHub text in English.
  - Team-chat drafts in Korean: short, no bullets, no links.
- Code reviews sound human, in the past tense when the PR is already merged, and never "you must fix this now".
- State outcomes plainly, including failures. Ask before anything public or irreversible.

## 11. Iteration 3 brief

### Key dates

| Date | Event |
|---|---|
| Tue 11/03 23:59 | HE APK ("testable APK with core features and UI flows") |
| Wed 11/04 | Heuristic Evaluation |
| Wed 11/04 | TA meeting (midterm feedback) |
| Fri 11/06 23:59 | GitHub (code + wiki) and `team14-iter3.zip` on eTL |
| After | UAT APK 11/13; UAT 11/16 and 11/18; UAT stories frozen after Iteration 3 |

The official Iteration 3 notice was not in the team folder when this was written. Confirm file names when it is posted.

**HE notice (posted 10/29):** HE runs in class on Wed 11/04 with 4–5 evaluators, plus the TA and the professor.
- Submit the APK as a ZIP on eTL by Tue 11/03 23:59.
- Install it on the team's distributed device and check that it runs.
- Bring 2 laptops.
- Prepare dummy data and test accounts so evaluators see the concept and the main flows.
- Keep the server running during HE and check that the evaluation devices can reach it.
- Bring personal Android devices with the app installed, in case there are more evaluators.

The template (`project/iteration 3/Week 10. HE Template.xlsx` in iCloud) has 8 sheets (R1/R2 × Evaluator 1–4). Each sheet rates Nielsen's 10 heuristics with a 0–4 severity, a reason and a suggestion, plus an Additional Comments row.

**HE date confirmed (10/28):** HE is on **Wed 11/04** and the HE APK is due **Tue 11/03 23:59**. This replaces the Week 2-2 slides (p.8), which said APK by Sun 11/01 and evaluation on Mon 11/02. The table above and anything else that says 11/01–11/02 is out of date.

### Course deliverables

1. **Requirements:** 5+ core UAT user stories (Connextra + Given-When-Then), frozen after this iteration.
2. **Design:** new components and their rationale (try-off, virtual try-on with GPU or hosted inference, product recommendation, "match this item", recommendation reasons); light-mode PNG diagrams.
3. **Testing Documentation:**
   - §2: refreshed results and ViewModel tests (corrective action).
   - **§3 AI Module Testing** for recommendation, body analysis, Gemini garment analysis and chat:
     - a frozen set of 30+ cases committed with its path,
     - how ground truth was obtained (ask the TA if it is unclear),
     - how each case is judged,
     - **thresholds committed before results**,
     - settings and command,
     - results with pass/fail and failure analysis.
   - §4: Acceptance Testing plan.
4. **Meeting Log** (kickoff, 10/26 Q&A, check-ins, 11/04 TA meeting) and the **AI Collaboration Report – Iteration 3** with its Prompt Log.
5. **`iteration-3-demo`** with README and video; **schedule** with actual end dates, hours and commit IDs; **eTL ZIP**.

### Product work (groups decided at the 10/28 meeting; see the wiki Meeting Log)

**Terms used by the team:**
- **Try-off:** register clothes from a photo of the user wearing them (faster onboarding).
- **Try-on:** show wardrobe garments on a model with the user's proportions, ideally a 3D mannequin that can be rotated to see the side and back (the final outfit view).

| Group | Owner | Scope |
|---|---|---|
| 1. Virtual fitting (P4–P6) | 정현우 (문동건 helps and tests) | See the list below this table |
| 2. Quick garment registration (P7–P10) | 최주현 | See the list below this table |
| 3. Reasons, satisfaction, products (P11–P15) | 김기환 | See the list below this table |
| PM | 문동건 | Coordination, help for Group 1, wiki updates after HE |

**Group 1: virtual fitting**
- A 3D mannequin with the user's proportions, dressed in the 2D garments and rotatable. If 3D is not ready, it moves to Iteration 4; the 2D view exists already.
- Try-on model: CatVTON, FASHN VTON 1.5 or Google Vertex AI Virtual Try-On, run on `gpu16` or a hosted API.
- A backend API that takes the outfit and the user's full-body photo and returns the fitted image.
- A button on today's outfit and in the Codibook. The photo is used only with consent and deleted after processing.
- Recommendation model evaluation: frozen K-Fashion fill-in-the-blank set with baselines (untrained model, PMI only, LLM).
- API latency measurement.
- Auth and GuestImport ViewModel tests.

**Group 2: quick garment registration**
- Use photos already in the gallery: a try-off model (TEMU-VTOFF) produces separate top, bottom and outerwear images, and Gemini analyses each one.
- Edit and save several garments at once on a confirmation screen.
- Reject unusable photos with a reason (too wrinkled, low confidence, too much hidden).
- The existing AR registration stays.
- Measurements are estimated from the body profile plus a small margin (about 1 cm).
- Garment analysis evaluation (30+ labelled photos) and body analysis evaluation (cm tolerance).
- Wardrobe and GarmentAnalysis ViewModel tests.

**Group 3: reasons, satisfaction and products**
- A short reason with each recommendation.
- An in-chat satisfaction rating, stored in the DB.
- Outside-wardrobe product recommendation: the existing model predicts the attributes of the missing item.
  - Only data with acceptable terms; no K-Fashion images, no Musinsa crawling.
  - Size suggestions are optional.
- "Match this item".
- Chat evaluation: 30+ cases with a fixed rubric.
- Chat and Home ViewModel tests.
- Building and submitting the HE APK.

### Plan by date (team plan from 10/28)

- **Before any evaluation run:** commit the evaluation set and pass criteria.
- **By Tue 11/03:**
  - Merge the screens shown in HE (onboarding, recommendation reasons, satisfaction rating) into `develop`.
  - Build the HE APK from `develop`, check it on a real phone and submit it (23:59). See the date conflict note above.
- **After HE:**
  - Fix the worst problems first (Nielsen heuristic and 0–4 severity per finding).
  - Run the evaluations and finish the features.
  - Write the wiki pages (PM), AI report, demo branch and video, schedule hours and commit IDs.
  - Merge `develop` → `main`; upload the eTL ZIP by Fri 11/06.
- **Later iterations:**
  - Hold each kickoff on the last day of the previous iteration.
  - Iteration 4 is the last feature iteration and includes a UI redesign; the current orange and ivory theme looks too much like the AI tool's own style.
  - Iteration 5 is user feedback and alpha/beta testing.

### Final schedule (Google Sheet, Schedule rows 28–47, finalised 10/28)

| Pn | Task | Type | Due | Plan (h) | Owner |
|---|---|---|---|---|---|
| P1 | Iteration 3 kickoff meeting | Team meeting - iteration kickoff | 10/23 | 1 | all (done 10/28) |
| P2 | Heuristic Evaluation | Milestone - HE | 11/2 | 1.25 | all |
| P3 | Review midterm feedback and finalise the plan | Team meeting - iteration review | 10/28 | 1 | all (done 10/28) |
| P4 | Implement virtual try-on (CatVTON, FASHN VTON 1.5, Google Vertex AI Virtual Try-On) | Programming - features | 11/3 | 8 | 정현우 |
| P5 | AI module test: recommendation model and API latency | Testing - unit | 11/4 | 2 | 정현우 |
| P6 | ViewModel unit tests (Auth, GuestImport) | Testing - unit | 11/4 | 1 | 정현우 |
| P7 | Multi-garment registration from a worn-outfit photo (try-off, e.g. TEMU-VTOFF) | Programming - features | 11/3 | 6 | 최주현 |
| P8 | Photo registration as an option in the onboarding wardrobe step | Programming - features | 11/3 | 3 | 최주현 |
| P9 | AI module test: garment analysis and body analysis | Testing - unit | 11/4 | 2 | 최주현 |
| P10 | ViewModel unit tests (Wardrobe, GarmentAnalysis) | Testing - unit | 11/4 | 1 | 최주현 |
| P11 | Recommendation reasons and in-chat satisfaction rating | Programming - features | 11/3 | 2 | 김기환 |
| P12 | Outside-wardrobe product recommendation and "match this item" | Programming - features | 11/3 | 2 | 김기환 |
| P13 | AI module test: chat | Testing - unit | 11/4 | 2 | 김기환 |
| P14 | ViewModel unit tests (Chat, Home) | Testing - unit | 11/4 | 1 | 김기환 |
| P15 | Build the Heuristic Evaluation APK | Milestone - preparation | 11/4 | 1.5 | 김기환 |
| P16 | Mid-iteration check-in | Project Management - update | 11/1 | 0.5 | PM + all |
| P17 | Acceptance test plan; update Requirements, Design and Testing docs | Documentation | 11/5 | 2 | PM + all |
| P18 | Integrate features, fix HE issues, test the integrated flow | Testing - integration | 11/5 | 1 | PM + all |
| P19 | `iteration-3-demo` branch and AI Collaboration Report | Deployment - working demo | 11/5 | 1 | PM + all |
| P20 | Iteration review & retrospective | Team meeting - iteration review | 11/6 | 1 | PM + all |

Notes:
- HE is Wed 11/04: move P2 to 11/4 and P15 to 11/3. P8 and P11 (shown at HE) stay at 11/3.
- P12 (2h) and P4 (8h) will probably overrun. The team keeps the estimates and records the actual hours.
- ViewModel tests are real JVM test code (`kotlinx-coroutines-test`), not only wiki entries.
- Showing products in try-on (P12) waits for P4. Show them in chat first.

## 12. Where things are

| What | Where |
|---|---|
| Course PDFs (syllabus, guidelines, lectures) | `C:\Users\dongk\iCloudDrive\ㄱ학교\2026-2\소프트웨어 개발의 원리와 실습\` (`project\guideline\` holds guidelines 1–5) |
| Distilled course notes | repo `docs/course/` (untracked, on the user's PC) |
| Schedule | Google Sheet (master); latest export `C:\Users\dongk\Downloads\[SWPP-2026] Project Schedule.xlsx` (10/28, checked). The xlsx files in `docs/course/` are superseded drafts. |
| Wiki pages | Home, Requirements-and-Specifications, Design-Documentation, Testing-Documentation, Meeting-Log, AI Collaboration Report – Iteration 1/2, Iteration 1/2 – Prompt Log, Directory-Structure, Issue-&-PR-Format |
| Feature docs | repo `docs/body-analysis/`, `docs/recommendation/`, `docs/wardrobe/`, `docs/login/`, `docs/deployment/` |
| Men's-data experiment | `kfashion_dataset/mens_test/` (gitignored) and `~/.claude/plans/wobbly-zooming-sutton.md` |
