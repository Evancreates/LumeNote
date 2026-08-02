# LumeNote 产品页与下载站

这是 <https://lumenote.haiyne.cn/> 的静态产品页。当前正式版为 **1.0.27 / versionCode 29**。

## 最终设计状态

`index.html` 是 2026-08-01 确认的最终产品页，主视觉、计划、记录/洞察、安装指引和 CTA 已完整落地。公网首页与本地文件 SHA-256 完全一致：

```text
680195FBA808242DA2C795DC1C9D1B2CCC3B49DC24A2F49DB37A7AE5108E50DB
```

页面无需构建工具；HTML、CSS、图片和下载文件直接由 Cloudflare Pages 项目 `lumenote` 托管。

## 分发结构

- 产品页与更新清单：Cloudflare Pages `lumenote`
- 页面稳定下载地址：`https://lumenote-download.haiyne.cn/LumeNote.apk`
- 当前不可变安装包：`https://lumenote-download.haiyne.cn/LumeNote-1.0.27.apk`
- Range Worker：相邻目录 `../lumenote-download-worker`
- 当前 APK SHA-256：`9F94652474456EC086246DDA4F1136C0954C981EDB46CF92C87C8A9AA826ECC0`

Worker 负责标准 `206 Partial Content`，支持浏览器断点续传。不要把面向用户的 APK 链接改回 Pages 目录或 GitHub Releases。

## 发布规则

1. 未经明确确认，不提升版本、不改更新清单、不替换 APK、不部署线上。
2. 先构建并签名 Release APK，验证包名、versionCode、签名证书和 SHA-256。
3. 保留版本化 APK；`index.html` 始终使用 `LumeNote.apk` 稳定地址，只更新 `updates/latest.json`、稳定别名和 Worker 的 `CURRENT_APK`。
4. 先部署 Pages，再部署 Worker；最后从公网验证完整 SHA-256 和 Range `206`。

Pages 部署命令：

```powershell
npx wrangler@4.115.0 pages deploy . --project-name lumenote --branch main
```

不要提交签名文件、密码、Token、debug APK、`.wrangler/` 或部署日志。完整流程见 Android 工程的 `docs/UPDATE_DISTRIBUTION.md`。
