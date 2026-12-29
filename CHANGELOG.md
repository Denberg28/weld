# Changelog

All notable changes to **Weld** (`com.denberg28.weld`) are documented in this file.

## [0.1.0-rc.5] — 2026-12-29 (Test Candidate / Prerelease)

### Changed
- **SMAW (Stick) & Gasless MIG Machine Controls (No Gas)**: Removed shielding-gas CFH controls everywhere and added a clean **MIG / SMAW** machine switcher (`Volts` + `Wire` for MIG; `Amps` + `Electrode E6011/E6013/E7018` for SMAW; `Shade` for both) across Setup, Door Chart, Physics, Inspection, Safety, and Career Drills.
- **Upgraded Procedural Welding Sound (`ArcSoundEngine`)**: Switched to native `44.1 kHz` `USAGE_MEDIA` (`STREAM_MUSIC`) with self-healing arc-strike restart, distinct MIG "frying bacon" crackle vs. SMAW 60/120 Hz stick-arc sizzle, crisp arc-strike snap, soft-clipped loudness, and a 1-tap audio toggle right in the welding booth header so sound plays clearly even when the phone ringer is in silent/vibrate mode.

## [0.1.0-rc.4] — 2026-12-29 (Test Candidate / Prerelease)

### Added
- **Piano-Tile Rhythm Path & Seconds Indicator**: Added live elapsed vs. target duration timer (`s`), vertical full-height Piano-Tile weld corridor with 2-second rhythm beat bars, exact Stringer/Whip-Pause/C-Weave path line, and a moving target pace tile that tracks required travel speed (`ON PACE`, `TOO FAST`, `TOO SLOW`, `HOLD 0.3s`).
- **Enlarged Weld Path & Finger Sightline Offset**: Doubled visual bead scale in a tall vertical portrait lane and added a `42 dp` upward touch offset (with finger-pad sightline) in Touch mode so your finger never hides the puddle or weld path (Stylus/Pen remains exact `0 dp` offset).

### Changed
- **White & Dark Blue Base Theme**: Switched the entire app to a clean White (`#F5F8FC` / `#FFFFFF`) and Dark Blue (`#0F264C` / `#1D4ED8`) palette with a high-contrast Dark Navy welding plate viewport.
- **Simplified Welding Booth**: Collapsed Stickout/Angle sliders behind a 1-tap `Adjust` button in the top bar so the welding lane fills the screen.

### Fixed
- **120 Hz Touchscreen False Burn-Through Bug**: Fixed sub-millimeter `ACTION_MOVE` dwell accumulation in `WeldPhysicsEngine` that inflated stationary dwell time on real high-refresh Android touchscreens and falsely flagged normal beads as black burn-through. Added 120 Hz regression unit test.
- **Android 15 Edge-to-Edge System Bar Overlap**: Added `Modifier.safeDrawingPadding()` and light status/navigation bar appearance in `MainActivity` so clock/battery icons and bottom navigation buttons no longer overlap app controls.

## [0.1.0-rc.3] — 2026-12-29 (Test Candidate / Prerelease)

### Added
- **Automated Tag Release Workflow (`.github/workflows/release.yml`)**: Pushing a `v*` tag now runs full verification (`testDebugUnitTest`, `lintDebug`, offline manifest check, `assembleDebug`, `assembleRelease`) and automatically publishes a GitHub Prerelease with versioned Debug & unsigned Release APKs plus `SHA256SUMS.txt`.

## [0.1.0-rc.2] — 2026-12-28 (Test Candidate / Prerelease)

### Changed
- **Simplified UI Layouts**: Streamlined Home dashboard, Career level rows, Machine Setup, Welding Booth HUD, Inspection report, Gear Store, Saved Coupons, and Safety screens for cleaner scanning and maximum canvas space.
- **Simplified Copy**: Shortened briefings, coaching hints, defect summaries, and labels across models, catalogs, and screens while preserving all real-world PPE rules and the non-certification disclaimer.
- **Lightweight Canvas Animation**: Replaced the 60 Hz 90-particle allocator loop in `WeldCanvasView` with a zero-allocation 24 Hz deterministic arc glow and minimal spark rays that run only while welding.
- **CI Release Packaging**: Added `assembleRelease` APK build and SHA-256 checksum artifact upload to `.github/workflows/ci.yml`.

## [0.1.0-rc.1] — 2026-12-28 (Test Candidate / Prerelease)

### Added
- **Core MIG Welding Simulator (`WeldPhysicsEngine`, `DoorChart`, `WeldCanvasView`)**:
  - Real-time finger touch and Android stylus/pen input (`TOOL_TYPE_STYLUS` tilt, orientation, pressure, historical sub-frame sampling).
  - Four joint geometries (`Bead on Plate`, `Lap Joint`, `T-Joint Fillet`, `Backed V-Groove`), three steel thicknesses (`18 ga`, `1/8"`, `1/4"`), three positions (`Flat 1F/1G`, `Horizontal 2F`, `Vertical-Up 3F/3G`), and three weave techniques (`Stringer`, `Whip & Pause`, `C-Weave`).
  - Reactive molten puddle, stacked-dime ripples, heat-affected zone, sparks, auto-darkening lens tint (Shade 9–13), and procedural `AudioTrack` short-circuit MIG sound + optional haptic feedback.
- **Visual Inspection & Macro-Etch Cross-Section Cutter (`WeldInspector`, `CrossSectionView`)**:
  - Selectable Shop Rules, ISO 5817-C Style, and AWS D1.1 Style acceptance tolerances.
  - Detects Undercut, Overlap/Cold Lap, Porosity, Burn-Through, Incomplete Fusion, Excessive Spatter, Uneven Speed, and Crater Defects.
  - Interactive cut-line slider rendering etched penetration, legs, throat, crown, and internal porosity voids, plus travel-speed run log chart and actionable coaching tip.
- **Offline Game Progression & Persistence (`LevelCatalog`, `WorkshopCatalog`, `LocalProfileStore`)**:
  - 12 structured Career Drills across 4 tiers (including Setup Challenges and No-HUD qualification drills), rotating offline Daily Drill with streak bonuses, and Free Practice sandbox.
  - Weld Coins, 1–3★ ratings, XP/Rank progression, offline Workshop Gear Store (Hoods, Auto-Darkening Lenses, Shop Tools), and Saved Coupon Rack (up to 30 local coupons).
  - Atomic offline JSON persistence (`weld_profile.json`) with corrupt-file backup and clean recovery; zero `INTERNET` permission.
- **Real-World Shop Safety (`SafetyScreen`)**:
  - Dedicated PPE checklist and explicit non-certification training disclaimer.
- **CI & Documentation**:
  - GitHub Actions Android CI workflow, `AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/CODE_EDIT_GUIDE.md`, `docs/TESTING.md`, and `docs/KNOWN_ISSUES.md`.

### Known Limitations (Test Candidate)
- Physical Android smartphone finger/stylus feel, audio latency, and DPI speed scaling have not yet been hardware-tested (Gate E `BLOCKED`); see `docs/TESTING.md` for the executable device validation procedure.
