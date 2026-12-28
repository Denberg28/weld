# Known Issues & Limitations — Weld

## Active Release Blockers for Stable Promotion

1. **Physical Android Device & Stylus Validation Pending (Gate E — BLOCKED)**
   - **Impact**: Real-world touchscreen drag ergonomics, stylus `AXIS_TILT` / `AXIS_ORIENTATION` / `AXIS_PRESSURE` sensitivity across stylus hardware (S Pen, USI, passive capacitive pens), real-time `AudioTrack` output latency, and haptic intensity have not yet been verified on physical Android hardware.
   - **Mitigation**: Release tier is strictly capped at **Test candidate / prerelease (`0.1.0-rc.1`)**. Follow the physical validation procedure in `docs/TESTING.md` before promoting to a stable release.

## Known Non-Blocking MVP Limitations

1. **Screen Size Speed Scaling**: The coupon seam length (`120 mm`) currently maps across 80% of the canvas width (or height in Vertical-Up). Very small phones (<5.5") and large tablets (>10") will require slightly different physical hand drag speeds in mm/s for the same simulated IPM; DPI-normalized physical ruler scaling is planned for a follow-up update after device testing.
2. **Release Signing Key**: `assembleRelease` produces an unsigned APK (`app-release-unsigned.apk`) because no production release keystore is stored in this repository. Use `app-debug.apk` for test-candidate sideloading or sign with a private release keystore before public distribution.
3. **2D Coupon Visualization**: The welding viewport and macro-etch cross-section cutter render in crisp 2D/macro-etch rather than rotatable 3D OpenGL meshes, prioritizing low memory/CPU overhead and universal Android compatibility.
4. **Simplified Metallurgy Model**: Undercut, overlap, porosity, penetration, and heat input are real-time educational estimates derived from standard GMAW relationships and are not finite-element metallurgy simulations or AWS/ISO code certifications.
