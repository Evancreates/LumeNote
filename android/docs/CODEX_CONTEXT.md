# LumeNote — 最终进度与接手上下文

更新时间：2026-08-01（Asia/Shanghai）

## 一句话状态

Android 1.0.24 已完成正式签名、测试和公网分发；`lumenote-site/index.html` 是已上线的最终产品页；下载 Worker 已提供标准 HTTP Range 断点续传。当前工作重点不是继续改版，而是把源码、发布材料和仓库结构安全固化。

## 三个组成部分

- Android：`android/`
- 产品页与更新清单：`lumenote-site/`
- APK Range Worker：`lumenote-download-worker/`

GitHub 仓库为 <https://github.com/Evancreates/LumeNote>，采用单仓库结构。正式签名材料与本机配置始终保存在仓库外。

## 当前正式发布

- 版本：**1.0.24 / versionCode 26**
- 包名：`com.lumenote.app`
- 产品页：<https://lumenote.haiyne.cn/>
- 更新清单：<https://lumenote.haiyne.cn/updates/latest.json>
- APK：<https://lumenote-download.haiyne.cn/LumeNote-1.0.24.apk>
- APK 大小：`16,350,191` bytes
- APK SHA-256：`B065CB95FD88B5A9DEC595489541B0D0A0511AB8C9CABE429293865EA8FE9CCC`
- 产品页 `index.html` SHA-256：`6A734B0166A64F81B19D09518839C226F81DBF7EF5734676FF4BD99055A4D7B0`

2026-08-01 公网核验结果：线上首页与本地 `index.html` 完全一致，线上清单与本地 `latest.json` 完全一致；APK `HEAD` 返回 `200` 和正确长度，`Range: bytes=0-0` 返回 `206`、`Content-Range` 与 `Accept-Ranges: bytes`。

## Android 已完成范围

- 今日 / 计划 / 我的三入口，记录、洞察、设置、详情和编辑页面。
- 本地 Room 数据与 DataStore 设置；取消可恢复，升级不做破坏性清库。
- 自然语言解析与可编辑确认；重复提醒和完整状态流转。
- 精确闹钟、通知动作、连续催办、前台提醒看门狗、开机与系统事件恢复。
- 简中 / 繁中 / 英文，浅色 / 深色 / 跟随系统，多种提醒声音。
- HTTPS 更新清单、APK 校验、下载与覆盖安装。

## 验证证据

2026-08-01 完整执行：

```powershell
$env:LUMENOTE_SIGNING_PROPERTIES='C:\secure\lumenote-production-signing.properties'
.\gradlew.bat testDebugUnitTest assembleRelease "-PLUMENOTE_SIGNING_PROPERTIES=$env:LUMENOTE_SIGNING_PROPERTIES"
```

- 30 项单元测试通过，0 失败、0 错误。
- 干净构建 `app-release.apk` 与当前正式 APK 大小一致，486 个 ZIP 条目的名称、元数据和内容哈希全部一致。
- 两个整包 SHA-256 不同，差异位于 ZIP 条目之外的 APK v2 签名块；因此只把已发布的 `B065...9CCC` 文件视为 1.0.24 冻结制品，不能用重构建包覆盖。
- 包信息：`versionName 1.0.24`、`versionCode 26`、`minSdk 26`、`targetSdk 36`。
- APK Signature Scheme v2 验证通过。
- 签名证书：`CN=LumeNote, OU=Mobile, O=Haiyne, L=Shenzhen, ST=Guangdong, C=CN`。
- 证书 SHA-256：`E455E42BDA601B6CC9275F422BAE55B87D0B94214B6D0BF9E5999F0DC76EA50D`。

## 发布材料与凭据边界

- 签名属性：通过本机环境变量 `LUMENOTE_SIGNING_PROPERTIES` 指向仓库外文件。
- 正式 Keystore：由签名属性文件引用，必须在仓库外安全备份。
- Cloudflare Account ID：本机配置或 GitHub Secret `CLOUDFLARE_ACCOUNT_ID`。
- Cloudflare Pages 项目：`lumenote`
- Cloudflare Worker：`lumenote-download`

属性文件和 Keystore 当前都存在于仓库外，四个签名字段均已配置。不要在文档、Git、Issue、PR、聊天或部署日志中复制密码。Cloudflare 本地发布优先使用 `wrangler login` 的 OAuth；CI 才创建最小权限 `CLOUDFLARE_API_TOKEN`，并作为 GitHub Secret 保存。

## 不可破坏的约束

- 未经明确确认，不提升版本、不替换 APK、不改 `latest.json`、不部署线上。
- 所有覆盖安装版本必须沿用现有正式 Keystore；丢失它就无法给已安装用户提供可覆盖升级。
- `versionCode` 必须递增；同一版本文件名一旦公开，不得用不同二进制覆盖。
- 即使源码和条目内容不变，重新签名也可能改变整包 SHA-256；任何新构建都必须先提升版本。
- APK 下载保持走 `lumenote-download.haiyne.cn`；Pages 作为 Worker 源站，不作为面向用户的 Range 下载地址。
- 先部署 Pages，再部署 Worker，最后从公网核对清单、完整 SHA-256 与 `206`。
- 不提交 debug APK、签名文件、密码、Token、构建目录、Wrangler 状态、模拟器数据库或临时截图/XML。

## 仍需后续完成

- 多品牌真机的提醒可靠性矩阵尚未系统完成，尤其是电池优化、后台限制、重启和权限撤销场景。
- GitHub 源码、Release 与 Cloudflare 线上版本需要在每次发布后保持版本与 SHA-256 一致。
