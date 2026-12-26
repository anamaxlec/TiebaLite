# TiebaLite-M3E

[上游项目 (0ranko0P/TiebaLite)](https://github.com/0ranko0P/TiebaLite) · [M3E 设计系统契约](M3E_DESIGN_SYSTEM.md)

TiebaLite-M3E 是基于 [0ranko0P/TiebaLite](https://github.com/0ranko0P/TiebaLite) 独立维护的 **Material 3 Expressive（M3E）浮动底栏版本**，保留上游全部贴吧协议、账号管理与平板/折叠屏自适应能力，对全站页面、浮动导航、内页操作条、设置分组、弹窗与动效进行了系统重绘。

- **独立共存包名**：`io.github.anamaxlec.tiebalitem3e`（应用名 `贴吧 Lite M3E`），已对 `FileProvider`、`androidx-startup` 与快捷方式 Action 全面解耦，可与上游 TiebaLite 及官方客户端完全共存安装，各自独立保存登录状态与数据。
- **M3E 浮动胶囊导航岛**：手机/紧凑屏默认启用 `M3EFloatingNavDock`（高对比 tonal 浮动胶囊 + 弹簧选中指示器 + 随 Tab 切换的分离式上下文 FAB + 滚动沉降收起与 edge-to-edge 底部安全留白）；平板与折叠屏保留并适配 `WideNavigationRail` 双栏布局。
- **全站 Material 3 Expressive 统一重绘**：
  - 优先支持 Android 12+ Material You 壁纸动态取色，明暗与纯黑 AMOLED 模式均维持清晰 `surfaceContainer*` 表面阶梯层级，去除了旧式细分割线堆砌。
  - 全局默认启用 `MotionScheme.expressive()` 弹簧动效（尊重「减弱动态效果」开关）与统一大圆角体系（分组卡片 `22dp / 4dp` 衔接、媒体预览 `16dp`、弹窗/抽屉 `28dp`、浮动条/标签全胶囊）。
  - 吧页与帖子页采用内页浮动操作栏 `M3EFloatingActionToolbar` + 分离式主动作 FAB（发帖/回帖），设置/个人/历史/收藏/搜索/登录/欢迎页及全部弹窗均统一至 Android 16 M3E 分组圆角风格。

> 本软件及源码仅供学习交流使用，未经上游项目背书，严禁用于商业用途。

---

## 构建

环境要求：JDK 17+、Android SDK（见 `gradle/sdks.versions.toml`）。

1. 克隆仓库并切换到开发分支：
```shell
git clone https://github.com/anamaxlec/TiebaLite-M3E.git
cd TiebaLite-M3E
```

2. 构建 Debug APK：
```shell
./gradlew :app:assembleDebug
```
产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

3. 配置签名并构建 Release APK（可选）：
复制 `signing.properties.example` 为 `signing.properties` 并填写密钥库配置，然后运行：
```shell
./gradlew :app:assembleRelease
```

4. 运行单元测试：
```shell
./gradlew :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :core:ui:testDebugUnitTest :app:testDebugUnitTest
```

---

## 致谢与上游链接

- [0ranko0P/TiebaLite](https://github.com/0ranko0P/TiebaLite) — 上游 Material 3 / Navigation 3 模块化底座
- [Starry-OvO/aiotieba](https://github.com/Starry-OvO/aiotieba) — Asynchronous I/O Client for Baidu Tieba
- [n0099/tbclient.protobuf](https://github.com/n0099/tbclient.protobuf) — 百度贴吧客户端 Protocol Buffers 定义文件合集
