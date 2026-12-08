# Artemis BT Audio Fix

一个极简的 Xposed / LSPosed（Vector）模块：将作用域内应用的 `AudioAttributes.USAGE_GAME`（`14`）重映射为 `USAGE_MEDIA`（`1`），用于解决部分联发科（MediaTek）A2DP 软编设备在连接蓝牙耳机运行 **Artemis / Moonlight** 时**整机蓝牙音频卡死无声**的问题。

> A minimal Xposed / LSPosed module that remaps `AudioAttributes.USAGE_GAME` (`14`) to `USAGE_MEDIA` (`1`) in scoped apps to avoid a MediaTek Bluetooth A2DP HAL `DISABLED` deadlock when streaming with Artemis / Moonlight.

---

## 问题现象 / Symptom

- 平板/手机外放完全正常。
- 一旦连接蓝牙耳机（如 AptX 等 A2DP 编码耳机）进入 Artemis / Moonlight 串流画面，耳机立刻完全无声。
- **退出串流后，其他使用蓝牙耳机的 App（如短视频、音乐播放器）依然全部无声**，必须断开耳机重连（或放回充电仓再取出）才能恢复。

## 根因链路 / Root Cause

1. **客户端声明游戏音频用途**：`Artemis`（`com.limelight.noir`）/ `Moonlight`（`com.limelight`）在 `AndroidAudioRenderer.createAudioTrack` 中使用 `AudioAttributes.Builder.setUsage(AudioAttributes.USAGE_GAME)`。
2. **蓝牙栈触发低延迟重配**：`AudioFlinger` 将 `USAGE_GAME` 作为 `audio_context=8` 上报给 `com.android.bluetooth`，`btif_av` 收到后触发 `BTIF_AV_SET_LATENCY_REQ_EVT` 并调用 `btif_a2dp_source_end_session()`。
3. **MTK 蓝牙软编 HAL 死锁**：在启用 A2DP 软件编码的路径下（`persist.bluetooth.a2dp_offload.disabled=true`），`MtkBTAudioProviderStub` 执行 `endSession` 后，`BTAudioHalDeviceProxyAIDL` 进入 `state=DISABLED`，且无法从随后的 `BTA_AvReconfig` + `startSession()` 中恢复已打开的流，导致系统音频持续报错：
   - `out_resume: state=DISABLED NOT allow to resume?!`
   - `out_write: state=DISABLED failed to resume`
   从而拖死整机所有 A2DP 音频流，直到蓝牙断开重连重置 HAL 状态。
4. **为什么 `USAGE_MEDIA` 正常**：`USAGE_MEDIA`（`audio_context=4`）不会触发 `BTIF_AV_SET_LATENCY_REQ_EVT` / `endSession()` 重配流程，蓝牙保持稳定的 A2DP 媒体流状态。

## 修复原理 / How It Works

模块仅 Hook `android.media.AudioAttributes$Builder.setUsage(int)`，当传入参数为 `USAGE_GAME (14)` 时替换为 `USAGE_MEDIA (1)`。

- 不修改原版 Artemis / Moonlight APK 与签名，保留原有配对信息。
- 不修改 `/system`、`/vendor` 系统分区或蓝牙 HAL。
- 只在启用该模块作用域的 App 进程内生效，不影响其他应用。

> **说明**：这是针对设备蓝牙 HAL / ROM 蓝牙栈兼容性缺陷的最小绕过方案（代价是不再向蓝牙栈声明游戏低延迟 metadata）。根本修复仍需设备树 / ROM 维护者在蓝牙栈或 HAL 侧解决 `endSession -> DISABLED` 无法恢复的问题。

---

## 使用方法 / Usage

1. 确保设备已安装 Root 与 **LSPosed / Vector**（API >= 82）。
2. 安装本模块 APK（可在 GitHub Actions 构建产物或 Release 下载，或自行编译）。
3. 在 LSPosed / Vector 管理器中启用 **Artemis BT Audio Fix**。
4. 作用域（Scope）仅勾选目标串流应用：
   - `com.limelight.noir`（Artemis）
   - `com.limelight`（Moonlight，按需）
   - 其它有相同蓝牙卡死现象的游戏也可单独勾选测试。
5. 强行停止目标应用后重新打开即可生效。

---

## 从源码构建 / Build

项目内置了最小化的编译期 Xposed Stub（`:xposed-stub` 以 `compileOnly` 方式接入），不依赖已下线/不稳定的外部 Xposed Maven 仓库。

- **GitHub Actions**：推送到 `main` 或打 `v*` 标签会自动执行 `gradle assembleDebug` 生成 `ArtemisBtAudioFix-debug.apk`。
- **本地构建**（需 JDK 17 与 Android SDK Platform 35）：
  ```bash
  gradle assembleDebug
  ```

---

## 协议 / License

[MIT License](LICENSE)
