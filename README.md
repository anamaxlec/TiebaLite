<div align="center">
  <img src="docs/screenshots/app-icon.png" width="96" height="96" alt="TiebaLite Icon" />
  <h1>TiebaLite</h1>
  <p>轻量化 Android 贴吧第三方客户端 · 基于 <a href="https://github.com/0ranko0P/TiebaLite">0ranko0P/TiebaLite</a> 按 Material 3 Expressive 风格重设计</p>

  <p>
    <a href="https://github.com/anamaxlec/TiebaLite/releases/latest">
      <img src="https://img.shields.io/github/v/release/anamaxlec/TiebaLite?style=flat-square&color=2A49B2&label=Release" alt="Latest Release" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/github/license/anamaxlec/TiebaLite?style=flat-square&color=4F6D7A" alt="GPL-3.0 License" />
    </a>
    <img src="https://img.shields.io/badge/Android-8.0%2B-3456C8?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/APK-~8.2%20MB-F59E0B?style=flat-square" alt="APK ~8.2 MB" />
  </p>
</div>

> 仅供学习交流，严禁用于商业用途。

## 界面预览

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/home-aggregate.webp" width="240" alt="聚合首页" /><br />
      <sub><b>聚合首页</b> · 置顶常逛贴吧 + 浮动底栏与搜索圆钮</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/forum-page.webp" width="240" alt="吧内浏览" /><br />
      <sub><b>吧内浏览</b> · 无轨道胶囊 Tab + 双岛底部操作栏</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/thread-detail.webp" width="240" alt="帖子详情" /><br />
      <sub><b>帖子详情</b> · 标题优先排版 + 灵动阅读胶囊</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/search-bar.webp" width="240" alt="底部搜索" /><br />
      <sub><b>底部搜索</b> · 贴合键盘的可回溯搜索条</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/theme-picker.webp" width="240" alt="主题与动态取色" /><br />
      <sub><b>主题与动态取色</b> · 三色阶预览 + 撞色预设</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/about-page.webp" width="240" alt="动态图标与关于页" /><br />
      <sub><b>默认动态图标</b> · 跟随系统壁纸取色（已去绿）</sub>
    </td>
  </tr>
</table>

## 与原版的主要区别

- **浮动导航与双岛操作栏**：底部四格无描边浮动导航 + 独立圆形搜索钮，吧页/帖子页改用双岛胶囊操作栏，支持滚动隐藏底栏与正文全宽切换
- **多吧聚合首页**：顶部常逛贴吧流式置顶，首页一栏聚合浏览多个贴吧的最新帖子
- **重绘看图与交互动效**：点击图片原位缩放展开与下拉退回，适配系统预测性返回手势
- **默认动态图标与防风控**：Android 12+ 默认跟随系统壁纸动态取色图标；默认隐藏点赞与回帖入口，可在设置中自行开启
- **轻量化与共存安装**：移除 Lottie 动画与实时模糊开销，APK 约 **8.2 MB**；独立包名，可与官方贴吧及其他分支共存安装

## 下载安装

前往 [Releases](https://github.com/anamaxlec/TiebaLite/releases) 下载最新 APK 直接安装即可。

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
