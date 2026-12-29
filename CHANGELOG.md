# Changelog

All notable changes to **Weld** (`com.denberg28.weld`) are documented in this file.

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
