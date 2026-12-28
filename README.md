# Weld — Android MIG Welding Simulator

**Weld** is a 100% offline-first Android MIG (GMAW) welding practice simulator designed to make building real-world welding muscle memory, machine setup judgment, and visual weld inspection skills engaging and repeatable on any Android smartphone using your **finger** or a **stylus/pen**.

> **Safety & Training Notice**: Weld is an educational practice simulator using a simplified physics model. It is **not** affiliated with AWS or ISO, does **not** certify welders, and never replaces qualified instruction, your Welding Procedure Specification (WPS), or real-world PPE (ANSI Z87.1 helmet, dry leather gloves, FR clothing, ventilation, fire watch).

## Key Features

- **Finger & Stylus/Pen Support**: Drag along the joint seam — your physical drag speed drives real travel speed (IPM or mm/s). Stylus/pen input (`TOOL_TYPE_STYLUS`) automatically reads pen tilt (`AXIS_TILT`), azimuth (`AXIS_ORIENTATION`), and pressure (`AXIS_PRESSURE`) to drive travel angle, work angle, and simulated stickout (CTWD), with clean finger-mode controls as fallback.
- **Authentic MIG Machine Setup & Shop Door Chart**: Dial in Voltage, Wire Feed Speed (IPM / m/min), Shielding Gas Flow (CFH / L/min), and Auto-Darkening Lens Shade (9–13) across 18 ga, 1/8", and 1/4" mild steel. Includes a built-in Door Chart reference and Setup Challenge levels where you diagnose misconfigured machines.
- **Reactive Puddle & Procedural MIG Audio**: Real-time puddle swelling/thinning, cooling incandescent trail, stacked-dime ripples, sparks, burn-through on thin sheet, gravity sag on Vertical-Up (3F/3G), and real-time synthesized `AudioTrack` short-circuit MIG sound (crisp "frying bacon" crackle vs cold stubbing vs low-gas sputtering).
- **Post-Weld Visual Inspection & Macro-Etch Cross-Section Cutter**: Detects Undercut, Overlap/Cold Lap, Porosity, Burn-Through, Incomplete Fusion, Excessive Spatter, Uneven Speed, and Crater Defects under selectable **Shop Rules**, **ISO 5817-C Style**, or **AWS D1.1 Style** limits. Slide the interactive cut-line anywhere along the bead to inspect penetration, leg lengths, throat, and internal porosity voids.
- **Offline Game Progression**: 12 Career Drills across 4 tiers, rotating offline Daily Drill with streak bonuses, Free Practice sandbox, Weld Coins, 1–3★ ratings, XP/Ranks, unlockable Workshop Gear (Welding Hoods, Auto-Darkening Lenses, Shop Tools), and a local Saved Coupon Rack.
- **100% Local & Offline**: Zero `INTERNET` permission, zero accounts, zero ads, zero subscriptions.

## Toolchain & Build Requirements

- **Target OS**: Android 8.0+ (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Application ID**: `com.denberg28.weld`
- **Build Toolchain**: JDK 17+ (tested on OpenJDK 21 with Java 17 bytecode target), Gradle 8.8 wrapper, Android SDK 35

### Setup, Build & Test Commands

```bash
# Run deterministic JVM unit & integration tests (physics, inspector, storage, progression)
./gradlew testDebugUnitTest

# Run Android Lint static checks
./gradlew lintDebug

# Build installable Debug APK
./gradlew assembleDebug

# Build unsigned Release APK
./gradlew assembleRelease
```

Artifacts are produced under:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK (unsigned): `app/build/outputs/apk/release/app-release-unsigned.apk`

## Installation, Upgrade & Rollback

- **Install Test Candidate (Android device via ADB)**:
  ```bash
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  ```
- **Upgrade**: Install a newer build with the same `applicationId` (`com.denberg28.weld`) and signing key; offline save data at `filesDir/weld_profile.json` is preserved automatically.
- **Rollback**: Reinstall the previously verified APK version (if `versionCode` is lower, uninstall first or use `adb install -r -d`; back up `weld_profile.json` via `adb backup` or export if needed).

## Quick Manual-Edit Guide

For the full tuning reference, see [docs/CODE_EDIT_GUIDE.md](docs/CODE_EDIT_GUIDE.md).

| Desired result | File | Stable section / symbol | Edit, units & scope | Check |
| --- | --- | --- | --- | --- |
| Restyle colors / spacing | `app/src/main/java/com/denberg28/weld/ui/theme/WeldTheme.kt` | `UI — Theme colors`, `WeldSpacing` | Hex colors & `dp` tokens; global Compose UI | `./gradlew assembleDebug` + visual check |
| Tune MIG Door Chart ranges | `app/src/main/java/com/denberg28/weld/sim/DoorChart.kt` | `DoorChart.recommend` | Volts, IPM, CFH, mm per plate/position | `./gradlew testDebugUnitTest` |
| Adjust inspection grading | `app/src/main/java/com/denberg28/weld/model/WeldingModels.kt` | `InspectionStandard` | Tolerance scales, mm limits, `minPassScore` | `./gradlew testDebugUnitTest` |
| Add/rebalance career levels | `app/src/main/java/com/denberg28/weld/model/LevelCatalog.kt` | `LevelCatalog.levels` | Settings, coins, `isSetupChallenge`, `showLiveCoaching` | `./gradlew testDebugUnitTest` |
| Edit Workshop Store gear | `app/src/main/java/com/denberg28/weld/model/WorkshopCatalog.kt` | `WorkshopCatalog.items` | Coin prices, hex preview/lens tint colors | `./gradlew testDebugUnitTest` |

## Documentation Map

- [AGENTS.md](AGENTS.md) — Engineering, safety, and QA workflow rules
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — Specification, user flows, state ownership, and physics model
- [docs/CODE_EDIT_GUIDE.md](docs/CODE_EDIT_GUIDE.md) — Authoritative manual-edit & audit table
- [docs/TESTING.md](docs/TESTING.md) — QA gates A–F, test evidence, and physical Android/stylus validation procedure
- [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md) — Known limitations and device validation blockers
- [CHANGELOG.md](CHANGELOG.md) — Release history
