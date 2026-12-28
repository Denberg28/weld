# Architecture & Specification — Weld

## 1. Product Specification & Scope

**Goal**: Provide a fun, accurate, 100% offline Android MIG (GMAW) welding simulator inspired by MIGit that transfers real-world machine setup, hand speed, seam tracking, arc-sound listening, and visual weld inspection skills from a smartphone screen (finger or stylus/pen) to shop practice.

### MVP Scope
- Finger and Android stylus/pen welding input with automatic stylus tilt/orientation/pressure mapping.
- Authentic MIG machine controls (Voltage, Wire Feed Speed, Shielding Gas, Lens Shade) + built-in Shop Door Chart.
- 4 joint types, 3 plate thicknesses, 3 positions (including Vertical-Up bottom-to-top drag), 3 weave techniques.
- Real-time puddle/bead physics, procedural `AudioTrack` short-circuit MIG sound, and optional haptics.
- Post-weld visual inspection under 3 standards, interactive Macro-Etch Cross-Section Cutter, run telemetry chart, and single-focus coaching feedback.
- 12-level career progression, offline Daily Drill + streak, Free Practice, Weld Coins/Stars/XP, Workshop Gear Store, Saved Coupon Rack, and Real-World Safety Guide.

### Explicit Non-Goals (MVP)
- Cloud accounts, online leaderboards, ads, or in-app purchases (strictly offline-first).
- Camera AR/optical tracking or real-time 3D OpenGL mesh sculpting (kept lightweight 2D/macro-etch for universal smartphone reliability and fast iteration).
- Official AWS/ISO welder qualification or certification.

## 2. Primary User Flow

```
Home Dashboard
 ├── Real-World Safety & PPE Guide (first-run banner + always accessible)
 ├── Daily Weld Drill ──► Setup Screen (Door Chart + Dials) ──► Live Welding Booth ──► Inspection & Cross-Section Cutter
 ├── Career Drills (12) ─┘                                          ▲        │
 ├── Free Practice ──────┘                                          └─Retry──┘
 ├── Workshop Gear Store (spend offline Weld Coins on Hoods, Lenses, Tools)
 └── Saved Coupon Rack (re-open & slice past welds offline)
```

## 3. Module Boundaries & State Ownership

| Module | Path | Responsibility | Android SDK Dependency |
| --- | --- | --- | --- |
| Domain Models & Catalogs | `model/WeldingModels.kt`, `LevelCatalog.kt`, `WorkshopCatalog.kt` | Authoritative enums, thresholds, 12 levels, 9 shop items, serializable profile/coupon schemas | None (Pure Kotlin) |
| Simulation & Inspection | `sim/DoorChart.kt`, `WeldPhysicsEngine.kt`, `WeldInspector.kt` | Deterministic MIG heat input, deposition geometry, defect physics, grading, cross-section slicing | None (Pure Kotlin) |
| Local Offline Persistence | `data/LocalProfileStore.kt` | Atomic write (`*.tmp` rename) to `weld_profile.json`, schema sanitization, `.corrupt` backup & recovery | None (`java.io.File` + Kotlinx Serialization) |
| App State Controller | `ui/state/WeldAppViewModel.kt` | Single owner of `WeldUiState` (`StateFlow`), navigation, active `WeldPhysicsEngine`, rewards & store transactions | None (Pure Kotlin + Coroutines) |
| Procedural Audio & Haptics | `audio/ArcSoundEngine.kt` | Daemon `AudioTrack` PCM16 MIG short-circuit sound synth & guarded `VibrationEffect` cues | Android Audio / Vibrator |
| Presentation & Canvas | `ui/theme/`, `ui/components/`, `ui/screens/`, `MainActivity.kt` | Jetpack Compose UI, raw `MotionEvent` stylus/finger interop, 60fps canvas & cross-section rendering | Android / Compose |

## 4. Physics & Transferable Skill Model

1. **Travel Speed Calibration**: Physical drag distance mapped to coupon seam millimeters (`120 mm` default coupon) converted via `1 mm/s = 2.3622 IPM`, smoothed with an exponential moving average (`0.65 / 0.35`) to filter touch jitter while reacting promptly to speed mistakes.
2. **Estimated Current & Heat Input**:
   - Current scales with Wire Feed Speed and inversely with CTWD stickout: `I ≈ WFS_IPM * 0.50 * (1 - 0.018 * (stickoutMm - 11))`.
   - Standard heat input formula: `HI (kJ/in) = (V * I * 60) / (1000 * travelSpeedIPM)`.
3. **Synergetic Voltage Balance**: Compares set Voltage against `DoorChart.synergeticVoltageForWfs(wfs)` to reproduce cold stubbing/overlap when low and hot undercut/spatter when high.
4. **Defects & Cross-Section**: Undercut, overlap/cold lap, porosity (gas `<15 CFH`, turbulent `>38 CFH`, or stickout `>16.5 mm`), thin-sheet burn-through, vertical-up gravity sag, off-seam incomplete fusion, and abrupt end-crater detection feed directly into both the `WeldInspectionReport` and `CrossSectionSlice`.

## 5. Failure & Recovery Behavior

- **Backgrounding / Lifecycle Pause (`MainActivity.onPause`)**: Immediately stops the active arc (`controller.onArcStop()`) and terminates `AudioTrack` playback so no stuck arc sound plays in the background.
- **Audio / Vibrator Unavailability**: Caught and degraded gracefully without crashing; visual simulation continues uninterrupted.
- **Corrupt / Truncated Save File**: `LocalProfileStore.load()` copies the damaged file to `weld_profile.json.corrupt`, restores a sanitized default `PlayerProfile`, and surfaces a clear status banner on `HomeScreen`.
- **Short / Accidental Tap**: Welds with fewer than 4 deposited nodes cannot produce false passes (`score = 0`, `passed = false`, clear coaching prompt).
