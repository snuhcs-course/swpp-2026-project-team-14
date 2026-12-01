# Body Analysis — Size Estimate from Height, Weight and Gender (issue #129)

## 1. Problem

On 11/30, during the alpha test, two testers wearing a loose top got impossible circumferences:

| Tester | Input | Saved by the app | What height and weight predict |
|---|---|---|---|
| A | 158 cm, 50 kg, female | chest 106.5, waist 82.5, hip 143.5, thigh 89.5, calf 57.5 | chest ≈ 86, waist ≈ 73, hip ≈ 91 |
| B | 160 cm, 46 kg, female | chest 101, waist 100.5, hip 131 | chest ≈ 82, waist ≈ 69, hip ≈ 88 |

**Why it happened:**
- When the detector flags a loose garment (`06-clothing-detection.md`), the learned correction skips the measurements that garment distorts. Those measurements kept their geometric value, which is the garment's outline.
- A long loose top also inflates the hip, thigh and calf. The detector does not mark those as distorted, because the bottoms were fitted.

On the synthetic benchmark the loose-clothing error was +19 cm (chest) and +25 cm (waist) on average.

## 2. Method

`body_analysis/prior.py` predicts each measurement from height, weight and gender alone, together with the spread of real values around that prediction.

**The model:**
- It is linear in height, BMI, BMI² and gender, with gender interactions.
- With no weight, it uses only height and gender.
- With gender unknown, it averages the female and male predictions and widens the spread.

**Training data:** `scripts/train_body_prior.py` fits it on two sets.
- Torso and limb circumferences (chest, waist, hip, thigh, calf, bicep, wrist) are fitted on **BodyM** (Amazon, CC BY-NC 4.0, https://registry.opendata.aws/bodym/). BodyM has 2,505 real people with height, weight, gender and measurements taken from body scans. The model is fitted on `train` (2,018 people) and tested on `testA` and `testB` (487 other people). Only the coefficients are committed. The tables stay in `backend/private/bodym/`, outside git.
- Lengths and the neck, which BodyM defines differently or does not have, are fitted on our synthetic bodies. Every 5th body is held out, as in `05-learned-correction.md`.

**How the pipeline uses it:** after the learned correction, `pipeline.apply_size_estimate` replaces a photo value with the estimate when one of these holds:
1. Detected loose clothing distorts that measurement (`LOOSE_AFFECTS`).
2. A torso or thigh circumference (chest, waist, hip, thigh) is more than 3 spreads *above* the estimate. The spread counts as at least 6 % of the estimate. The check is one-sided because clothing only ever makes the outline larger.
3. Any other measurement is more than 30 % away from the estimate. This catches absurd values only, because BodyM and our synthetic bodies define the limbs slightly differently.

When the chest is estimated, the underbust and armhole measured on the same garment are scaled from it.

Every estimated value is shown with low confidence, and the result carries the warning `estimated_from_size`. In the app it reads: 「사진으로 재기 어려운 치수는 키·몸무게·성별로 추정했어요.」

**Staying inside the data (fixed after review, version body-prior-1.1).** Version 1.0 extrapolated: the lengths used a BMI² term fitted on BMI 16-30, so a 160 cm / 80 kg woman got a 21 cm torso, and heavier inputs went negative. The absurd-value check then replaced a correct photo torso with that estimate. Now:
- BMI is held inside the 1st-99th percentile of the people each model was fitted on.
- Torso, sleeve, inseam and outseam depend on height and gender only. Shoulder, rise and neck use BMI linearly.
- Every estimate stays within the 0.5-99.5 % range of measurement / height of the training people, widened by 10 %.
- `tests/test_prior.py` checks heights 100-220 cm and weights 30-200 kg.

**Thin bodies and the app's definitions (version body-prior-1.2).**
- BodyM measures some places differently from the app: its waist sits lower, and its thigh and calf higher. Each BodyM estimate is now scaled to the app's definitions by the median ratio of synthetic truth to estimate on the synthetic training bodies:

  | Measurement | Factor | Held-out synthetic MAE |
  |---|---|---|
  | Waist | × 0.93 | 4.0 → 3.0 cm |
  | Hip | × 1.04 | 4.1 → 2.1 cm |
  | Thigh | × 1.09 | 4.9 → 1.2 cm |
  | Calf | × 1.10 | 4.6 → 2.2 cm |

- BMI is held from the 0.25th percentile of BodyM (BMI ~16.6), not the 1st (18.1), so very thin people get their own estimate.
- Under detected loose clothing a circumference takes the smaller of the photo value and the estimate: the garment's outline is an upper bound on the body, so a thin person in a slightly loose top keeps the photo's smaller value.
- Held-out synthetic bodies with BMI < 19 in loose clothing: waist error 6.8 → 2.0 cm, hip 3.6 → 2.6 cm, chest 2.3 → 1.9 cm.

## 3. Results

**The estimate alone, on people it was not fitted on.** Mean absolute error in cm:

| Measurement | Source | With weight | Without weight |
|---|---|---|---|
| Chest | BodyM | 3.08 | 9.07 |
| Waist | BodyM | 3.36 | 10.25 |
| Hip | BodyM | 2.27 | 7.73 |
| Thigh | BodyM | 1.70 | 4.54 |
| Calf | BodyM | 1.47 | 2.55 |
| Bicep | BodyM | 1.18 | 3.14 |
| Wrist | BodyM | 0.58 | 0.92 |
| Shoulder width | synthetic | 1.50 | 1.62 |
| Inseam | synthetic | 0.60 | 0.66 |

Without the weight, circumferences are about three times less accurate. This is why the app now asks for gender, height and weight on the first step, and requires all three (§4).

**End to end on the 8 benchmark bodies** (`07-accuracy-report.md`, rendered photos, with weight):

| Clothing | Before | After |
|---|---|---|
| underwear | 98.7 % (0.54 cm) | 98.7 % (0.54 cm) |
| tight | 98.8 % (0.53 cm) | 98.8 % (0.53 cm) |
| loose | 81.5 % (9.84 cm), lowest 21.2 % | **97.4 % (1.39 cm)**, lowest 87.4 % |

**Held-out synthetic bodies** (`samples.csv`, 39 per condition):
- In loose clothing the chest error drops from 19.5 to 2.9 cm, the waist from 24.8 to 5.4 cm and the inseam from 8.7 to 0.6 cm.
- In fitted clothing the check replaced 1 value in 76 analyses. The only change in the averages is the thigh in tight clothing, from 0.83 to 0.94 cm.

**Real photos** (four AI-generated people in fitted clothes, `he_dummy/body_real`): no value changed.

## 4. App change

Body analysis now starts with **기본 정보**: gender (여성 / 남성), height and weight. It uses the onboarding page style. The photo screen shows them as a summary with a 수정 button.

## 5. Real-people silhouette model (evaluated, not deployed)

`body_analysis/silhouette.py` reads width (front, without the arms) and depth (side) profiles from a body silhouette at 33 heights. The app gets the same silhouette from MediaPipe's mask of the photo.

`scripts/train_silhouette_model.py` fits ridge models on BodyM's real front/side silhouettes plus height, weight and gender. It uses 2,018 people (6,133 photos) and tests on other people: `testA` (lab, 1,684 photos) and `testB` (in the wild, 1,160 photos). Mean error in cm:

| | chest | waist | hip | thigh | calf | bicep | wrist |
|---|---|---|---|---|---|---|---|
| Height/weight/gender only (testA+B) | 3.04 | 3.39 | 2.32 | 1.71 | 1.47 | 1.22 | 0.57 |
| Silhouette + height/weight, testA | **2.16** | **2.27** | **1.36** | **1.47** | **0.80** | 1.18 | 0.51 |
| Silhouette + height/weight, testB | 2.89 | 3.70 | 2.15 | 1.90 | 1.23 | 1.35 | 0.59 |

**On the app's own masks** (the 8 rendered benchmark bodies, through MediaPipe):
- The model is within 2-3 cm, about as on real people.
- The synthetic-trained correction is within 0.6 cm on these synthetic bodies, but it has never been checked on real people.

**Blending** the two 50/50 for circumferences in fitted clothing gives 98.3 % instead of 98.7 % on the synthetic benchmark. The team chose to keep the synthetic model for fitted clothing, so the deployed pipeline does not load this model.

Under loose clothing the height/weight estimate is equal or better (the silhouette also traces the garment). The model stays for evaluation: `accuracy_report.py --silhouette`.

## 6. Further options (not done)

| Option | What it would add | Cost or risk |
|---|---|---|
| Calibrate on Size Korea (8th survey) | Korean proportions; BodyM is mostly US | Raw data access must be requested from KATS |
| Train on BodyM silhouettes (BMnet) | Real front/side masks, some subjects photographed in different clothing | Non-commercial license; a new model in the image |
| SHAPY or HMR 2.0 body fit (SMPL-X) | Full 3D body from one photo | GPU model, research license |
| Ask for a second photo in fitted clothing | Removes the clothing problem at the source | Extra effort for the user |

## Sources

- BodyM dataset: https://registry.opendata.aws/bodym/
- Ruiz et al., *Human Body Measurement Estimation with Adversarial Augmentation*, 3DV 2022: https://arxiv.org/abs/2210.05667
- *Body measurements from height and weight* (linear regression on ANSUR and BODY-fit): https://pmc.ncbi.nlm.nih.gov/articles/PMC8914647
- SHAPY: https://github.com/muelea/shapy
