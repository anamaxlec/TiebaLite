# TiebaLite

基于 [0ranko0P/TiebaLite](https://github.com/0ranko0P/TiebaLite) 重设计的轻量化 Android 百度贴吧客户端，采用 Material 3 Expressive 视觉语言与原生 120Hz 动效。

> 本软件及源码仅供学习交流使用，未获任何上游项目或百度官方背书，严禁用于商业用途。

## 核心特性

- **常驻浮动导航与底部搜索条**：四格无描边浮动底栏（首页 / 贴吧 / 消息 / 我）搭配右侧独立纯圆搜索 FAB 与跟手回溯的底部搜索条，支持滚动隐藏或固定底栏，并在无手势小白条设备上提供底部保底抬升。
- **多吧聚合首页与贴吧页**：首页内置「聚合 / 关注 / 热榜」三栏，顶部提供流式置顶常逛贴吧药丸，支持多吧并发拉取与穿插防霸屏排序；「贴吧」页汇总最近逛的吧与全部关注贴吧。
- **高密度卡片与双岛胶囊操作栏**：采用 Flare 风格高信息密度卡片并提供「正文全宽显示」布局开关；吧内页、帖子页与楼中楼统一双岛灵动胶囊底栏，集成楼层滚轮、看楼主展开胶囊、180° 翻转排序、收藏微特效、90° 旋转返回/回顶智能 FAB 以及嵌入式「继续 xL」阅读进度跳转。
- **120Hz 原位看图与预测性返回**：同窗口 `PhotoViewerOverlay` 支持按精确 `boundsInWindow` 裁切原位放大展开与收起、跟手下拉退回、双指缩放与全天候深色半透 HUD；全站采用横向 Shared Axis X 转场并适配 Android 14–16 预测性返回手势。
- **纯粹个人页与默认防风控策略**：重绘为纯净 Material 3 Expressive 个人页；默认隐藏点赞与回帖入口以降低风控风险，可在引导页或「使用习惯」设置中自行开启。
- **轻量与 R8 裁剪优化**：已移除全部 Lottie 动画资源与实时 Haze 模糊开销，支持 R8 代码混淆与资源压缩构建（`./gradlew :app:assembleSideload`，APK 约 8.7 MB）。

## 安装与共存说明

- **下载安装**：前往本仓库 [Releases](https://github.com/anamaxlec/TiebaLite/releases) 下载最新版本 APK。
- **包名与桌面名**：包名为 `io.github.anamaxlec.tiebalitem3e`，桌面显示名为 `贴吧 Lite`。
- **共存安装**：已对 `FileProvider`、`androidx-startup` 与快捷方式 Action 解耦，可与官方百度贴吧及上游/其他分支版本的 TiebaLite 共存安装，各自独立保存登录状态与数据。

## 本地构建与测试

环境要求：JDK 21、Android SDK（版本定义见 `gradle/sdks.versions.toml`）。

```shell
git clone https://github.com/anamaxlec/TiebaLite.git
cd TiebaLite

# 构建 Debug APK
./gradlew :app:assembleDebug

# 构建 R8 裁剪后的可侧载 APK（约 8.7 MB）
./gradlew :app:assembleSideload

# 运行单元测试
./gradlew :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :core:ui:testDebugUnitTest :app:testDebugUnitTest
```

产物路径：
- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- Sideload：`app/build/outputs/apk/sideload/app-sideload.apk`

如需构建签名版 Release APK，请先参考 `signing.properties.example` 创建 `signing.properties`，再执行 `./gradlew :app:assembleRelease`。

## 开源协议与致谢

本项目沿用根目录 [LICENSE](LICENSE) 中的 **GNU General Public License v3.0 (GPL-3.0)** 开源协议，未对原协议作出变更。

诚挚致谢以下开源项目与作者：
- [0ranko0P/TiebaLite](https://github.com/0ranko0P/TiebaLite) 以及早期 TiebaLite 社区作者（`huanchengfly` 等）提供的 Material 3 / Navigation 3 模块化客户端底座。
- [Starry-OvO/aiotieba](https://github.com/Starry-OvO/aiotieba) — Asynchronous I/O Client for Baidu Tieba。
- [n0099/tbclient.protobuf](https://github.com/n0099/tbclient.protobuf) — 百度贴吧客户端 Protocol Buffers 定义合集。
