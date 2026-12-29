# Testing & QA Gates — Weld

This document defines the required QA gates, automated verification commands, recorded evidence, and the executable physical Android device / stylus validation procedure (Gate E) per `AGENTS.md`.

## 1. Automated Verification Commands

```bash
# Verify offline-first manifest invariant (must return exit code 1 / no matches)
! grep -q "android.permission.INTERNET" app/src/main/AndroidManifest.xml

# Run all JVM unit & integration tests (Gates B, C, D)
./gradlew testDebugUnitTest

# Run Android Lint static analysis (Gate A)
./gradlew lintDebug

# Build installable Debug APK & unsigned Release APK (Gates A, F)
./gradlew assembleDebug assembleRelease

# Compute SHA-256 checksum of packaged APK
sha256sum app/build/outputs/apk/debug/app-debug.apk
```

## 2. QA Gate Summary (v0.1.0-rc.5)

Executed on `2026-12-29 UTC` (`Ubuntu 24.04`, OpenJDK `21.0.13`, Gradle `8.8`, Android SDK `35`, AGP `8.5.2`, Kotlin `2.0.21`):

| Gate | Description | Status | Evidence Type | Observed Result & Notes |
| --- | --- | --- | --- | --- |
| A — Source/build | Gradle compile, Android Lint, offline manifest check, Debug & Release APK build | **PASS** | `build verified` | `./gradlew lintDebug assembleDebug assembleRelease` succeeded (`0` Kotlin warnings, `0` Lint errors / `9` non-blocking advisory warnings, no `INTERNET` permission, `NO_GAS_CHECK=PASS`). |
| B — Behavior | SMAW & MIG physics, 120 Hz touch dwell regression, defect detection, cross-section math, Door Chart, corrupt-file recovery | **PASS** | `simulator tested` | `18/18` unit tests in `DoorChartTest` (3), `WeldPhysicsEngineTest` (7), `WeldInspectorTest` (5), `LocalProfileStoreTest` (3) passed (`0` failures, `0` skipped). |
| C — Regression | Career unlock chain, coin/star persistence, 120 Hz sub-mm touch regression | **PASS** | `simulator tested` | Verified via `WeldPhysicsEngineTest`, `LocalProfileStoreTest`, and `ProgressionAndStoreTest`. |
| D — Integration | `WeldAppController` + `WeldPhysicsEngine` + `WeldInspector` + `LocalProfileStore` end-to-end | **PASS** | `simulator tested` | `2/2` integration tests in `ProgressionAndStoreTest` passed (total `20/20` JVM tests passed). |
| E — Device / Stylus Validation | Physical Android smartphone SMAW/MIG controls, 44.1 kHz media-stream weld sound, touch/stylus feel | **PARTIAL / RETEST REQUIRED** | User-run check on `rc.4` -> retest `rc.5` | User confirmed clean White & Dark Blue UI on `v0.1.0-rc.4` and requested SMAW+MIG no-gas controls & weld sound; re-verify audio playback and SMAW/MIG booth on `v0.1.0-rc.5` before Stable promotion. |
| F — Delivery | Versioned APK tied to commit, SHA-256, changelog, install/rollback docs | **PASS (Test Candidate)** | `build verified` | Eligible for **Test candidate / prerelease** until Gate E passes on `v0.1.0-rc.5`. |

### Verified Local Candidate Artifacts (v0.1.0-rc.5)

- `app/build/outputs/apk/debug/app-debug.apk` (17 MB) — SHA-256: `7fda7b4c06d5c25b8f161f0df769a50661685f06324d5362a771615321e717c6`
- `app/build/outputs/apk/release/app-release-unsigned.apk` (11 MB) — SHA-256: `9a23738640324faba57f744c09203bb1628406cba90e77ad3671fbc81d35c3ee`

## 3. Physical Android Device & Stylus Validation Procedure (Gate E)

Execute this procedure on at least one physical Android smartphone (Android 8.0+ / API 26+) and, when available, one stylus-capable Android device (e.g., Samsung S Pen or USI stylus) before promoting beyond Test Candidate:

1. **Install & Offline Check**:
   - Enable Airplane Mode (Wi-Fi and cellular OFF).
   - Install APK: `adb install -r app-debug.apk`.
   - Launch **Weld** and verify cold startup succeeds with zero network errors and no unexpected permissions requested.
2. **Safety Onboarding**:
   - Tap the **Real-World Shop Safety First** banner, verify all 6 PPE/disclaimer cards render cleanly without clipped text, tap **I Understand Shop Safety Rules**, and verify the banner clears and persists across app restart.
3. **Finger Welding Flow (Level 1)**:
   - Open **Career Drills → Level 01 (First Arc)** → tap **DROP HOOD & WELD**.
   - Drag a finger steadily left-to-right from the green start tack to the orange finish tack; pause ~0.3s at the finish.
   - Verify: live arc glow, auto-darkening shade tint, smooth ~60 fps spark animation, crisp "frying bacon" MIG audio (zero audio stutter), gentle strike haptic, and speed gauge responsiveness.
   - Background the app mid-arc (press Home) and verify arc audio stops immediately and does not resume stuck when returning.
4. **Stylus / Pen Input Verification** *(stylus device)*:
   - Touch the welding canvas with an active stylus/pen.
   - Verify the top-right badge switches from `TOUCH` to `STYLUS`, the manual finger stickout/angle bar hides automatically, tilting the pen updates the live `WORK ∠` readout, and pressing lighter vs firmer modulates `STICKOUT`.
5. **Setup Challenge & Defect Verification (Level 3 & Level 7)**:
   - On Level 7 (*Porosity Patrol*), intentionally strike a short bead with Gas left at 6 CFH — verify harsh sputtering audio, pinhole visuals, and `CRITICAL` Porosity rejection on inspection.
   - Open **Chart**, tap **Apply Ideal**, re-weld, and verify a clean pass + coin/star award.
6. **Cross-Section Cutter & Persistence**:
   - On Inspection, drag the cyan **Cross-Section Cut** slider from start to finish and verify smooth nugget/penetration/defect updates.
   - Buy an item in **Workshop Gear** (e.g., **True-Color Clear Blue** lens), verify the new tint appears in the welding booth, force-close the app, reopen it, and confirm coins, stars, equipped gear, and **Coupon Rack** history remain intact.
7. **Record Observations**:
   - Log device model, Android version, stylus model (if tested), commit SHA, pass/fail per step, and any speed-calibration feedback in this file before tagging a stable release.
