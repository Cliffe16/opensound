# OpenSound

An unofficial Android companion app for oraimo Bluetooth earbuds, headphones, neckbands, and speakers that use the JieLi RCSP protocol over Classic Bluetooth SPP.

## Why I built this

The official oraimo Sound app was too buggy to use day to day, with unreliable connections and broken controls. I reverse engineered the Bluetooth protocol used by my earbuds (FreePods 3C and OpenSnap N2) and wrote a smaller native Android app in Kotlin and Jetpack Compose that stays out of the way and works reliably.

## What it does

- Follows your phone's light and dark theme.
- Keeps the main device screen minimal: product view, battery levels, ANC toggle (on models with ANC), and Equalizer.
- Puts everything else under the top-right Settings gear: Touch controls, Game mode, Spatial audio, Adaptive volume, In-ear detection, Dual-device, Find earbuds, and Rename.
- Only shows controls your specific hardware supports. Case battery is hidden when the earbuds do not report a case reading.
- Tracks Android Bluetooth media audio (A2DP/HFP) alongside the settings link and prompts you to connect audio if sound is still going through phone speakers.
- Plays a stereo-panned chime (Left, Right, or Both) for Find earbuds over media audio, saves your current volume beforehand, and restores it when you stop or leave the app.
- Supports 7-band and 10-band custom equalizer tuning with saved presets.

## Supported devices

OpenSound includes profiles for 24 oraimo JieLi RCSP devices, plus a conservative fallback for other paired JieLi Classic Bluetooth SPP devices:

| Category | Models |
| --- | --- |
| TWS Earbuds | FreePods 3C, FreePods Pro+, AirBuds 4, SpacePods, SpaceBuds, SpaceBuds 2, SpaceBuds 2i, SpaceBuds Fit, SpaceBuds Neo, SpaceBuds Neo+, SpaceBuds Air+ |
| Open-Ear | OpenSnap N2, OpenSnap N3, OpenSnap Air, OpenSnap 2 |
| Headphones & Neckbands | BoomPop2, BoomPop2S, BoomPop Air+, BoomPop Lite, BoomPop Pro, Necklace Lite, Necklace 5 |
| Speakers | SpaceBox, SpaceBox Active |

Protocol notes, packet framing, and command tables are in [PROTOCOL.md](PROTOCOL.md).

## Installation

### Requirements

- Android 8.0 (API 26) or newer (tested on Android 14 / Samsung Galaxy A13)
- JDK 21 and Android SDK (API 35) to build from source

### Build and install with Gradle and ADB

1. Clone the repository:
   ```bash
   git clone https://github.com/Cliffe16/opensound.git
   cd opensound/opensound-app
   ```
2. Pair your earbuds in Android Bluetooth settings.
3. Connect your phone over USB with USB Debugging enabled, then build and install:
   ```bash
   # Linux / macOS
   ./gradlew assembleDebug
   adb install -r -g app/build/outputs/apk/debug/app-debug.apk
   ```
   ```powershell
   # Windows (PowerShell)
   .\gradlew.bat assembleDebug
   adb install -r -g app\build\outputs\apk\debug\app-debug.apk
   ```
4. Open **OpenSound**, allow Bluetooth permissions, and pick your device.

### Build in Android Studio

1. Open `opensound-app/` in Android Studio.
2. Wait for Gradle sync, connect your phone, and press Run.

### Run tests

```bash
cd opensound-app
./gradlew testDebugUnitTest
```

### Dual-device switching on Ubuntu

For models with multipoint hardware (such as OpenSnap N2):

1. Turn **Dual-device** on in OpenSound Settings while both earbuds are out of the case, then pair them on Ubuntu.
2. In Ubuntu Settings -> Sound -> Output, pick **High Fidelity Playback (A2DP Sink)** instead of Handsfree (HFP/HSP).
3. If pausing a video on Ubuntu does not hand audio back to your phone, configure WirePlumber to suspend idle BlueZ outputs after 2 seconds (`session.suspend-timeout-seconds = 2`).

## License and disclaimer

OpenSound is licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE).

This is an independent interoperability project written from scratch. It contains no proprietary binaries, decompiled source code, or copyrighted assets from the official oraimo Sound app. Product names belong to Transsion Holdings / oraimo and are used only to identify compatible hardware.
