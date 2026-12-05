# Testing report

## What has been verified
**Recommendation engine (pure Kotlin):** compiled with Kotlin 2.0.21 and run on the JVM. All checks pass:

| Check | Result |
|---|---|
| 3 GB / Mali-G52 / 60 Hz phone classified Low-End | ✅ (score 17) |
| 12 GB / Adreno 750 / 120 Hz phone classified Gaming/High | ✅ (score 93, Gaming) |
| Every sensitivity in 0–200 and ordered General ≥ 2X ≥ 4X ≥ Sniper, for all layouts | ✅ |
| Calibration halves step after above/below oscillation | ✅ |
| Calibration changes only the reported sight's value; ±40 cap enforced | ✅ |
| All 8 required HUD buttons present and on-screen for 2/3/4-finger, small and large phones | ✅ |
| DPI recommendation stays within −15%/+5% of stock | ✅ |
| Benchmark runs and returns a score | ✅ |

Sample output: low-end phone → General 106 / Red Dot 96 / 2X 89 / 4X 82 / Sniper 54 / Free Look 66, DPI 320→290. Flagship → General 136 / Red Dot 126 / 2X 113 / 4X 100 / Sniper 66, DPI kept at stock 560.

Run them yourself: `./gradlew test` (see `app/src/test`).

## Not yet verified (no Android SDK or devices were available where this was written)
The Android and Compose layer was written against the documented APIs for compileSdk 35 / minSdk 24 and reviewed by hand, but **it has not been compiled or run on a device yet.** The first Android Studio build may report small compile issues. Fix them as they appear; they will be in UI or Android glue code, not in the engine.

## Device test plan (fill in when tested)
| Area | Steps | Pass criteria |
|---|---|---|
| Scan accuracy | Compare scan with Settings → About phone and a hardware-info app | Model, Android, resolution, RAM, storage match; inaccessible values say Not Available |
| Benchmark tiers | Scan one low, one mid, one flagship phone (cool, unplugged) | Tiers look right; adjust thresholds in `PerformanceAnalyzer` if not |
| DPI | Apply recommended DPI via ADB, reopen Smart DPI | Shows "Changed — confirmed by Android"; reset restores |
| HUD | Drag/resize buttons, save layout, compare, reset to AI | Positions persist after app restart |
| Calibration | Report Above ×1, Below ×1, Above ×1 | Steps 6, 3, 2; restore snapshot works |
| Profiles | Save, rename, compare, restore, delete | All persist across restarts |
| Settings manager | Apply then Restore each item with permission granted and denied | SUCCESS / PERMISSION REQUIRED shown correctly; values restored |
| Gaming mode | Enable → launch FF → close FF → wait 60 s | Notification shows temp/RAM; settings restored automatically |
| Permissions | Deny each permission | Feature degrades with clear status, no crash |
| Battery | 30 min with Live screen open | Negligible drain (1 s polling only while screen is visible) |
| Brands | Samsung, Xiaomi/Redmi, Realme/OPPO, Vivo, Infinix/Tecno, Motorola, OnePlus | No crashes; record which items show Not Available |
| Android versions | 7, 10, 12, 14, 15 | Version-gated features behave per COMPATIBILITY.md |
