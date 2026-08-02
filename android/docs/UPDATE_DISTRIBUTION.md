# Android 直装更新与官网发布

当前正式版为 **1.0.27 / versionCode 29**。本流程同时覆盖 Android、产品页、更新清单、匿名统计和 Range Worker；任一环节未验证，都不算发布完成。

## 更新文案固定规则

除非用户明确要求公开具体改动，所有对用户展示的更新说明只使用概括性表述，不列出功能、权限、厂商适配、技术实现或问题细节。默认文案为：

```text
修复部分已知问题，优化部分功能，提升版本稳定性和使用体验。
```

`latest.json`、GitHub Release、应用内更新提示及其他公开渠道必须使用同一类模糊文案；发布文档和内部代码注释仍可保留必要的技术细节。

## 凭据准备

本机正式签名材料位于仓库外：

```text
C:\Users\47547\Documents\LumeNote Signing\lumenote-production-signing.properties
C:\Users\47547\Documents\LumeNote Signing\lumenote-production-release.keystore
```

Cloudflare 本地发布使用 Wrangler OAuth：

```powershell
npx wrangler@4.115.0 login
```

CI 发布才需要以下 GitHub Secrets：

- `CLOUDFLARE_API_TOKEN`：在 Cloudflare 创建最小权限、可发布 Pages 与 Worker 的 Token。
- `CLOUDFLARE_ACCOUNT_ID`：Cloudflare Account ID。
- Android 签名材料不建议直接作为多行明文 Secret；如需 CI 签名，应将 Keystore 以 base64 Secret 保存，并把密码拆分为受保护 Secrets。

任何真实密码、Keystore、OAuth Token、API Token 都不得提交到 Git。

## 1. 确认版本范围

发布前明确新的 `versionName`、严格递增的 `versionCode`、更新说明和上线时间。修改：

```text
app/build.gradle.kts
```

同时确认数据库 schema 是否变化；如有变化，必须提交导出的 Room schema、显式 migration 和 migration test。

不要为已公开版本重新构建并覆盖同名 APK。APK v2 签名块可能让内容等价的重构建包产生不同整包 SHA-256；所有新构建都必须使用新的版本名和 `versionCode`。

## 2. 测试并正式签名

```powershell
$env:JAVA_HOME='C:\path\to\jdk-17'
$env:LUMENOTE_SIGNING_PROPERTIES='C:\Users\47547\Documents\LumeNote Signing\lumenote-production-signing.properties'
.\gradlew.bat clean testDebugUnitTest assembleRelease "-PLUMENOTE_SIGNING_PROPERTIES=$env:LUMENOTE_SIGNING_PROPERTIES"
```

输出：

```text
app\build\outputs\apk\release\app-release.apk
```

发布前验证包名、版本、签名和 SHA-256；证书 SHA-256 必须保持：

```text
E455E42BDA601B6CC9275F422BAE55B87D0B94214B6D0BF9E5999F0DC76EA50D
```

## 3. 更新分发文件

将正式包复制为以下两个文件：

```text
lumenote-site/downloads/LumeNote-x.y.z.apk
lumenote-site/downloads/LumeNote.apk
```

然后保持下面三处的版本、URL 和 SHA-256 完全一致：

```text
lumenote-site/updates/latest.json
lumenote-download-worker/src/index.js
lumenote-site/README.md
```

产品页 `index.html` 只使用稳定地址 `https://lumenote-download.haiyne.cn/LumeNote.apk`，页面不显示版本号，后续发布无需修改可见文案。

不要发布 `app-debug.apk`，不要在相同版本化文件名下覆盖不同二进制。

## 4. 先部署 Pages

```powershell
Set-Location '.\lumenote-site'
npx wrangler@4.115.0 pages deploy . --project-name lumenote --branch main
```

## 5. 再部署 Worker

```powershell
Set-Location '..\lumenote-download-worker'
npx wrangler@4.115.0 deploy
```

Worker 把版本化 APK 视为不可变资源，并为单段 Range 请求返回 `206 Partial Content`。

## 6. 公网验收

```powershell
curl.exe -fsSL https://lumenote.haiyne.cn/updates/latest.json
curl.exe -fsSI https://lumenote-download.haiyne.cn/LumeNote-x.y.z.apk
curl.exe -fsS -D - -o NUL -H 'Range: bytes=0-0' https://lumenote-download.haiyne.cn/LumeNote-x.y.z.apk
curl.exe -fsSL -o LumeNote-public.apk https://lumenote-download.haiyne.cn/LumeNote-x.y.z.apk
Get-FileHash -Algorithm SHA256 .\LumeNote-public.apk
```

验收必须同时满足：

- 首页显示正确版本并指向版本化 Worker URL。
- `latest.json` 的版本、URL、SHA-256 和更新说明正确。
- `HEAD` 为 `200`，长度与本地 APK 一致。
- Range 请求为 `206`，并含 `Content-Range` 与 `Accept-Ranges: bytes`。
- 公网完整下载的 SHA-256 与本地正式包一致。

若任何一项失败，停止向用户宣布新版本；修复 Pages/Worker 后重复完整验收。
