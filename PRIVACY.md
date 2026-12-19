# 隐私说明与权限清单 · 轻巧工具箱（LightToolbox）

生效日期：2026-12-18  
适用版本：`v0.0.1.rc.02` 及后续版本（包名 `com.linshidehao.toolbox`）

## 1. 核心承诺

- **无需注册登录**：本应用不提供账号系统，不收集姓名、手机号、邮箱、设备广告 ID 或精确位置。
- **零广告零追踪**：不集成任何广告 SDK、崩溃上报 SDK 或商业行为分析 SDK。
- **离线优先**：所有单机工具（46 项）在无网络环境下可独立运行，不产生任何网络请求。

## 2. 本地数据存储

以下数据仅保存在您的设备私有沙盒目录中（Room 数据库与 DataStore Preferences）：

- 计算历史、自定义决定转盘、提词器台本、重要日子、计数器、比赛局分、番茄专注记录、待办清单；
- 小游戏最高分纪录、收藏与排序、最近使用记录、主题与触感偏好、小组件透明度配置；
- 汇率缓存、常驻天气城市、RSS 订阅源、电台收藏/播客订阅、Hacker News 收藏与已读 ID；
- 后台定时同步配置（默认关闭）。

您可以在「设置 → 数据管理 → 重置本地数据」中随时一键清空本地工具数据，或通过卸载应用彻底删除所有本机数据。

## 3. 联网请求与第三方公共接口

仅当您主动打开「联网」页工具并发起查询，或手动开启「设置 → 后台同步」后，应用才会直接向对应的免密钥公共接口发送请求（不经过任何开发者自建中转服务器）：

- 网络诊断与解析：`ipwho.is`、`api.ip.sb`、Cloudflare/Google DoH、RDAP；
- 天气与生活：`Open ER`、`Frankfurter`、`Open-Meteo`、`Nager.Date`、`Open Food Facts`、`REST Countries`；
- 阅读与百科：`MyMemory / LibreTranslate`、`Wikipedia`、`Hitokoto`、`OpenLibrary`、`Crossref`、`arXiv`、`Radio Browser`、`iTunes`；
- 开源与探索：`GitHub Public API`、`npm / PyPI / Maven Central`、`OSV.dev`、`USGS GeoJSON`、`Hacker News`、`WhereTheISSAt`、`SpaceDevs`。

各公共服务的隐私政策由对应服务提供方独立负责。

## 4. Android 权限清单

| 权限 | 使用场景 | 申请方式 |
| --- | --- | --- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | 联网工具按需查询与网络状态检测 | 安装时授予（单机模块不联网） |
| `CAMERA` | 食品条码查验、短链二维码实时扫码 | 点击「相机扫码」时动态申请 |
| `RECORD_AUDIO` | 分贝仪实时环境音量采集（不录音保存） | 打开分贝仪时动态申请 |
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (<= Android 12) | 音频播放器扫描本地音乐（也可使用免权限文档选择器） | 点击扫描本机音乐时动态申请 |
| `POST_NOTIFICATIONS` | 计时完成提醒、后台预警通知（Android 13+） | 开启提醒或后台同步时动态申请 |
| `FOREGROUND_SERVICE` / `SPECIAL_USE` / `MEDIA_PLAYBACK` / `WAKE_LOCK` | 主动启动专注计时、倒计时或熄屏音频播放 | 仅任务运行期间启动，结束自动停止 |

图片选择采用 Android 系统原生 Photo Picker（`PickVisualMedia`），无需申请相册存储权限。

## 5. 网络安全与代理兼容

- 默认拦截对 `127.0.0.1`、`localhost` 及私有局域网 IP 的直接请求；
- 「VPN / Fake-IP 兼容模式」仅放行通过域名解析得到的虚拟代理地址；
- RSS/Atom XML 解析已禁用外部实体，防范 XXE 注入风险。

## 6. 联系与更新

如对隐私或权限有疑问，请在 [GitHub Issues](https://github.com/linshidehao/LightToolbox/issues) 中反馈。
