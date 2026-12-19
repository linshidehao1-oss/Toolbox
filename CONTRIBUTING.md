# 贡献指南（CONTRIBUTING）

感谢关注 **轻巧工具箱 · LightToolbox**！欢迎提交问题反馈、文档改进、新工具建议或代码 Pull Request。

## 贡献原则

1. **离线优先、模块隔离**：新增纯离线工具请放入 `单机` 模块，依赖网络的工具请放入 `联网` 模块并确保使用免密钥公共接口，不影响无网环境使用。
2. **隐私与零追踪**：不引入广告 SDK、第三方统计分析 SDK 或非必要的敏感权限。
3. **Material Design 3 与无障碍**：交互控件保持不小于 `48dp` 点击热区，图标补充 `contentDescription`，核心按钮补充 `Modifier.testTag(...)`。
4. **安全底线**：不提交任何 keystore、密码、API Key 或真实个人数据；外部 URL 必须经过 `SafeUrlValidator` 校验。

## 开发环境

- Android Studio（支持 Kotlin 2.4+ / AGP 9）
- JDK 17
- Android SDK（`compileSdk 36` / `minSdk 24`）

## 提交 Pull Request 前检查

1. 在本地运行核心单元测试并通过：
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.example.ToolboxLogicTest"
   ```
2. 确认 Debug 构建与 R8 压缩均无报错：
   ```bash
   ./gradlew assembleDebug :app:minifyReleaseWithR8
   ```
3. 保持提交范围清晰单一，PR 描述中说明改动目的、测试步骤与截图（如涉及界面调整）。
4. 新增工具或行为变更时，同步更新 `README.md` 与 `PRIVACY.md`（若涉及新权限或新数据源）。

## 问题反馈

- 发现 Bug 请使用 [Bug 反馈模板](.github/ISSUE_TEMPLATE/bug_report.md)
- 有功能建议请使用 [功能建议模板](.github/ISSUE_TEMPLATE/feature_request.md)
