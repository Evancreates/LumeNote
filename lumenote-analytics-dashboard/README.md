# LumeNote Private Analytics Dashboard

独立 Cloudflare Worker，只读取 `lumenote-analytics` D1 中的聚合指标并渲染私密统计页。页面包含累计/24 小时/30 日下载、安装激活、活跃设备和各版本分布，不返回任何安装 UUID 明细。

安全措施：

- 私密自定义域名不写入公开仓库；
- `Cache-Control: private, no-store`；
- `X-Robots-Tag` 与 `robots.txt` 禁止搜索引擎收录；
- CSP 禁止脚本、外部资源、表单与 iframe；
- 页面不设置 Cookie，不发送第三方请求；
- 只有聚合数字，不提供设备级数据接口。

`wrangler.example.jsonc` 只作为结构模板。实际配置必须保存在仓库外，替换 D1 ID 和私密域名后部署：

```powershell
npx wrangler@4.115.0 deploy --config 'C:\secure\lumenote-analytics-dashboard-wrangler.jsonc'
```

私密子域名本质上是隐藏入口，不等同于账号认证。如果链接泄露，应在 Cloudflare 中删除旧 Custom Domain，生成新前缀并重新部署。
