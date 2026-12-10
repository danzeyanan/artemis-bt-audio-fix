# Contributing / 参与贡献

感谢你关注 **Artemis BT Audio Fix**！无论你是普通用户还是开发者，都非常欢迎参与进来。

Thank you for your interest in **Artemis BT Audio Fix**! Both users and developers are welcome to contribute.

## 你可以如何贡献 / Ways to Contribute

1. **反馈设备兼容性（最简单！）/ Share Device Compatibility**
   - 如果你在某款手机或平板上测试了本模块（无论有效还是无效），欢迎使用 [Device Compatibility Report](.github/ISSUE_TEMPLATE/device_report.md) 模板提交 Issue，我们会将其整理进 README 的已验证设备表格中。
2. **提交 Bug 或改进建议 / Report Bugs or Suggest Improvements**
   - 请使用 [Bug Report](.github/ISSUE_TEMPLATE/bug_report.md) 模板，并附上 LSPosed 模块日志。
3. **提交代码或文档 PR / Pull Requests**
   - 保持改动尽量小而专注（本项目定位为极简 Xposed 绕过模块，不引入不必要的 UI 或权限）。
   - 如果改动了 Java 代码或资源文件，请先确认 `gradle assembleDebug`（或 PR 自动触发的 GitHub Actions）构建通过。

## 隐私与脱敏提醒 / Privacy Checklist

提交日志前，请务必隐藏或删除以下敏感信息（Before posting logs, please redact）：

- 蓝牙设备 MAC 地址（Bluetooth MAC addresses，如 `AA:BB:CC:DD:EE:FF`）
- 设备序列号（Serial Number / IMEI）
- 局域网 / 内网穿透 IP 地址（Tailscale / VPN / private IPs）
- 个人账号、邮箱或本机用户名路径
