# Body Analysis — Checking on Real People (issue #129)

Every number so far comes from synthetic 3D bodies or from BodyM silhouettes. Nobody has checked the deployed model on real phone photos against a tape measure. `backend/scripts/eval_real_photos.py` does that, and on the same people it compares the variants we have:
- **deployed:** what the server runs;
- **+ silhouette 50 %:** the real-people silhouette model blended half into fitted-clothing circumferences;
- **silhouette only:** that model alone for those circumferences;
- **geometry only:** the photo geometry without any learned step;
- **height/weight only:** the size estimate alone.

The results decide how much each model should count (`08-size-estimate.md` §5).

## 1. What each person gives

| | How |
|---|---|
| Front and side photo | Taken like in the app: full body, A-pose, phone at waist height about 2–3 m away, plain background. Wear fitted clothes (leggings, a fitted T-shirt). Optionally add a second pair in your usual, looser clothes. |
| Height, weight, gender | Height without shoes; weight on the same day if possible. |
| Tape measurements | Below, in cm, one decimal. Measure over thin clothing or skin, with the tape level and snug but not tight. |

| Column | Where to measure |
|---|---|
| `chest` | Just below the armpits, around the fullest part of the chest, level with the floor |
| `waist` | The narrowest point above the navel, breathing out normally |
| `hip` | The fullest part of the buttocks, level with the floor |
| `thigh` | Right below the crotch, around the thickest part of one thigh |
| `calf` | The thickest part of one calf |
| `bicep` | Middle of the upper arm, arm relaxed |
| `wrist` | Just above the wrist bone |
| `neck` | Base of the neck, just above the collarbones |
| `shoulder_width` | Across the back, from one shoulder tip to the other |
| `sleeve_length` | Shoulder tip to wrist, arm straight |
| `inseam` | Crotch to floor, standing, without shoes |

Leave a cell empty when it was not measured. The most important are chest, waist and hip.

## 2. Files (kept out of git)

```text
backend/private/real_eval/
  people.csv                 copy of backend/eval/body/people_template.csv, one row per photo pair
  photos/p01_front.jpg
  photos/p01_side.jpg
```

- `id` is a code (`p01`, `p02` …), never a name.
- `clothing` is `fitted` or `loose`, matching what was worn in those photos. A second pair in other clothes gets a new id (`p01b`) with the same measurements.

## 3. Run

```bash
cd backend
python scripts/eval_real_photos.py          # writes private/real_eval/report.md
```

The report gives, for fitted and loose clothing separately and for each measurement and variant:
- the mean absolute error;
- the mean signed error (bias);
- the number of people.

Its notes list rejected photos and, for each photo pair, the clothing that was entered next to the clothing the app detected.

## 4. Privacy

- Photos are personal data. They stay on the computer that runs the script, in `backend/private/`, which git ignores. Nothing is uploaded.
- The script reads each photo into memory like the app does and writes only ids and numbers.
- Every participant agrees to it, and their photos are deleted after the evaluation.
