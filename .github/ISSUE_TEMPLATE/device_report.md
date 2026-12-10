---
name: Device Compatibility Report
about: 反馈某款设备测试有效或无效 / Report whether this module works on your device
title: "[Device] <Device Model / SoC> - <Working / Not Working>"
labels: compatibility
assignees: ''
---

### 设备信息 / Device Info
- **设备型号 / Device Model**: (例如 Lenovo Xiaoxin Pad / Redmi xxx，无需提供序列号)
- **芯片平台 / SoC**: (例如 MediaTek Dimensity / Helio / Snapdragon)
- **Android 版本与 ROM / Android & ROM**: (例如 Android 15, Stock ROM / GSI)
- **A2DP Offload 状态（可选）**: (`adb shell getprop persist.bluetooth.a2dp_offload.disabled`)
- **蓝牙编码 / BT Codec**: (例如 AptX / AAC / SBC / LDAC)
- **Xposed 框架 / Framework**: (例如 LSPosed / Vector 版本)
- **目标应用 / Target App**: (例如 Artemis `com.limelight.noir` / Moonlight `com.limelight`)

### 测试结果 / Result
- [ ] 修复成功，蓝牙耳机正常出声且退出后系统蓝牙不卡死 / Fixed!
- [ ] 无效，仍然无声 / Not working

### 补充说明或脱敏日志 / Notes or Redacted Logs
> 请勿粘贴设备序列号、蓝牙 MAC 地址或个人 IP。
