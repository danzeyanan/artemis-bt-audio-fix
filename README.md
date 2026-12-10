<div align="center">

# Artemis BT Audio Fix

**修复部分联发科（MediaTek）A2DP 软编设备在 Artemis / Moonlight 串流时蓝牙耳机卡死无声的极简 Xposed / LSPosed 模块**

[简体中文](README.md) · [English](README_EN.md)

[![Release](https://img.shields.io/github/v/release/danzeyanan/artemis-bt-audio-fix?label=Release)](https://github.com/danzeyanan/artemis-bt-audio-fix/releases/latest)
[![Build APK](https://github.com/danzeyanan/artemis-bt-audio-fix/actions/workflows/build.yml/badge.svg)](https://github.com/danzeyanan/artemis-bt-audio-fix/actions/workflows/build.yml)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84)](https://developer.android.com/)
[![LSPosed / Vector](https://img.shields.io/badge/LSPosed%20%2F%20Vector-API%2082%2B-2563EB)](https://github.com/LSPosed/LSPosed)
[![License: MIT](https://img.shields.io/github/license/danzeyanan/artemis-bt-audio-fix)](LICENSE)

</div>

---

## 简介

本模块只做一件事：将作用域内应用的 `AudioAttributes.USAGE_GAME`（`14`）重映射为 `USAGE_MEDIA`（`1`）。

它用于规避部分联发科（MediaTek）设备在蓝牙 A2DP 软编路径下，因游戏低延迟音频会话重配触发的 **蓝牙 HAL `DISABLED` 死锁**——避免进入 [Artemis](https://github.com/ClassicOldSong/moonlight-android) / [Moonlight](https://github.com/moonlight-stream/moonlight-android) 串流后蓝牙耳机瞬间无声，甚至退出串流后整机所有 App 蓝牙音频全部失效的问题。

👉 **[前往 Releases 下载最新 APK](https://github.com/danzeyanan/artemis-bt-audio-fix/releases/latest)**

---

## 问题现象

如果你的设备出现以下**全部特征**，大概率命中了同一个 Bug：

- 扬声器外放串流完全正常。
- 连接蓝牙耳机（例如 AptX 等 A2DP 编码耳机）后，进入 Artemis / Moonlight 串流画面立刻**完全无声**。
- **退出串流后，其他 App（音乐、视频、短视频等）通过蓝牙耳机依然无声**，必须断开重连（或放回充电仓重新连接）才能恢复。

---

## 根因链路

```mermaid
flowchart TD
    A["Artemis / Moonlight 创建 AudioTrack"] --> B["默认设置 AudioAttributes.USAGE_GAME (14)"]
    B --> C["AudioFlinger 上报 audio_context=8 至 com.android.bluetooth"]
    C --> D["btif_av 触发 BTIF_AV_SET_LATENCY_REQ_EVT -> endSession()"]
    D --> E["MTK 蓝牙软编 HAL (a2dp_offload.disabled=true) 进入 state=DISABLED"]
    E --> F["后续 BTA_AvReconfig + startSession() 无法恢复流 -> 整机蓝牙无声"]

    A -. "启用本模块" .-> G["重映射为 AudioAttributes.USAGE_MEDIA (1)"]
    G --> H["AudioFlinger 上报 audio_context=4"]
    H --> I["不触发低延迟会话重配 -> 蓝牙 A2DP 稳定出声"]
```

1. **客户端声明游戏音频用途**：`Artemis`（`com.limelight.noir`）/ `Moonlight`（`com.limelight`）在 `AndroidAudioRenderer.createAudioTrack` 中使用 `AudioAttributes.Builder.setUsage(AudioAttributes.USAGE_GAME)`。
2. **蓝牙栈触发低延迟重配**：`AudioFlinger` 将 `USAGE_GAME` 作为 `audio_context=8` 上报给 `com.android.bluetooth`，`btif_av` 收到后触发 `BTIF_AV_SET_LATENCY_REQ_EVT` 并调用 `btif_a2dp_source_end_session()`。
3. **MTK 蓝牙软编 HAL 死锁**：在启用 A2DP 软件编码的路径下（`persist.bluetooth.a2dp_offload.disabled=true`），`MtkBTAudioProviderStub` 执行 `endSession` 后，`BTAudioHalDeviceProxyAIDL` 进入 `state=DISABLED`，且无法从随后的 `BTA_AvReconfig` + `startSession()` 中恢复已打开的流，导致系统音频持续报错：
   - `out_resume: state=DISABLED NOT allow to resume?!`
   - `out_write: state=DISABLED failed to resume`
   从而拖死整机所有 A2DP 音频流，直到蓝牙断开重连重置 HAL 状态。
4. **为什么 `USAGE_MEDIA` 正常**：`USAGE_MEDIA`（`audio_context=4`）不会触发 `BTIF_AV_SET_LATENCY_REQ_EVT` / `endSession()` 重配流程，蓝牙保持稳定的 A2DP 媒体流状态。

---

## 修复原理与特点

模块仅 Hook `android.media.AudioAttributes$Builder.setUsage(int)`，当参数为 `USAGE_GAME (14)` 时替换为 `USAGE_MEDIA (1)`：

- **无侵入**：不修改原版 Artemis / Moonlight APK 与签名，保留原有电脑配对记录。
- **不改系统**：不修改 `/system`、`/vendor` 系统分区或蓝牙 HAL，随时可在管理器里一键开关或卸载。
- **精准作用域**：仅在 LSPosed / Vector 勾选的目标 App 进程内生效，不影响系统其他应用。
- **首次重映射日志**：首次拦截生效时会向 LSPosed 日志输出一条 `remapped USAGE_GAME (14) -> USAGE_MEDIA (1)`，方便排查验证且不刷屏。

> **说明**：这是针对设备蓝牙 HAL / ROM 蓝牙栈兼容性缺陷的最小绕过方案（代价是不再向蓝牙栈声明游戏低延迟 metadata）。根本修复仍需设备 ROM / 蓝牙 HAL 维护者解决 `endSession -> DISABLED` 无法恢复的问题；非 Root 用户则可期待上游串流客户端提供可选的 Audio Usage 切换开关。

---

## 安装与使用

1. 确保设备已具备 Root 环境，并安装了 **LSPosed** 或 **Vector**（Xposed API >= 82）。
2. 前往 [Releases](https://github.com/danzeyanan/artemis-bt-audio-fix/releases/latest) 下载最新的 `ArtemisBtAudioFix-*.apk` 并安装。
3. 打开 LSPosed / Vector 管理器 -> **模块** -> 启用 **Artemis BT Audio Fix**。
4. 在**作用域（Scope）**中仅勾选目标串流应用：
   - `com.limelight.noir`（Artemis）
   - `com.limelight`（Moonlight，按需勾选）
   - 其它触发相同蓝牙死锁的游戏也可单独勾选测试。
5. **强行停止**目标应用后重新打开并进入串流即可生效。

### 如何确认模块已生效？

在 LSPosed / Vector 的日志中查看模块日志，进入串流后如果出现下面两行，即代表已正常拦截并重映射：

```text
ArtemisAudioFix: hooked AudioAttributes$Builder.setUsage in com.limelight.noir
ArtemisAudioFix: remapped USAGE_GAME (14) -> USAGE_MEDIA (1) in com.limelight.noir
```

---

## 已验证设备

| 设备类型 | 芯片 / 蓝牙路径 | Android 版本 | 框架 | 结果 |
| --- | --- | --- | --- | --- |
| 联发科平台 Android 平板 | MediaTek + A2DP 软编（`a2dp_offload.disabled=true`） | Android 15 | Vector / LSPosed | 正常修复 |

欢迎在 [Issues](https://github.com/danzeyanan/artemis-bt-audio-fix/issues/new/choose) 使用 **Device Compatibility Report** 模板反馈你的机型测试结果，帮助更多同平台用户！

---

## 常见问题（FAQ）

<details>
<summary><strong>1. 设备没有 Root 能用这个模块吗？</strong></summary>

不能。Xposed / LSPosed 模块依赖 Root 环境在目标应用进程内做运行时 Hook。非 Root 设备可以关注或向上游 [Artemis](https://github.com/ClassicOldSong/moonlight-android) 提议增加「Audio Usage 设为 Media」的兼容选项。
</details>

<details>
<summary><strong>2. 启用后还是没声音怎么办？</strong></summary>

- 先检查之前是否已经触发了蓝牙死锁：把蓝牙耳机放回充电仓或断开重连一次，重置 HAL 状态。
- 确认 LSPosed 作用域里已勾选目标 App，且修改作用域后**强行停止**并重启了目标 App。
- 检查 LSPosed 日志中是否出现了 `ArtemisAudioFix: remapped USAGE_GAME (14) -> USAGE_MEDIA (1)`。如果已出现但仍无声，说明你的设备可能是另一类蓝牙音频问题，欢迎脱敏后提 Issue 附上日志。
</details>

<details>
<summary><strong>3. 改成 USAGE_MEDIA 会明显增加音频延迟吗？</strong></summary>

实际延迟仍主要取决于蓝牙耳机本身与当前使用的 A2DP 编码（如 AAC / AptX / LDAC）。关闭 `USAGE_GAME` 仅避免通知蓝牙栈切换低延迟游戏音频上下文，正常远程办公与日常串流几乎无感知，至少比完全无声可用得多。
</details>

<details>
<summary><strong>4. 升级新版本 APK 时提示“签名不一致”怎么办？</strong></summary>

当前 Releases 由 GitHub Actions 使用临时 Debug 密钥自动构建，不同构建批次的签名可能不同。升级前直接卸载旧版本模块再安装新版，然后在 LSPosed 中重新勾选作用域即可（模块本身无本地数据）。
</details>

---

## 从源码构建

项目内置了最小化的编译期 Xposed Stub（`:xposed-stub` 以 `compileOnly` 方式接入），不依赖已下线或不稳定的外部 Xposed Maven 仓库。

- **GitHub Actions**：推送到 `main` 分支或推送 `v*` 标签时会自动执行 `gradle assembleDebug`，打标签会自动生成 GitHub Release 并附带 `SHA256SUMS.txt`。
- **本地构建**（需要 JDK 17 与 Android SDK Platform 35）：
  ```bash
  gradle assembleDebug
  ```

---

## 参与贡献

欢迎提交设备兼容性反馈、文档改进或 PR，详情请见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 更新日志

详见 [CHANGELOG.md](CHANGELOG.md)。

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
