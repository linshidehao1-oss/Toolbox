# 轻巧工具箱 · LightToolbox

一款轻量、开源、**离线优先且联网隔离**的 Android 多功能工具箱与休闲街机合集——46 项纯离线工具与小游戏零网可用，20 项免密钥公共接口工具按需联网，零广告、零追踪、免登录。

- **最新版本**：`v0.0.1.rc.02`（包名 `com.linshidehao.toolbox`）
- **下载入口**：前往 [GitHub Releases](https://github.com/linshidehao/LightToolbox/releases) 下载 `LightToolbox-v0.0.1.rc.02-release.apk` 与对应 `.sha256` 校验文件
- **系统要求**：Android 7.0+（`minSdk 24` / `targetSdk 36`）
- **开源协议**：[MIT License](LICENSE)

---

## 界面预览

### 核心主界面

| 单机首页 | 联网首页 | 常用 | 设置 |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/home.jpg" alt="单机首页" width="200" /> | <img src="docs/screenshots/online.jpg" alt="联网首页" width="200" /> | <img src="docs/screenshots/favorites.jpg" alt="常用" width="200" /> | <img src="docs/screenshots/settings.jpg" alt="设置" width="200" /> |

### 单机模块分类

| 效率（12 项） | 生活（14 项） | 小工具（10 项） | 小游戏（10 款） |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/efficiency.jpg" alt="效率" width="200" /> | <img src="docs/screenshots/life.jpg" alt="生活" width="200" /> | <img src="docs/screenshots/quick_tools.jpg" alt="小工具" width="200" /> | <img src="docs/screenshots/games.jpg" alt="小游戏" width="200" /> |

### 联网模块分类

| 网络与极客（5 项） | 天气与生活（5 项） | 阅读与百科（5 项） | 开源与探索（5 项） |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/online_net.jpg" alt="网络与极客" width="200" /> | <img src="docs/screenshots/online_life.jpg" alt="天气与生活" width="200" /> | <img src="docs/screenshots/online_knowledge.jpg" alt="阅读与百科" width="200" /> | <img src="docs/screenshots/online_explore.jpg" alt="开源与探索" width="200" /> |

---

## 精选功能

- **单机与联网彻底隔离**：46 项离线工具与小游戏（效率 12 / 生活 14 / 小工具 10 / 小游戏 10）即使在飞行模式也能完整运行；20 项免密钥联网工具（网络诊断、汇率天气、翻译百科、开源探索）仅在主动查询时联网。
- **Hacker News 深度阅读体验**：支持热门 / 精选 / 最新 / Show / Ask / 收藏（稍后读）六大板块、关键词筛选、排序、分页加载、应用内阅读弹窗、嵌套评论树、已读状态淡化、语音朗读与分享。
- **常用页高效直达**：最近使用默认展示 6 项（超出可一键展开全部），收藏项支持长按或点击菜单置顶、上移、下移与取消收藏，全部工具统一标注「离线 / 联网」。
- **音频播放器**：基于 Media3 ExoPlayer（支持 HLS），整合本地音乐扫描/文档选择、全球直播电台、RSS 播客完整单集收听与 30 秒曲库试听，支持熄屏后台播放。
- **桌面小组件与系统快捷入口**：6 款透明动态 Jetpack Glance 小组件（默认「轻雾玻璃 25%」）、4 项长按桌面快捷方式、2 个控制中心快捷磁贴。
- **七大清晰设置分组**：一级页仅展示「账户与版本、后台同步、网络与安全、小组件、工具与快捷入口、外观、数据管理」及当前状态摘要，详细开关收纳在二级子页。

---

## 离线、隐私与权限承诺

- **离线优先**：所有个人数据（计算记录、待办、倒数日、提词台本、游戏高分、HN 收藏与已读记录等）均保存在设备本地沙盒（Room / DataStore）。
- **零广告零追踪**：不集成任何商业广告或第三方统计追踪 SDK，无需注册账号。
- **最小权限**：仅在您使用分贝仪、相机扫码、本地音频扫描、计时/播放前台服务或后台预警通知时按需申请对应权限，详见 [隐私说明 (PRIVACY.md)](PRIVACY.md)。
- **网络安全**：默认拦截直连 `127.0.0.1` 与私有局域网 IP；可选开启「VPN / Fake-IP 兼容模式」放行公网域名解析出的虚拟地址；XML/RSS 解析已禁用外部实体（防 XXE）。

---

## 功能清单（共 66 项：46 单机 + 20 联网）

### 单机 · 离线模块（46 项）
- **效率（12 项）**：数字时钟、计算器+、提词器、番茄专注、待办清单、单位换算、进制计算、秒表计时、图片压缩、长图拼接、文字卡片、文本助手。
- **生活（14 项）**：帮我做决定、手持弹幕、数日子、计分板、补光灯、商品比价、房贷计算、AA 分账、水平仪、指南针、分贝仪、屏幕尺、节拍器、正念呼吸。
- **小工具（10 项）**：计数器、二维码、大写金额、时间计算、日期计算、随机密码、取色板、屏幕检测、摩斯手电、反应测试。
- **小游戏（10 款）**：袋鼠酷跑、2048 合体、霓虹贪吃蛇、极速打砖块、飞跃管道、经典扫雷、极速打地鼠、色彩记忆闪、像素俄罗斯、星际战机。

### 联网 · 免密钥公共接口模块（20 项）
- **网络与极客（5 项）**：网络测速与诊断、DNS 解析与 WHOIS、短链展开与扫码、HTTP 接口调试台、SSL 证书与体检。
- **天气与生活（5 项）**：全币种实时汇率（支持缓存）、全球天气与空气、全球节假日与时区、食品条码营养查验、全球国家百科速查。
- **阅读与百科（5 项）**：词典翻译与百科、每日一言与历史今天、图书 ISBN 与文献、RSS / Atom 订阅阅读、音频播放器（本地 + 电台/播客 + 试听）。
- **开源与探索（5 项）**：GitHub 开源雷达、开源包版本检索（含 OSV 漏洞）、全球实时地震速报、Hacker News 科技热榜、空间站与航天发射。

---

## 本地构建与测试

需要 JDK 17 与 Android SDK（支持 Gradle 9 / AGP 9）：

```bash
# 运行核心 JVM 单元测试
./gradlew :app:testDebugUnitTest --tests "com.example.ToolboxLogicTest"

# 构建 Debug APK
./gradlew assembleDebug

# 验证 R8 混淆与压缩
./gradlew :app:minifyReleaseWithR8
```

### 发布流程（GitHub Actions）

仓库 `.github/workflows/release.yml` 已强制要求通过 GitHub Secrets 提供正式签名密钥（缺失时构建直接失败，不会回退 Debug 签名）：

- `ANDROID_KEYSTORE_BASE64`：Base64 编码的正式 `.jks` 签名文件
- `STORE_PASSWORD`：Keystore 密码
- `KEY_PASSWORD`：Key 密码

推送标签即可触发自动测试、正式签名构建、生成 `LightToolbox-<tag>-release.apk` 与 `.sha256` 并发布到 GitHub Releases：

```bash
git tag v0.0.1.rc.02
git push origin v0.0.1.rc.02
```

---

## 已知限制

1. 部分免费公共接口（如电台流、REST Countries、Hacker News）受运营商网络环境或接口限流影响，偶发超时或加载较慢时可重试或切换镜像。
2. 语音朗读（TTS）的自然度取决于设备已安装的系统语音引擎，可在「设置 → 工具与快捷入口 → 系统朗读语音包」中切换更自然的语音包。
3. 少数老旧播客/电台音频源仅提供 HTTP 地址，应用虽已配置兼容兜底，但仍优先推荐使用 HTTPS 源。
4. 首次构建 Release 版本时，必须自行配置 GitHub Secrets 签名参数；仓库内不提交任何 keystore 或密码文件。

---

## 参与贡献与许可

欢迎通过 Issue 反馈问题或提交 Pull Request，请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。

本项目基于 [MIT License](LICENSE) 开源发布。
