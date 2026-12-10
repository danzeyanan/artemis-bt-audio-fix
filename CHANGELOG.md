# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-10

### Added
- Initial release of **Artemis BT Audio Fix** Xposed / LSPosed (Vector) module (`minSdk 26`, Xposed API `82+`).
- Hooks `android.media.AudioAttributes$Builder.setUsage(int)` in scoped apps and remaps `USAGE_GAME (14)` to `USAGE_MEDIA (1)`.
- One-time per-process remap confirmation log (`remapped USAGE_GAME (14) -> USAGE_MEDIA (1)`) and defensive exception handling.
- Pre-configured default Xposed scope for `com.limelight.noir` (Artemis) and `com.limelight` (Moonlight).
- Adaptive vector icon and localized module descriptions (English & Simplified Chinese).
- Self-contained `:xposed-stub` compile-only stub and GitHub Actions workflow with automated Release APK + `SHA256SUMS.txt` publishing.
