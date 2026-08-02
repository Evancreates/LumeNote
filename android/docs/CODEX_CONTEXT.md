# LumeNote — 最终进度与接手上下文

更新时间：2026-08-02（Asia/Shanghai）

## 一句话状态

Android 1.0.28 已完成正式签名、测试与线上发布；本版按“准点、息屏弹出、声音和震动”核心能力重构首次安装及创建提醒后的权限检查，并精简厂商后台设置步骤。`lumenote-site/index.html` 保持最终产品设计且不显示固定版本号；下载 Worker 提供标准 HTTP Range 断点续传，并通过 D1 记录匿名下载、安装激活和最近活跃数据。

## 三个组成部分

- Android：`android/`
- 产品页与更新清单：`lumenote-site/`
- APK Range Worker：`lumenote-download-worker/`

GitHub 仓库为 <https://github.com/Evancreates/LumeNote>，采用单仓库结构。正式签名材料与本机配置始终保存在仓库外。

## 当前正式发布

- 版本：**1.0.28 / versionCode 30**
- 包名：`com.lumenote.app`
- 产品页：<https://lumenote.haiyne.cn/>
- 更新清单：<https://lumenote.haiyne.cn/updates/latest.json>
- 页面稳定下载：<https://lumenote-download.haiyne.cn/LumeNote.apk>
- APK：<https://lumenote-download.haiyne.cn/LumeNote-1.0.28.apk>
- APK 大小：`16,370,731` bytes
- APK SHA-256：`45E995A6EA7D385DBE06F5918E291A0DDBED173B19C0A89FCB16FF54F6886FAA`
- 产品页 `index.html` SHA-256：`680195FBA808242DA2C795DC1C9D1B2CCC3B49DC24A2F49DB37A7AE5108E50DB`

2026-08-02 公网核验结果：线上清单为 1.0.28 且只使用概括性更新文案；版本化 APK `HEAD` 返回 `200` 和正确长度，`Range: bytes=0-0` 返回 `206`、`Content-Range` 与 `Accept-Ranges: bytes`；版本化地址与稳定地址完整下载 SHA-256 均与本地正式包一致。

## Android 已完成范围

- 今日 / 计划 / 我的三入口，记录、洞察、设置、详情和编辑页面。
- 本地 Room 数据与 DataStore 设置；取消可恢复，升级不做破坏性清库。
- 自然语言解析与可编辑确认；重复提醒和完整状态流转。
- 精确闹钟、通知动作、连续催办、前台提醒看门狗、开机与系统事件恢复。
- 华为、荣耀、小米/REDMI/POCO、vivo/iQOO、OPPO/一加/realme 和魅族的后台保护识别，以及通知类别、精确闹钟、锁屏全屏的首次安装最短授权与创建提醒后按需复查；三星和标准 Android 不增加多余后台设置步骤。
- 简中 / 繁中 / 英文，浅色 / 深色 / 跟随系统，多种提醒声音。
- HTTPS 更新清单、前台恢复检查、持久化后台检查、重复弹窗策略、APK 校验、下载与覆盖安装。
- 后台匿名安装实例与每日活跃心跳；不收集笔记内容、账号、IP 或硬件标识。

## 验证证据

2026-08-02 完整执行：

```powershell
$env:LUMENOTE_SIGNING_PROPERTIES='C:\Users\47547\Documents\LumeNote Signing\lumenote-production-signing.properties'
.\gradlew.bat clean testDebugUnitTest lintDebug assembleRelease "-PLUMENOTE_SIGNING_PROPERTIES=$env:LUMENOTE_SIGNING_PROPERTIES"
```

- Android 46 项单元测试通过，0 失败、0 错误；Android Lint 0 错误；Worker 4 项测试通过。
- 包信息：`versionName 1.0.28`、`versionCode 30`、`minSdk 26`、`targetSdk 36`。
- APK Signature Scheme v2 验证通过。
- 签名证书：`CN=LumeNote, OU=Mobile, O=Haiyne, L=Shenzhen, ST=Guangdong, C=CN`。
- 证书 SHA-256：`E455E42BDA601B6CC9275F422BAE55B87D0B94214B6D0BF9E5999F0DC76EA50D`。

## 发布材料与凭据边界

- 签名属性：通过本机环境变量 `LUMENOTE_SIGNING_PROPERTIES` 指向仓库外文件。
- 正式 Keystore：由签名属性文件引用，必须在仓库外安全备份。
- Cloudflare Account ID：本机配置或 GitHub Secret `CLOUDFLARE_ACCOUNT_ID`。
- Cloudflare Pages 项目：`lumenote`
- Cloudflare Worker：`lumenote-download`
- Cloudflare D1：`lumenote-analytics`（亚太区域）

属性文件和 Keystore 当前都存在于仓库外，四个签名字段均已配置。不要在文档、Git、Issue、PR、聊天或部署日志中复制密码。Cloudflare 本地发布优先使用 `wrangler login` 的 OAuth；CI 才创建最小权限 `CLOUDFLARE_API_TOKEN`，并作为 GitHub Secret 保存。

## 不可破坏的约束

- 未经明确确认，不提升版本、不替换 APK、不改 `latest.json`、不部署线上。
- 所有覆盖安装版本必须沿用现有正式 Keystore；丢失它就无法给已安装用户提供可覆盖升级。
- `versionCode` 必须递增；同一版本文件名一旦公开，不得用不同二进制覆盖。
- 除非用户明确要求，对外更新说明只使用“修复部分已知问题、优化部分功能、提升稳定性和使用体验”等概括性文案，不公开技术细节。
- 即使源码和条目内容不变，重新签名也可能改变整包 SHA-256；任何新构建都必须先提升版本。
- APK 下载保持走 `lumenote-download.haiyne.cn`；Pages 作为 Worker 源站，不作为面向用户的 Range 下载地址。
- 先部署 Pages，再部署 Worker，最后从公网核对清单、完整 SHA-256 与 `206`。
- 不提交 debug APK、签名文件、密码、Token、构建目录、Wrangler 状态、模拟器数据库或临时截图/XML。
- 匿名统计只保存随机安装 UUID、应用版本和时间戳；下载统计忽略 `bytes=0-0` 探针与非零起点续传片段。

## 仍需后续完成

- 多品牌代码适配已完成，仍需按 `docs/REMINDER_RELIABILITY.md` 在不同固件真机上持续回归，尤其是厂商升级后的私有设置页变化。
- GitHub 源码、Release 与 Cloudflare 线上版本需要在每次发布后保持版本与 SHA-256 一致。
