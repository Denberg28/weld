# AGENTS.md — Weld (Android MIG Welding Simulator)

This file combines the shared repository workflow rules from `Denberg28/Agents_md` with project-specific engineering and safety constraints for **Weld** (`Denberg28/weld`).

Prioritize safety, correctness, reliability, recoverability, security, compatibility, and maintainability. Prefer free-first, lightweight solutions and existing hardware. Justify new dependencies/services by benefit, total cost, and a cheaper viable alternative.

Repository state and observed behavior are the source of truth. Never invent measurements, compatibility, test results, or completion. A build, heartbeat, or UI indicator alone does not prove operational readiness.

## 1. Project Identity & Invariants

- **Repository**: `Denberg28/weld` (Android, Kotlin + Jetpack Compose).
- **Package / Application ID**: `com.denberg28.weld` (never change after initial release; preserve signing continuity).
- **Offline-first invariant**: The app must remain 100% local and offline. Do not add `android.permission.INTERNET`, cloud accounts, telemetry, or ad SDKs without explicit authorization.
- **Safety & training honesty invariant**: Weld is a skill-building practice simulator, not an AWS/ISO certification tool and not a replacement for qualified instruction or PPE. Never remove or hide the real-world welding safety guide and non-certification disclaimer.
- **Input parity invariant**: Every welding drill must be playable with a finger on any Android smartphone AND automatically leverage Android stylus metadata (`TOOL_TYPE_STYLUS`, `AXIS_TILT`, `AXIS_ORIENTATION`, `AXIS_PRESSURE`) when a pen/stylus is used.
- **Simulation purity invariant**: Keep welding physics (`sim/WeldPhysicsEngine.kt`), door chart (`sim/DoorChart.kt`), and inspection/cross-section grading (`sim/WeldInspector.kt`) pure Kotlin with zero Android framework imports so they stay deterministic and fast to unit-test on JVM.

## 2. Workflow & Minimal Structure

Use **Define → Baseline → Design → Implement → Review → Verify → Package → Deliver**.

- Keep changes focused and reviewable on a development branch; never push directly to `main` unless explicitly authorized.
- Organize authored code into coherent sections separated by blank lines with searchable headings and concise plain-language comments (e.g., `UI — Theme colors`, `Simulation — Puddle physics`, `Inspection — Defect thresholds`, `Progression — Coin and star rewards`).
- Keep one authoritative definition for each setting, threshold, level, and shop item. Update `docs/CODE_EDIT_GUIDE.md` whenever tuning points change.
- Separate pure calculation/validation (`sim/`, `model/`) from side effects (`audio/`, `data/`, `ui/`).
- Validate persisted JSON on load and recover gracefully from corrupt or partial files without losing app startup.

## 3. Reproducible Build & Verification Commands

- Unit tests: `./gradlew testDebugUnitTest`
- Static analysis / Android Lint: `./gradlew lintDebug`
- Debug APK build: `./gradlew assembleDebug`
- Release APK build (unsigned test candidate): `./gradlew assembleRelease`

All required checks block promotion. Never weaken tests or disable lint checks merely to turn CI green.

## 4. QA Gates & Evidence

Declare applicable gates in `docs/TESTING.md`:

- **Gate A — Source/build**: Gradle compile, Android Lint, secret/permission hygiene, and APK packaging pass.
- **Gate B — Behavior**: Physics, defect detection, cross-section math, setup challenges, coin/star rewards, and corrupt-storage recovery pass unit tests.
- **Gate C — Regression**: Core startup, level unlock chain, coupon save/reload, and input bounds remain compatible.
- **Gate D — Integration**: ViewModel + LocalProfileStore + WeldPhysicsEngine + WeldInspector end-to-end flow passes.
- **Gate E — Device / Hardware Validation**: Real Android smartphone finger + stylus drag feel, audio latency, haptics, and screen-DPI speed calibration pass on physical hardware. Required before **Stable release**; when unavailable, mark `BLOCKED` and ship only as **Test candidate / prerelease** with an executable device checklist.
- **Gate F — Delivery**: Versioned APK tied to commit, SHA-256 checksum, changelog, install/upgrade/rollback steps.

Label evidence honestly (`reviewed`, `build verified`, `simulator tested`, `hardware tested`, `field validated`) and never conflate them.
