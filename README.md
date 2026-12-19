# 轻巧工具箱 · LightToolbox

一款轻量、开源、**离线优先 & 联网独立**的 Android 多功能工具箱与休闲街机合集。采用 **Kotlin + Jetpack Compose + Material Design 3** 构建，内置 **46 款纯离线实用工具与小游戏**（36 工具 + 10 游戏）与 **20 款免密钥公共接口联网工具**（4 大在线分类），共 **66 项功能**，所有个人记录与偏好均保存在设备本地，无广告、无商业追踪。

---

## 核心特性

- **单机与联网彻底分离**：底部导航提供独立「单机」（46 项纯离线工具与小游戏）与「联网」（20 项免密钥公共接口工具，分 4 大分类 × 5 项）标签页。即使处于飞行模式或无网环境，「单机」全部效率工具与小游戏均可独立流畅使用。
- **高自由度与免密钥开放接口**：联网工具全部对接无需 API Key 的免费公共接口，支持全币种/多语种/多国家可搜索弹窗选择器、自定义节点与参数筛选；仅在主动查询时发起请求，不含任何广告 SDK 或商业追踪。
- **音频播放器（本地音乐 + 电台/播客 + 试听）**：升级为 **Media3 ExoPlayer**（支持 HLS `.m3u8` 与 HTTP/HTTPS 容错），内置 `本地` / `电台` / `播客` / `试听` 四标签页，支持 MediaStore 本地音频扫描（或零权限文档选择器导入）、Radio Browser 全球电台、Podcast RSS 完整单集收听与 iTunes 30 秒试听。
- **Material 3 与自适应布局**：遵循统一配色、排版与圆角规范，支持浅色 / 深色 / Material You 动态取色，适配竖屏、横屏与平板桌面级 NavigationRail。
- **本地持久化存储**：基于 Room 与 DataStore 保存计算历史、提词器台本、待办任务、番茄专注统计、数日子、自定义转盘、比赛局分、小游戏最高纪录、常驻天气城市、RSS 订阅源、小组件透明度与后台同步配置。
- **按需后台、透明动态小组件与系统快捷入口**：提供计时 (`specialUse`) 与语音/音频 (`mediaPlayback`) 前台服务、默认关闭的 WorkManager 省电后台同步、6 款支持透明动态外观（默认「轻雾玻璃 25%」）的 Jetpack Glance 桌面小组件、4 项桌面长按快捷方式以及 2 个系统控制中心快捷磁贴。
- **安全链接与 VPN / Fake-IP 兼容**：网络诊断、HTTP 调试台、SSL 体检、RSS 阅读与短链追踪默认拦截直连内网/回环 IP，并支持「兼容 VPN / Fake-IP 代理模式」放行公网域名解析的 `127.x.x.x`（非 `127.0.0.1`）与 `198.18.0.0/15` 虚拟地址。

---

## 功能清单（共 66 项：46 单机 + 20 联网）

### 一、单机 · 离线模块（46 项 · 零网随时可用）

#### 1. 效率 · efficiency（12 项 · 纯离线）
| 工具 | 说明 |
| --- | --- |
| 数字时钟 | 沉浸式翻页时钟展示 |
| 计算器+ | 带完整计算过程与历史永久保存 |
| 提词器 | 多台本管理、字号/语速调节、镜像模式与全屏提词 |
| 番茄专注 | 专注倒计时、统计记录与提示音 |
| 待办清单 | 本地任务打卡与分类管理 |
| 单位换算 | 七大维度单位精准换算 |
| 进制计算 | 二 / 八 / 十 / 十六进制与位运算 |
| 秒表计时 | 计圈秒表与多路倒计时 |
| 图片压缩 | 本地压缩图片体积并支持清除 EXIF 信息 |
| 长图拼接 | 支持长拼图、宽拼图及 `2×2`、`3×1`、`1×3`、`左1右2`、`上1下2`、`2×3`、`3×2`、`3×3` 等宫格布局，支持长按拖动调序、统一间距与底色设置 |
| 文字卡片 | 生成并分享排版精美的金句图文卡片 |
| 文本助手 | 字数统计、文本清理与格式排版 |

#### 2. 生活 · life（14 项 · 纯离线）
| 工具 | 说明 |
| --- | --- |
| 帮我做决定 | 自定义选项转盘随机决策 |
| 手持弹幕 | 全屏横屏应援灯牌，支持无缝连续滚屏、字体灯效与闪烁 |
| 数日子 | 重要纪念日正数与倒数日提醒 |
| 计分板 | 比赛计时与多局比分记录 |
| 补光灯 | 屏幕色温调节与夜灯模式 |
| 商品比价 | 满减、折扣与多件套装折算单价 |
| 房贷计算 | 等额本息与等额本金月供试算 |
| AA 分账 | 聚餐垫付统计与最少转账方案计算 |
| 水平仪 | 双轴气泡倾角实时校准 |
| 指南针 | 实时方位罗盘度数显示 |
| 分贝仪 | 环境噪音分贝实时监测 |
| 屏幕尺 | 实体直尺刻度与量角器测量 |
| 节拍器 | BPM 测速与强弱拍节奏音效 |
| 正念呼吸 | 4-7-8 助眠呼吸与盒式放松引导 |

#### 3. 小工具 · tools（10 项 · 纯离线）
| 工具 | 说明 |
| --- | --- |
| 计数器 | 多项目计数与本地持久化 |
| 二维码 | 本地生成并导出高清二维码图片 |
| 大写金额 | 人民币财务大写金额转换 |
| 时间计算 | 时分秒间隔统计与加减计算 |
| 日期计算 | 天数差与前后日期推算 |
| 随机密码 | 自定义字符集的随机安全密码生成 |
| 取色板 | RGB 调色与色彩对比度检测 |
| 屏幕检测 | 坏点、灰阶与触控区域检测 |
| 摩斯手电 | 摩斯电码互转与 SOS 闪光灯 |
| 反应测试 | 毫秒级点击反应速度测试 |

#### 4. 小游戏 · games（10 款 · 纯离线）
| 游戏 | 玩法特点 |
| --- | --- |
| 袋鼠酷跑 | 轻触跳跃、下滑俯冲躲避路障与飞鹰，随分数持续加速 |
| 2048 合体 | 全屏手势滑动合成方块冲击高分 |
| 霓虹贪吃蛇 | 滑动手势控向吃果闯高分 |
| 极速打砖块 | 像素砖块阵列、多球分裂技能与多关卡障碍挡板 |
| 飞跃管道 | 轻触振翅穿越管道 |
| 经典扫雷 | 三种难度极速推理排雷，记录最快通关用时 |
| 极速打地鼠 | 30 秒连击打地鼠，躲避炸弹即时结算 |
| 色彩记忆闪 | 随机色块旋律序列，挑战瞬时记忆轮数 |
| 像素俄罗斯 | 全手势平移、旋转与直落消行 |
| 星际战机 | 滑控穿梭躲避弹幕、升级火力与击败敌机波次 |

---

### 二、联网 · 免密钥公共接口模块（20 项 · 4 大分类）

#### 1. 网络与极客 · net（5 项）
| 工具 | 公共数据源 / 能力 |
| --- | --- |
| 网络测速与诊断 | `ipwho.is` / `api.ip.sb` 本机或自定义域名/IP 定位、全节点并发阶段拆解（DNS/TCP/TLS/TTFB）与多档测速 |
| DNS 解析与 WHOIS | Cloudflare DoH / Google DoH 多记录类型（A/AAAA/CNAME/MX/TXT/NS/CAA）与 RDAP 域名注册信息 |
| 短链展开与扫码 | Photo Picker 相册二维码离线解码、自定义跳转上限与 UA 模式的安全重定向追踪、UTM 追踪参数一键清理 |
| HTTP 接口调试台 | 支持 GET/POST/PUT/DELETE/HEAD、自定义请求头、JSON Body、阶段耗时拆解与响应体格式化 |
| SSL 证书与体检 | TLS 协议/加密套件握手验证、X.509 证书链到期倒计时、SAN 域名及 Web 安全响应头检测 |

#### 2. 天气与生活 · life（5 项）
| 工具 | 公共数据源 / 能力 |
| --- | --- |
| 全币种实时汇率 | Open ER (160+ 币种) + Frankfurter (ECB) 7/30/90 天历史走势曲线、全币种自由搜索与离线缓存 |
| 全球天气与空气 | Open-Meteo 全球城市搜索、常驻城市本地收藏、12 小时气温折线图、7 日预报与 EU AQI / PM2.5 |
| 全球节假日与时区 | Nager.Date 100+ 国家/地区年份法定节假日查询 + 全球主要时区实时时钟对照 |
| 食品条码营养查验 | Open Food Facts 公共库、相册条形码解码、Nutri-Score 评级、每 100g 热量糖盐与过敏原提示 |
| 全球国家百科速查 | REST Countries 250+ 国家/地区首都、人口面积、国际电话区号、货币、语言、时区与驾驶习惯 |

#### 3. 阅读与百科 · knowledge（5 项）
| 工具 | 公共数据源 / 能力 |
| --- | --- |
| 词典翻译与百科 | 25+ 语种自由互译与译文/原文语音朗读、DictionaryAPI 真人发音/TTS fallback 与多语维基百科摘要朗读 |
| 每日一言与历史今天 | Hitokoto 全 12 分类语录与维基历史上的今天事件流（均支持一键语音朗读） |
| 图书 ISBN 与文献 | OpenLibrary 图书 + Crossref DOI + arXiv 预印本分类检索、PDF 直达与英文摘要语音朗读 |
| RSS / Atom 订阅阅读 | DataStore 持久化订阅源、安全 XML 解析与中英文文章语音听读 |
| 音频播放器 · 电台与播客 | Radio Browser 全球免费直播电台（收藏持久化）、iTunes/自定义 RSS 完整播客收听与 30 秒曲库试听 |

#### 4. 开源与探索 · explore（5 项）
| 工具 | 公共数据源 / 能力 |
| --- | --- |
| GitHub 开源雷达 | GitHub Public API 仓库关键词/语言/排序检索与最新 Release 版本及产物清单查看 |
| 开源包版本检索 | npm / PyPI / Maven Central 实时最新版本查验 + 集成 OSV.dev 开源漏洞 CVE/GHSA 扫描 |
| 全球实时地震速报 | USGS GeoJSON 地震台网自定义最小震级、时间窗（24h/7d/30d）与地区关键字筛选 |
| Hacker News 科技热榜 | YC 官方 Top/Best/New/Show/Ask 五大榜单、热门评论展开与英文标题/正文朗读 |
| 空间站与航天发射 | WhereTheISSAt 国际空间站实时经纬度 Canvas 轨迹追踪与 SpaceDevs 全球近期发射任务表 |

---

## 技术栈

- **语言**：Kotlin (`2.4.x`)
- **UI 框架**：Jetpack Compose + Material Design 3 + Jetpack Glance (`1.1.1`) 桌面小组件
- **架构模式**：单 Activity + MVVM (`ViewModel` + `StateFlow`) + 本地/网络 Repository
- **后台与系统集成**：`ForegroundService`（`specialUse` 计时与 `mediaPlayback` 语音/音频）、WorkManager (`2.10.0`) 低功耗周期调度、App Shortcuts 与 `TileService` 快捷磁贴
- **导航**：Navigation Compose + `kotlinx.serialization` 类型安全路由
- **本地存储**：Room (`KSP`) + Jetpack DataStore Preferences
- **网络与安全**：OkHttp (`4.10.0`) + `ConnectivityManager.NetworkCallback` + 公网 IP/协议安全拦截器 + XXE 防护 XML 解析
- **语音与图形**：**Media3 ExoPlayer (`1.5.1`)**（含 HLS 支持）+ **CameraX (`1.5.0`)** 实时扫码 + Android `TextToSpeech`（自动优选高质量语音）+ `Compose Canvas` 自定义矢量/图表绘制 + ZXing Core (`3.5.3`) 二维码/条码编解码
- **系统适配**：`minSdk 24`（Android 7.0+） / `targetSdk 36`

---

## 项目结构

```text
.github/workflows/release.yml   # GitHub 标签触发自动编译测试并发布 APK 到 Releases
app/src/main/java/com/example/
├── MainActivity.kt              # 应用入口、4 标签底部导航/侧边导航与路由容器
├── data/
│   ├── PreferencesRepository.kt # DataStore 偏好设置、收藏/高分、汇率缓存、RSS 源与常驻城市
│   └── local/                   # Room 数据库、DAO 与实体定义
├── model/
│   └── ToolModels.kt            # 46 单机 + 20 联网工具目录与 8 大分组定义
├── navigation/                  # 类型安全导航路由定义
├── network/
│   ├── NetworkMonitor.kt        # ConnectivityManager 实时网络状态监听
│   ├── SafeUrlValidator.kt      # URL 协议及公网 IP 安全校验（防内网/回环跳转）
│   ├── OnlineToolkitModels.kt   # 基础在线工具模型、160+ 币种/25+ 语种表与解析器
│   ├── OnlineToolkitRepository.kt # 基础在线公共接口客户端与相册扫码解码
│   ├── OnlineExtraModels.kt     # DNS/RDAP、天气、节假日、图书、GitHub、包管理与地震模型及解析器
│   ├── OnlineExtraRepository.kt # 7 项扩展在线公共接口客户端
│   ├── OnlinePhase2Models.kt    # HTTP/SSL、历史汇率、食品、国家、RSS/arXiv、OSV、音乐、HN 与航天模型/解析器
│   └── OnlinePhase2Repository.kt # 第二阶段扩展与诊断能力公共接口客户端
├── service/
│   ├── ActiveTimerController.kt  # 番茄专注与多路倒计时全局实时状态控制
│   ├── TimerForegroundService.kt # 计时前台服务（pause/resume/stop 通知操作）
│   ├── BackgroundMediaController.kt / MediaPlaybackService.kt # 后台语音与试听媒体服务
│   ├── ToolboxNotificationHelper.kt # 通知渠道与计时/地震/RSS 通知管理
│   └── FillLightTileService.kt / PomodoroTileService.kt # 系统控制中心快捷磁贴
├── ui/
│   ├── components/              # 通用顶部栏、工具行项、游戏街机卡片与徽章绘制
│   ├── screens/
│   │   ├── hub/                 # 单机主页、联网中心、分类详情、常用收藏、我的/设置
│   │   └── tools/               # efficiency / life / quick / games / online 功能实现
│   └── theme/                   # Material 3 色彩、排版与主题配置
├── util/                        # 深度链接(ToolboxLinks)、语音/试听播放器、导出分享与传感器工具类
├── viewmodel/                   # 全局状态管理 ViewModel
├── widget/                      # 6 款 Jetpack Glance 桌面小组件与更新调度器
└── worker/                      # WorkManager 后台低功耗定时同步与预警任务
```

---

## 本地构建与 GitHub Actions 自动发版

### 本地构建与测试
```bash
# 构建 Debug APK
./gradlew assembleDebug

# 运行核心业务逻辑单元测试
./gradlew :app:testDebugUnitTest --tests "com.example.ToolboxLogicTest"

# 构建启用 R8 混淆压缩的 Release 版本
./gradlew :app:minifyReleaseWithR8
```

### 自动编译发布 APK（GitHub Releases）
仓库已配置 `.github/workflows/release.yml`，推送以 `v` 开头的标签即可自动触发测试、编译与发布：
```bash
git tag v0.0.1.rc.01
git push origin v0.0.1.rc.01
```
- 当仓库未配置正式签名 Secrets 时，工作流自动编译测试构建版 APK（名称含 `-debug.apk`）并发布为 Pre-release（针对包含 `rc`/`alpha`/`beta` 的标签）。
- 如需正式签名 Release APK，请在 GitHub Repository Settings → Secrets 中添加 `ANDROID_KEYSTORE_BASE64`（alias 为 `upload`）、`STORE_PASSWORD` 与 `KEY_PASSWORD`。

---

## 权限说明

- **网络权限 (`INTERNET`, `ACCESS_NETWORK_STATE`)**：仅用于「联网」标签页内用户主动触发的公共接口查询，或您在「我的与设置」手动开启的后台定时同步；「单机」标签页内 46 项效率工具与小游戏全程零网络依赖。
- **录音权限 (`RECORD_AUDIO`)**：仅在使用「分贝仪」工具时动态申请，用于实时采集环境音量，不录音也不保存文件。
- **相机权限 (`CAMERA`)**：仅在您于「食品条码营养查验」或「短链展开与扫码」点击「相机扫码」时按需动态申请，用于实时预览并解码条码/二维码，不保存照片或视频。
- **本地音频读取 (`READ_MEDIA_AUDIO` / Android 12 及以下 `READ_EXTERNAL_STORAGE`)**：仅在音频播放器「本地」标签页点击扫描本机音乐时按需申请；也可跳过权限使用系统文档选择器手动挑选音频文件。
- **通知、前台服务与唤醒锁 (`POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`)**：仅在您主动运行番茄专注/倒计时、电台/播客/语音后台播放或手动启用后台预警通知时按需使用，`WAKE_LOCK` 用于防止熄屏后音频流中断，任务结束后自动停止服务释放资源。
- **明文网络安全配置 (`network_security_config.xml`)**：仅作为部分老旧 HTTP 播客 RSS / 电台流的兼容兜底策略，所有接口均优先使用 HTTPS。
- **相册图片选择**：使用 Android 系统原生的 `PickVisualMedia` / `PickMultipleVisualMedia` 选择相册图片，无需申请图片存储权限。
