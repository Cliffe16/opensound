# OpenSound

A clean, fast, open-source Android companion app for **oraimo** Bluetooth earbuds, headphones, neckbands, and speakers that speak the JieLi RCSP protocol over Classic Bluetooth SPP.

---

## Why This Exists

The official **oraimo Sound** app suffers from frequent connection drops, sluggish UI, intrusive prompts, and bugs that make everyday earbud control frustrating.

**OpenSound** was built from the ground up as a lightweight, reliable, ad-free replacement with zero tracking, no account wall, and a calm dark consumer UI focused strictly on controlling the hardware features your specific earbuds actually have.

---

## Features

- **Instant Active Audio Spotlight**: Automatically highlights whichever compatible device is currently playing audio so you can jump straight into controls in one tap.
- **Real Audio Routing Awareness**: Monitors Android Bluetooth A2DP/HFP state alongside the settings link, attempts to route audio automatically, and offers a one-tap **Connect audio** banner if media is still routed to phone speakers.
- **Hardware-Accurate Controls**: Strictly gates every toggle and screen to what your exact model physically supports — no phantom ANC, Dual-Device, or empty Case battery tiles.
- **Live Battery Readouts**: Left, Right, and Charging Case levels with charging indicators (Case battery cleanly hides when the buds are out of the case and no case level is reported).
- **Smooth Animated Equalizer**: Built-in presets (*Standard, HavyBass, Rock, Jazz, Vocal, Flat*, plus *Balance* on supported models), smooth frequency response curve, custom 7-band / 10-band fine-tuning with haptic detents, and saved custom presets.
- **Touch Controls**: Remap Left and Right Single, Double, and Triple tap gestures (and Tap & Hold on supported models) with quick Music / Volume presets.
- **Noise Control (ANC Models)**: Switch between Noise Cancelling, Off, and Transparency/Aware mode.
- **Dual-Device Connection (Multipoint Models)**: Enable dual-device switching so you can stay connected to your phone and laptop simultaneously, plus host management on models that expose a paired-device list.
- **Safe Find My Earbuds**: Plays a stereo-panned locating chime (Left, Right, or Both) over media audio while saving your original media volume and unconditionally restoring it when stopped or when you leave the app.

---

## Supported Devices

OpenSound supports **24 cataloged oraimo JieLi RCSP models** plus a conservative fallback for other compatible JieLi Classic Bluetooth SPP audio devices:

| Category | Models |
|---|---|
| **TWS Earbuds** | FreePods 3C, FreePods Pro+, AirBuds 4, SpacePods, SpaceBuds, SpaceBuds 2, SpaceBuds 2i, SpaceBuds Fit, SpaceBuds Neo, SpaceBuds Neo+, SpaceBuds Air+ |
| **Open-Ear** | OpenSnap N2, OpenSnap N3, OpenSnap Air, OpenSnap 2 |
| **Headphones & Neckbands** | BoomPop2, BoomPop2S, BoomPop Air+, BoomPop Lite, BoomPop Pro, Necklace Lite, Necklace 5 |
| **Speakers** | SpaceBox, SpaceBox Active |

> For protocol details, packet framing, and per-command documentation, see [PROTOCOL.md](PROTOCOL.md).

---

## Installation

### Requirements
- **Android 8.0 (API 26)** or newer (tested on Android 14 / Samsung Galaxy A13)
- **JDK 21** and **Android SDK (API 35)** to build from source

### Option 1: Build & Install via Gradle + ADB
1. Clone this repository:
   ```bash
   git clone https://github.com/Cliffe16/opensound.git
   cd opensound/opensound-app
   ```
2. Pair your earbuds with your phone in Android Bluetooth settings.
3. Connect your Android phone over USB with **USB Debugging** enabled, then build and install the debug APK:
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
4. Launch **OpenSound**, grant Bluetooth permissions when prompted, and tap your earbuds.

### Option 2: Build in Android Studio
1. Open the `opensound-app/` folder in **Android Studio**.
2. Let Gradle sync, connect your device, and click **Run**.

### Running Unit Tests
```bash
cd opensound-app
./gradlew testDebugUnitTest
```

### Tip for Ubuntu / Linux Dual-Device Switching
On models with Dual-Device hardware (such as **oraimo OpenSnap N2**):
1. Turn **Dual-device connection** ON in OpenSound while both earbuds are out of the case, then connect your earbuds on Ubuntu.
2. In **Ubuntu Settings → Sound → Output**, select **High Fidelity Playback (A2DP Sink)** (avoid Handsfree/HFP, which locks the audio link).
3. If pausing a browser video on Ubuntu doesn't immediately release audio back to your phone, configure WirePlumber to suspend idle BlueZ outputs after ~2 seconds (`session.suspend-timeout-seconds = 2`).

---

## Legal, Clean-Room & License Notice

- **License**: Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE) for full terms.
- **Clean-Room Interoperability**: OpenSound is an independent, unofficial open-source companion app created through black-box/protocol interoperability analysis so device owners can reliably control hardware they own. This repository contains **zero proprietary binaries, zero decompiled code, and zero copyrighted assets** from the official oraimo Sound application.
- **Trademarks**: *oraimo*, *FreePods*, *OpenSnap*, *SpaceBuds*, *BoomPop*, *Necklace*, and *SpaceBox* are trademarks of Transsion Holdings / oraimo. This project is not affiliated with, sponsored by, or endorsed by oraimo or Transsion Holdings.
