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

## 2. QA Gate Summary (v0.1.0-rc.1)

Executed on `2026-12-28` (`Ubuntu 24.04`, OpenJDK `21.0.13`, Gradle `8.8`, Android SDK `35`, AGP `8.5.2`, Kotlin `2.0.21`):

| Gate | Description | Status | Evidence Type | Observed Result & Notes |
| --- | --- | --- | --- | --- |
| A — Source/build | Gradle compile, Android Lint, offline manifest check, Debug & Release APK build | **PASS** | `build verified` | `./gradlew lintDebug assembleDebug assembleRelease` succeeded (`0` Kotlin warnings, `0` Lint errors / `9` non-blocking advisory warnings, `OFFLINE_MANIFEST_CHECK=PASS`). |
| B — Behavior | Physics engine, defect detection, cross-section math, Door Chart, corrupt-file recovery | **PASS** | `simulator tested` | `15/15` unit tests in `DoorChartTest` (3), `WeldPhysicsEngineTest` (5), `WeldInspectorTest` (4), `LocalProfileStoreTest` (3) passed (`0` failures, `0` skipped). |
| C — Regression | Career unlock chain, coin/star persistence, bounds sanitization | **PASS** | `simulator tested` | Verified via `LocalProfileStoreTest` and `ProgressionAndStoreTest`. |
| D — Integration | `WeldAppController` + `WeldPhysicsEngine` + `WeldInspector` + `LocalProfileStore` end-to-end | **PASS** | `simulator tested` | `2/2` integration tests in `ProgressionAndStoreTest` passed (total `17/17` JVM tests passed). |
| E — Device / Stylus Validation | Physical Android smartphone touch/stylus feel, audio latency, haptics, DPI speed feel | **BLOCKED** | Not hardware tested | No physical Android device attached in remote VM; execute Section 3 checklist before Stable promotion. |
| F — Delivery | Versioned APK tied to commit, SHA-256, changelog, install/rollback docs | **PASS (Test Candidate)** | `build verified` | Eligible for **Test candidate / prerelease** only until Gate E passes. |

### Verified Local Candidate Artifacts (v0.1.0-rc.1)

- `app/build/outputs/apk/debug/app-debug.apk` (17 MB) — SHA-256: `aa878141c8284f2fdc26e9b3ade8696d4ab018f346bb4c68763b09ed07fafd76`
- `app/build/outputs/apk/release/app-release-unsigned.apk` (11 MB) — SHA-256: `73f7f68a9a1a2f829bc550b7d5c46af0c269a4b0ce822a1a748516ba3c7e2aac`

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
