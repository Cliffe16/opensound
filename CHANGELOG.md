# Changelog

All notable changes to **OpenSound** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

---

## [0.2.1] - 2026-12-18

### Added
- **Dedicated `oraimo SpacePods` (`1059` / `105D`) Profile**: Separated SpacePods from SpaceBuds (`630`) with its own hardware capability profile (ANC + Transparency, Game Mode, Touch Controls, no Dual-Device) and distinct circular disc case artwork.
- **Model-Accurate Hardware Renders (10 Visual Families)**:
  - **OpenSnap N2 (`374`)**: Smoked-translucent rounded-squircle charging case with white dot-matrix `99%` battery display beside accurate pill-bar open-ear hook-cuff earbuds.
  - **SpaceBuds (`630`) / SpacePods (`1059`)**: Circular sculpted disc case with concentric wave grooves beside stemmed earbuds.
  - **SpaceBuds 2 / 2i / Fit (`631` / `620` / `6311`)**: Circular glossy smoked-glass dome disc case beside stemmed ANC earbuds.
  - **SpaceBuds Neo / Neo+ / Air+ (`323` / `3231` / `3233`)**: Compact rounded case with smoked fluted translucent top lid over matte black base.
  - **OpenSnap Air / N3 / 2**: Open-ear C-bridge clip-on render.
- **Form-Factor-Aware Earbud Icons**: Battery pills and Touch Controls now render curved open-ear hook/cuff icons for OpenSnap models instead of generic stemmed earbud silhouettes.

---

## [0.2.0] - 2026-12-18

### Added
- **Bespoke Adaptive App Icon & Dark Splash Screen**: Added custom obsidian-and-lime vector adaptive launcher icon (`ic_launcher_foreground`, `ic_launcher_background`, Android 13/14 themed `ic_launcher_monochrome`) and obsidian `#0B0E13` splash screen theme (`values/themes.xml`, `values-v31/themes.xml`) eliminating white launch flashes.
- **Studio Product Hardware Visuals & Custom Icons**: Added 6 cohesive dark studio hardware renders (FreePods 3C, OpenSnap N2, SpaceBuds, Headphones, Neckband, Speaker) plus custom vector Left/Right earbud, charging case, battery gauge, brand mark, live audio wave, and mini EQ sparkline composables.
- **Bluetooth Audio Routing Tracker (`BluetoothAudioRouter`)**: Monitors live Android A2DP/HFP profile connection state, requests audio profile connection automatically when connecting, and shows a clear one-tap **Connect audio** banner if controls connect without media audio routing.
- **Safe Local Stereo Find My Earbuds (`EarbudFinderAudio`)**: Synthesizes a stereo-panned high-frequency locating chime (Left / Right / Both) over `STREAM_MUSIC`, saves current media volume beforehand, and unconditionally restores original media volume and audio focus on Stop, disconnect, or app pause.
- **Dedicated Equalizer & Touch Controls Screens**: Split Equalizer (with fluidly animated frequency response curve and haptic slider detents) and Touch Controls into focused sub-screens with smooth slide/fade transitions and proper Android system Back button (`BackHandler`) navigation.
- **Active Audio Hero Card**: Automatically promotes an actively playing compatible device to a featured hero card at the top of the Device Picker for one-tap control access.
- **Compose Preview Suite & Expanded Unit Tests**: Added `OpenSoundPreviews.kt` and expanded `RcspProtocolTest.kt` to 7 unit tests verifying non-dynamic 11-byte EQ encoding, strict FreePods 3C / OpenSnap N2 hardware gating, and case battery visibility rules.

### Changed
- **Consumer-Grade UI/UX Redesign**: Completely replaced the technical v1 dashboard with a calm, spacious obsidian dark interface inspired by modern flagship audio companions.
- **Plain Human Copy**: Removed the RCSP Protocol Console, raw hex sender, protocol/SPP/PID/MAC technical metadata, ALL-CAPS eyebrows, and raw exception strings in favor of friendly, actionable consumer messaging.
- **Strict Per-Model Hardware Gating**: Audited all 23 cataloged JieLi RCSP profiles against real hardware capabilities so unsupported features (e.g., ANC, Dual-Device, Spatial Audio, Find Earbuds on FreePods 3C; ANC and `0x19` host list on OpenSnap N2) are never shown.
- **Balanced Toggle Grid**: Automatically switches odd trailing quick-mode toggles to full-width rows so every device model maintains clean layout symmetry.

### Fixed
- **Audio Playing From Phone Speakers**: Fixed SPP-only connections leaving A2DP audio disconnected by binding A2DP/HFP proxies and guiding audio routing.
- **Find My Earbuds Volume Stuck High**: Replaced broken JieLi `0x19` SearchDev command with local stereo A2DP chime and guaranteed volume restoration.
- **Equalizer Sliders Glitches & Snap-Back**: Fixed EQ packet encoding to always send the fixed 11-byte non-dynamic format (`[mode, b0..b9]`, `-10..+10 dB`, 7 active bands for standard models) and prevented incoming RX echoes from overwriting sliders mid-drag.
- **Empty Case Battery Card**: Cleanly hides the Case battery pill when the earbuds do not report a case reading (`<= 0`).
- **Device Picker Top Clipping & Splash Flash**: Anchored `LazyColumn` scroll position when the featured active device resolves and matched hero card surfaces to the studio render backdrop.
- **Live Hardware Verification**: Verified end-to-end on a Samsung Galaxy A13 (Android 14) with a live connected **oraimo OpenSnap N2** (`Left 70%`, `Right 80%`, live EQ preset `Rock`, touch gestures, zero `AndroidRuntime` crashes).

---

## [0.1.0] - 2026-12-18

### Added
- **Clean-Room JieLi RCSP Protocol Stack**:
  - Pure-Kotlin implementation of the JieLi 16-round block cipher (`JlAuthCipher.kt`) and bidirectional challenge-response authentication handshake.
  - Incremental `FE DC BA ... EF` stream framer, LTV/Attr codecs, and RCSP/custom command builders (`RcspPacket.kt`).
  - Classic Bluetooth SPP RFCOMM client (`OraimoSppClient.kt`) with initial state sync and asynchronous notification handling.
- **23-Model Oraimo Device Catalog (`OraimoDeviceCatalog.kt`)**: Cataloged FreePods 3C, OpenSnap N2, and 21 additional JieLi RCSP Classic SPP oraimo earbuds, headphones, neckbands, and speakers plus generic SPP fallback.
- **Protocol Reference (`PROTOCOL.md`)**: Documented transport UUIDs, authentication handshake, RCSP framing, standard commands, and custom `0xFF` opcodes.
- **Initial Android App Scaffold**: Gradle 9 / Kotlin 2.3 / Jetpack Compose Material 3 project (`opensound-app/`) with core battery, ANC, EQ, touch controls, game mode, and dual-device foundations plus initial unit tests.
