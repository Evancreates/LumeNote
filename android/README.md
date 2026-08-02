# LumeNote Android / 荧光笔记

LumeNote 是一款本地优先的智能提醒工具。当前 Android 正式版为 **1.0.27 / versionCode 29**，包名为 `com.lumenote.app`，支持 Android 8.0（API 26）及以上系统。

## 当前成果

- 三个顶层入口：今日、计划、我的；记录和设置作为二级页面。
- 中文/英文自然语言提醒解析、可编辑确认、新建、编辑、改期、完成、稍后提醒、停止、取消和恢复。
- 每日、每周、每两周、每月、工作日、周末和每年重复。
- Room 本地数据、DataStore 设置持久化；升级不使用破坏性数据库回退。
- 精确闹钟、通知动作、连续催办、开机/升级/时间与时区变化后的计划恢复。
- 简体中文、繁体中文和英文；系统/浅色/深色主题；多种应用内与系统提醒声音。
- 应用内 HTTPS 更新检查、前后台新版本通知、版本化 APK 下载和覆盖安装。
- 后台匿名安装心跳：随机应用实例 UUID、版本和最近活跃时间，每 24 小时最多一次；不读取用户内容或硬件标识。
- 正式产品页：<https://lumenote.haiyne.cn/>。

## 技术基线

- Kotlin 2.3.21
- Jetpack Compose（Compose BOM 2026.06.00）
- Android Gradle Plugin 8.13.2 / Gradle 8.13
- `minSdk 26` / `targetSdk 36` / `compileSdk 36`
- Room 2.8.4 / DataStore 1.2.1
- JDK 17

## 已验证基线

2026-08-02 在 Windows 上执行 `clean testDebugUnitTest lintDebug assembleRelease`：

- 40 项单元测试通过，0 失败、0 错误；Android Lint 0 错误；Worker 4 项测试通过。
- 正式包为 `com.lumenote.app / 1.0.27 / versionCode 29`，APK Signature Scheme v2 验证通过。
- APK SHA-256：`9F94652474456EC086246DDA4F1136C0954C981EDB46CF92C87C8A9AA826ECC0`。
- 签名证书 SHA-256：`E455E42BDA601B6CC9275F422BAE55B87D0B94214B6D0BF9E5999F0DC76EA50D`（RSA 4096-bit）。

## 构建

安装 Android SDK Platform 36、Build Tools 36.0.0，并让 Gradle 使用 JDK 17。

```powershell
$env:JAVA_HOME='C:\path\to\jdk-17'
.\gradlew.bat testDebugUnitTest assembleDebug
```

正式构建必须通过仓库外的签名属性文件：

```powershell
$env:LUMENOTE_SIGNING_PROPERTIES='C:\Users\47547\Documents\LumeNote Signing\lumenote-production-signing.properties'
.\gradlew.bat testDebugUnitTest assembleRelease "-PLUMENOTE_SIGNING_PROPERTIES=$env:LUMENOTE_SIGNING_PROPERTIES"
```

不要把 `.properties`、`.keystore`、密码、Cloudflare Token 或 GitHub Token 放进仓库。1.0.27 发布后不得重构建覆盖；下一次构建必须先提升 `versionCode` 和 `versionName`。

## 代码结构

```text
app/src/main/java/com/lumenote/app/
├── core/model/       # 跨平台数据模型
├── core/parser/      # 自然语言解析
├── core/time/        # 重复规则与时间计算
├── data/local/       # Room 数据库与 DAO
├── data/preferences/ # DataStore 设置
├── analytics/        # 匿名安装实例与每日活跃心跳
├── reminder/         # 闹钟、通知、接收器和恢复
├── update/           # 更新检查与 APK 安装
└── ui/               # Compose 页面、组件、主题和 ViewModel

reference/            # iOS 行为参考、产品规格和保留截图
assets/               # App 图标、Logo 和声音母版
```

## 文档入口

- `docs/CODEX_CONTEXT.md`：当前项目全景、线上状态和接手约束。
- `docs/UPDATE_DISTRIBUTION.md`：从版本提升到公网验收的完整发布流程。
- `docs/ARCHITECTURE.md`：代码边界与数据保证。
- `docs/PRODUCT_MVP.md`：产品范围与非目标。
- `docs/IOS_PORT_MATRIX.md`：iOS 到 Android 的行为映射。

## 后续重点

- 在多个品牌真机上回归精确闹钟、通知、重启恢复、电池优化和权限变更。
- 为 Room 后续 schema 变化补充显式 migration 与 migration test。
- 若进入应用商店，补齐 AAB、隐私政策、商店图文和发布轨道；直装 APK 链路继续保留。
