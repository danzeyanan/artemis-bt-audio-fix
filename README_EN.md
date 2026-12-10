<div align="center">

# Artemis BT Audio Fix

**A minimal Xposed / LSPosed module that fixes MediaTek Bluetooth A2DP silence in Artemis / Moonlight by remapping `USAGE_GAME` to `USAGE_MEDIA`**

[简体中文](README.md) · [English](README_EN.md)

[![Release](https://img.shields.io/github/v/release/danzeyanan/artemis-bt-audio-fix?label=Release)](https://github.com/danzeyanan/artemis-bt-audio-fix/releases/latest)
[![Build APK](https://github.com/danzeyanan/artemis-bt-audio-fix/actions/workflows/build.yml/badge.svg)](https://github.com/danzeyanan/artemis-bt-audio-fix/actions/workflows/build.yml)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84)](https://developer.android.com/)
[![LSPosed / Vector](https://img.shields.io/badge/LSPosed%20%2F%20Vector-API%2082%2B-2563EB)](https://github.com/LSPosed/LSPosed)
[![License: MIT](https://img.shields.io/github/license/danzeyanan/artemis-bt-audio-fix)](LICENSE)

</div>

---

## Overview

This module does one minimal thing: inside scoped apps, it remaps `AudioAttributes.USAGE_GAME` (`14`) to `AudioAttributes.USAGE_MEDIA` (`1`).

It works around a **MediaTek Bluetooth A2DP software-encoding HAL `DISABLED` deadlock** triggered when streaming with [Artemis](https://github.com/ClassicOldSong/moonlight-android) or [Moonlight](https://github.com/moonlight-stream/moonlight-android) over Bluetooth headphones—where audio goes completely silent upon entering a stream and stays dead across the entire OS until the Bluetooth headset is disconnected and reconnected.

👉 **[Download the latest APK from Releases](https://github.com/danzeyanan/artemis-bt-audio-fix/releases/latest)**

---

## Symptom

- Device speakers work normally during streaming.
- With Bluetooth A2DP headphones connected (e.g., AptX), audio goes completely silent as soon as the Artemis / Moonlight stream starts.
- **Even after exiting the stream, all other apps (music, video, etc.) have zero Bluetooth audio** until the headset is disconnected and reconnected.

---

## Root Cause

```mermaid
flowchart TD
    A["Artemis / Moonlight creates AudioTrack"] --> B["Sets AudioAttributes.USAGE_GAME (14)"]
    B --> C["AudioFlinger reports audio_context=8 to com.android.bluetooth"]
    C --> D["btif_av triggers BTIF_AV_SET_LATENCY_REQ_EVT -> endSession()"]
    D --> E["MTK A2DP SW-encoding HAL enters state=DISABLED"]
    E --> F["BTA_AvReconfig + startSession() fails to recover -> system-wide BT silence"]

    A -. "With this module" .-> G["Remapped to AudioAttributes.USAGE_MEDIA (1)"]
    G --> H["AudioFlinger reports audio_context=4"]
    H --> I["No latency reconfiguration -> stable A2DP audio"]
```

1. `Artemis` (`com.limelight.noir`) / `Moonlight` (`com.limelight`) calls `AudioAttributes.Builder.setUsage(AudioAttributes.USAGE_GAME)` in `AndroidAudioRenderer.createAudioTrack`.
2. `AudioFlinger` reports `USAGE_GAME` as `audio_context=8` to `com.android.bluetooth`, causing `btif_av` to trigger `BTIF_AV_SET_LATENCY_REQ_EVT` and `btif_a2dp_source_end_session()`.
3. On devices using MediaTek's software-encoded A2DP HAL path (`persist.bluetooth.a2dp_offload.disabled=true`), `BTAudioHalDeviceProxyAIDL` enters `state=DISABLED` after `endSession()` and fails to recover after `BTA_AvReconfig` + `startSession()`, flooding logs with:
   - `out_resume: state=DISABLED NOT allow to resume?!`
   - `out_write: state=DISABLED failed to resume`
4. `USAGE_MEDIA` (`audio_context=4`) avoids triggering `BTIF_AV_SET_LATENCY_REQ_EVT` / `endSession()`, keeping the A2DP media stream alive.

---

## How It Works

The module hooks `android.media.AudioAttributes$Builder.setUsage(int)` and replaces `USAGE_GAME (14)` with `USAGE_MEDIA (1)`:

- Leaves the original Artemis / Moonlight APK and signature untouched (keeps existing PC pairings).
- Does not touch `/system`, `/vendor`, or the Bluetooth HAL.
- Runs strictly inside apps selected in the LSPosed / Vector scope.
- Logs once per process on the first remap (`remapped USAGE_GAME (14) -> USAGE_MEDIA (1)`) for easy verification without log spam.

> **Note**: This is a minimal workaround for a device ROM / Bluetooth HAL bug (the trade-off is not advertising game low-latency metadata to the Bluetooth stack). A proper fix belongs in the device Bluetooth HAL/ROM, or as an optional "Audio Usage" toggle in upstream streaming clients for non-root users.

---

## Installation & Usage

1. Make sure your device is rooted with **LSPosed** or **Vector** (Xposed API >= 82).
2. Download the latest `ArtemisBtAudioFix-*.apk` from [Releases](https://github.com/danzeyanan/artemis-bt-audio-fix/releases/latest) and install it.
3. Open LSPosed / Vector Manager -> **Modules** -> enable **Artemis BT Audio Fix**.
4. In **Scope**, select only your streaming app(s):
   - `com.limelight.noir` (Artemis)
   - `com.limelight` (Moonlight, optional)
   - Any other game exhibiting the same Bluetooth A2DP deadlock.
5. Force-stop and relaunch the target app.

To verify it is working, check LSPosed logs after starting a stream:

```text
ArtemisAudioFix: hooked AudioAttributes$Builder.setUsage in com.limelight.noir
ArtemisAudioFix: remapped USAGE_GAME (14) -> USAGE_MEDIA (1) in com.limelight.noir
```

---

## Verified Devices

| Device Class | Platform / BT Path | Android Version | Framework | Status |
| --- | --- | --- | --- | --- |
| MediaTek Android Tablet | MediaTek + A2DP SW encoding (`a2dp_offload.disabled=true`) | Android 15 | Vector / LSPosed | Working |

Tested on another device? Please share your result using the **Device Compatibility Report** template in [Issues](https://github.com/danzeyanan/artemis-bt-audio-fix/issues/new/choose)!

---

## Build from Source

The repo includes a minimal compile-only Xposed API stub (`:xposed-stub`) so builds never fail due to unreachable legacy Xposed Maven repositories.

- **GitHub Actions**: Every push to `main` or `v*` tag builds the APK automatically; `v*` tags publish a GitHub Release with `SHA256SUMS.txt`.
- **Local build** (JDK 17 + Android SDK Platform 35):
  ```bash
  gradle assembleDebug
  ```

---

## Contributing & Changelog

- Contributions and compatibility reports are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md).
- Release history is tracked in [CHANGELOG.md](CHANGELOG.md).

## License

Released under the [MIT License](LICENSE).
