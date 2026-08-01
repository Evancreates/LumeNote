# LumeNote Range 下载 Worker

Cloudflare Worker `lumenote-download` 从 Pages 源站读取版本化 APK，并为单段 HTTP Range 请求返回规范的 `206 Partial Content`。当前公开版本为 **1.0.25**。

Worker 同时把有效下载开始写入 D1，并接收 Android Release 包每 24 小时最多一次的匿名安装心跳。数据只包含随机安装 UUID、版本和时间戳；不保存 IP、硬件标识、账号或笔记内容。统计失败不会中断 APK 下载。

## 关键地址

- 源站：`https://lumenote.pages.dev`
- 产品页：`https://lumenote.haiyne.cn/`
- 下载域名：`https://lumenote-download.haiyne.cn`
- D1 数据库：`lumenote-analytics`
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
3. 产品页始终使用稳定的 `LumeNote.apk`；更新清单继续指向不可变版本化 URL。
4. 先部署 Pages，再部署 Worker。
5. 验证 `HEAD`、完整下载 SHA-256 和 Range `206`。

```powershell
curl.exe -fsSI https://lumenote-download.haiyne.cn/LumeNote-x.y.z.apk
curl.exe -fsS -D - -o NUL -H 'Range: bytes=0-0' https://lumenote-download.haiyne.cn/LumeNote-x.y.z.apk
```

CI 中使用最小权限 `CLOUDFLARE_API_TOKEN` 和 `CLOUDFLARE_ACCOUNT_ID` GitHub Secrets；不要提交真实 Token 或 `.wrangler/`。

## 查看统计

在 Cloudflare Dashboard 打开 `D1` → `lumenote-analytics` → `Console`，运行 `analytics/summary.sql`。也可在已登录 Wrangler 的设备执行：

```powershell
npx wrangler@4.115.0 d1 execute lumenote-analytics --remote --command "SELECT 'downloads' metric, COUNT(*) value FROM download_events UNION ALL SELECT 'installs', COUNT(*) FROM app_installs UNION ALL SELECT 'active_30d', COUNT(*) FROM app_installs WHERE last_seen_ms >= unixepoch('now', '-30 days') * 1000"
```

下载统计口径是完整 GET 或从 byte 0 开始的有效 Range 请求；`bytes=0-0` 验收探针和续传片段不计数。安装数是首次成功心跳的随机安装 UUID 数；30 日活跃数按 `last_seen_ms` 计算，不能实时识别离线卸载。
