# LumeNote Range 下载 Worker

Cloudflare Worker `lumenote-download` 从 Pages 源站读取版本化 APK，并为单段 HTTP Range 请求返回规范的 `206 Partial Content`。当前公开版本为 **1.0.24**。

## 关键地址

- 源站：`https://lumenote.pages.dev`
- 产品页：`https://lumenote.haiyne.cn/`
- 下载域名：`https://lumenote-download.haiyne.cn`
- Cloudflare Account ID：通过本机配置或 GitHub Secret `CLOUDFLARE_ACCOUNT_ID` 提供

## 发布

本地发布使用 Cloudflare OAuth，不需要把 Token 写入项目：

```powershell
npx wrangler@4.115.0 login
npx wrangler@4.115.0 deploy
```

每次 App 发布前：

1. 先把正式签名 APK 放到网站的 `downloads/LumeNote-x.y.z.apk`。
2. 更新 `src/index.js` 中的 `CURRENT_APK` 和 `RELEASE_CACHE_BUSTER`。
3. 让产品页和更新清单指向同一个版本化 Worker URL。
4. 先部署 Pages，再部署 Worker。
5. 验证 `HEAD`、完整下载 SHA-256 和 Range `206`。

```powershell
curl.exe -fsSI https://lumenote-download.haiyne.cn/LumeNote-x.y.z.apk
curl.exe -fsS -D - -o NUL -H 'Range: bytes=0-0' https://lumenote-download.haiyne.cn/LumeNote-x.y.z.apk
```

CI 中使用最小权限 `CLOUDFLARE_API_TOKEN` 和 `CLOUDFLARE_ACCOUNT_ID` GitHub Secrets；不要提交真实 Token 或 `.wrangler/`。
