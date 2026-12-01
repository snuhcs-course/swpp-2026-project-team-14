# Body Analysis — 골격 타입 from Measurements (issue #131)

## 1. What it shows

After body analysis, the result screen and MY → 내 체형 정보 show the 골격 타입. It is one of 스트레이트 (straight), 웨이브 (wave) or 내추럴 (natural), and the screen shows:
- the type, or two types when they are close ("웨이브 · 스트레이트");
- how the measurements split between the three types;
- three traits that point to the type;
- four styling tips. The last tip is what to avoid.

Every card says it is a tendency from measurements. A stylist judges the frame from bone and flesh texture as well, which photos cannot measure.

## 2. Method (`frontend/.../data/BodyFrame.kt`)

Seven ratios are compared with people of the same gender as z-scores.
- The means come from our synthetic bodies, so they match how the app measures.
- The spread of each ratio is the wider of the synthetic one and BodyM's real people. Real waist-to-hip ratios vary about twice as much as the synthetic ones.

| Ratio | Straight | Wave | Natural |
|---|---|---|---|
| chest / hip (upper vs lower volume) | +1.0 | −1.0 | |
| waist / hip (how defined the waist is) | +0.5 | −0.8 | |
| shoulder width / height (frame) | | −0.5 | +1.0 |
| wrist / height (bone size) | −0.4 | −0.4 | +0.8 |
| wrist / bicep (bone vs flesh) | −0.7 | | +0.7 |
| thigh / hip (lower-body flesh) | | +0.5 | |
| inseam / height (long limbs) | | | +0.3 |

- **Shares:** the weighted scores are divided by 2 and turned into shares with a softmax. On our synthetic bodies the leading type then has a median share of 52 % (90th percentile 76 %). About a third of bodies come out as a mix, so the screen names two types.
- **Required measurements:** chest, waist, hip, shoulder width and wrist. Bicep, thigh and inseam are used when present.
- **Unknown gender:** the z-scores against both genders are averaged.
- **Loose clothing:** as with the other insights, no type is shown when detected loose clothing distorted a needed measurement, unless the user typed that value in.

## 3. Limits

- The weights encode the usual description of each type. They are not fitted to labelled people, because no public dataset labels frame types with measurements.
- The traits and tips are styling guidance, never body judgements: no weight or health wording.
