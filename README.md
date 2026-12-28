# TiebaLite

轻量化 Android 贴吧第三方客户端，基于 [0ranko0P/TiebaLite](https://github.com/0ranko0P/TiebaLite) 按 Material 3 Expressive 风格重设计。

> 仅供学习交流，严禁用于商业用途。

## 特点

- **全新浮动交互**：底部四格浮动导航 + 独立圆形搜索钮，吧页/帖子页双岛胶囊操作栏，支持底栏滚动隐藏与正文全宽切换
- **多吧聚合首页**：顶部常逛贴吧置顶，首页聚合浏览多个贴吧的最新帖子
- **更顺手的动效与看图**：点图原位缩放展开与下拉关闭，适配 Android 预测性返回手势
- **动态图标与防风控**：默认跟随系统壁纸动态取色图标；默认隐藏点赞与回帖入口，可在设置中自行开启
- **轻量可共存**：APK 约 8.2 MB，独立包名，可与官方贴吧及其他分支共存安装

## 下载安装

前往 [Releases](https://github.com/anamaxlec/TiebaLite/releases) 下载最新 APK 安装即可。

## 本地构建

需要 JDK 21 与 Android SDK：

```shell
./gradlew :app:assembleDebug     # 调试版
./gradlew :app:assembleSideload  # 精简侧载版
./gradlew :app:assembleRelease   # 正式签名版（需先配置 signing.properties）
```

## 开源协议与致谢

沿用原项目 **GNU GPL v3.0** 协议（详见 [LICENSE](LICENSE)）。

感谢 [0ranko0P/TiebaLite](https://github.com/0ranko0P/TiebaLite)、早期 TiebaLite 社区作者、[aiotieba](https://github.com/Starry-OvO/aiotieba) 与 [tbclient.protobuf](https://github.com/n0099/tbclient.protobuf)。
