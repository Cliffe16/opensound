# Changelog

Notable changes to OpenSound are listed here.

## [0.5.0] - 2026-12-20

### Added
- **Background Dual-device auto-restore**: Saves your Dual-device preference per device and automatically re-enables multipoint (`0x0A 0x02`) via a lightweight Bluetooth A2DP connection receiver whenever your earbuds reconnect, even when OpenSound is closed.
- **Instant auto-connect**: Opens straight into your active earbuds on launch if media audio is already connected.
- **1-tap Dual-device and EQ presets on Home**: Switch EQ presets or toggle Dual-device directly from the bottom Home deck without digging into submenus.
- **Interactive vertical Graphic EQ**: Drag directly across the frequency curve and vertical fader rails with per-dB haptic feedback and live frequency readouts.
- **Bundled `Plus Jakarta Sans` typography**: Replaces default Android system font across all screens.

### Changed
- **Performance and release optimization**: Moved paired-device scanning off the main thread onto `Dispatchers.IO`, cached the working SPP UUID route per device MAC, trimmed handshake and sync delays, downscaled all 10 hardware renders from `1024x1024` (~420 KB each) to `480x480` (~14 KB each), and enabled R8 minification and resource shrinking on release builds.
- **Sleek unboxed UI**: Replaced bordered cards, circular icon frames, and stock Material switches and sliders with pure canvas surfaces (`#090A0D` dark / `#FFFFFF` light), circular battery ring gauges, custom spring-animated switches and sliding pills, and hairline Settings rows.

## [0.4.0] - 2026-12-18

### Changed
- **Visual craft without clutter**: Kept the minimal Home and Settings structure while adding warm alabaster light surfaces (`#F4F3EF`), smoked obsidian dark surfaces (`#0E1014`), circular top-bar controls, tactile press feedback, and a studio stage spotlight behind the product artwork.
- **Icons and visual cues**: Added the OpenSound brand mark on the picker header, animated 3-bar live audio badges, sculpted battery capsules, a filled EQ curve preview on the Home Equalizer card, tinted icon badges on every Settings row, dB scale markers on the Equalizer monitor, and dot-pattern badges on Touch controls.

## [0.3.1] - 2026-12-18

### Added
- Dedicated **Dual-device** screen under Settings showing the multipoint toggle and a **Connected devices** list.
- Live `0x19` host list query whenever Dual-device is opened or enabled, displaying all connected and paired host devices (with Connect, Disconnect, and Forget controls) on models whose firmware reports them, and showing "This phone" plus a clear note on models whose firmware does not report the second host name.

## [0.3.0] - 2026-12-18

### Changed
- **System light and dark theme**: Switched from a fixed dark neon-green palette to an adaptive theme following Android system settings, with muted green accents and plain flat surfaces.
- **Minimal main device screen**: Kept only the device image, battery strip, ANC bar (on ANC models), and Equalizer on the main screen.
- **Settings screen**: Moved Touch controls, Game mode, Spatial audio, Adaptive volume, In-ear detection, Dual-device, Find earbuds, Rename, Refresh, and Switch device behind the top-right Settings gear icon.
- **Shorter, plainer copy**: Removed filler subtitles, technical wording, and AI writing patterns across the app UI, README, and changelog.

## [0.2.1] - 2026-12-18

### Added
- Dedicated `oraimo SpacePods` (1059 / 105D) profile separated from SpaceBuds (630), with ANC, Game mode, Touch controls, and a circular case render.
- Distinct product renders across 10 hardware families, including OpenSnap N2 (smoked translucent LED case and open-ear hook buds), SpaceBuds, SpaceBuds 2, SpaceBuds Neo, and OpenSnap clip models.
- Curved open-ear earbud icons on battery pills and Touch controls for OpenSnap models.

## [0.2.0] - 2026-12-18

### Added
- Custom adaptive launcher icon (foreground, background, and Android 13+ monochrome layer) and matching splash screen theme.
- `BluetoothAudioRouter` to track Android A2DP/HFP audio state, request audio profile routing on connect, and show a Connect prompt if media audio is not connected yet.
- `EarbudFinderAudio` for Find earbuds using a stereo-panned local chime (Left, Right, Both) over `STREAM_MUSIC` with guaranteed volume restoration on stop, disconnect, or app pause.
- Separate Equalizer and Touch controls screens with Android Back button (`BackHandler`) support.
- Expanded unit tests covering 11-byte non-dynamic EQ framing, FreePods 3C / OpenSnap N2 capability gating, and case battery hiding.

### Fixed
- Media playing through phone speakers when only the SPP settings link was open.
- Find earbuds raising volume via JieLi `0x19` without playing a sound or restoring volume.
- Equalizer failing on dynamic EQ packets and sliders jumping mid-drag on incoming device packets.
- Empty case battery tile shown when earbuds do not report case charge.
- Unsupported toggles appearing on models without the hardware.

## [0.1.0] - 2026-12-18

### Added
- Kotlin implementation of the JieLi 16-round auth cipher (`JlAuthCipher.kt`), `FE DC BA ... EF` stream framer (`RcspPacket.kt`), and Classic Bluetooth SPP client (`OraimoSppClient.kt`).
- Initial catalog of 23 JieLi RCSP oraimo devices and protocol notes in `PROTOCOL.md`.
- Initial Android Jetpack Compose project scaffold and unit tests.
