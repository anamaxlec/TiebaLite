# TiebaLite-M3E Design System & Parallel Execution Contract

本文档是 **TiebaLite-M3E** 全站 Material 3 Expressive（M3E）重设计的唯一权威底座契约，供后续并行重绘业务页的开发者 / Agent（**Eco面** & **Eco鹅**）直接照抄调用，确保视觉语言、色彩表面层级、动效、圆角与 edge-to-edge 避让全站严格一致且零冲突。

---

## 1. 工程与包名基线

- **独立共存包名 (`applicationId`)**: `io.github.anamaxlec.tiebalitem3e`（`namespace` 保持 `com.huanchengfly.tieba.post`）
- **应用名称 (`app_name`)**: `贴吧 Lite M3E`
- **默认主题**: Android 12+ 默认优先 `Theme.DYNAMIC`（壁纸动态取色），低版本回退 `Theme.BLUE`
- **默认导航形态**: `UISettings.bottomNavFloating = true`，紧凑屏默认使用 `M3EFloatingNavDock`（真浮动胶囊导航岛 + 右侧分离式上下文 FAB）；平板/折叠屏自动切换 `WideNavigationRail` 双栏布局
- **默认动效与形状**: `MainActivityV2` 与 `TiebaLiteTheme` 已全局安装 `MaterialExpressiveTheme(shapes = M3EShapes, motionScheme = if (!reduceMotion) MotionScheme.expressive() else MotionScheme.standard())`
- **编译命令（需经本地代理时）**:
  ```bash
  ./gradlew :app:assembleDebug \
    -Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=7890 \
    -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890
  ```

---

## 2. 色彩表面层级与间距/圆角规范

**设计原则**：克制、通透、高对比表面阶梯，通过 `surfaceContainer*` 表面色差建立信息层级，**严禁堆砌旧式 1dp 硬分割线**；AMOLED 纯黑模式下 `ColorSchemeDayNight` 已内置清晰阶梯色差（`#000000` → `#0E1014` → `#16181E` → `#1F222A` → `#292D37`），直接用语义属性即可自动适配明/暗/纯黑/动态取色。

### 2.1 Surface Container 语义角色
包路径：`com.huanchengfly.tieba.post.core.designsystem.theme.*`

| 语义属性 | 映射角色 | 典型用途 |
| --- | --- | --- |
| `colorScheme.m3ePageCanvas` | `background` | 页面底层画布 |
| `colorScheme.m3eCardContainer` | `surfaceContainerLow` | 信息流大卡片、底部抽屉背景 |
| `colorScheme.m3eGroupedItemContainer` | `surfaceContainer` | 分组列表条目、设置项、统计条 |
| `colorScheme.m3eFloatingContainer` | `surfaceContainerHigh` | 浮动底栏、内页浮动操作条、搜索胶囊、AlertDialog |
| `colorScheme.m3eElevatedContainer` | `surfaceContainerHighest` | 强调标签、输入高亮区、进度条轨道 |
| `colorScheme.m3eFloatingBorder` | `outlineVariant @ 0.42` | 浮动胶囊 0.5dp 细腻描边 |
| `colorScheme.m3eSubtleOutline` | `outlineVariant @ 0.32` | 搜索框 / 轻边界描边 |

### 2.2 圆角规范 (`M3ERadius` & `M3EShapes`)
包路径：`com.huanchengfly.tieba.post.core.designsystem.theme`

- `M3ERadius.GroupOuter = 22.dp`（分组卡片外圆角）
- `M3ERadius.GroupInner = 4.dp`（分组卡片相邻内接缝）
- `M3ERadius.Card = 20.dp`（独立卡片圆角）
- `M3ERadius.Media = 16.dp`（图片/视频预览圆角）
- `M3ERadius.Dialog = 28.dp` / `M3ERadius.Sheet = 28.dp`（弹窗与底部抽屉）
- `M3ERadius.Pill = CircleShape`（按钮、标签、搜索栏、浮动工具栏）
- 工具函数：
  ```kotlin
  val pos = M3EGroupPosition.of(index = index, count = items.size)
  val shape = m3eGroupedShape(pos) // Single / Top / Middle / Bottom
  ```

### 2.3 间距与尺寸规范 (`M3ESpacing` & `M3EMetrics`)
包路径：`com.huanchengfly.tieba.post.core.designsystem.theme`

- `M3ESpacing.GroupItemGap = 2.dp`（分组列表内部项间距）
- `M3ESpacing.ScreenHorizontal = 16.dp`（页面左右标准边距）
- `M3ESpacing.SectionGap = 16.dp`（分组块之间垂直间距）
- `M3ESpacing.CardPadding = 16.dp`
- `M3EMetrics.FloatingDockHeight = 64.dp` / `FloatingFabSize = 56.dp` / `FloatingDockToFabGap = 10.dp`
- `M3EMetrics.FloatingDockBottomClearance = 96.dp`
- `M3EMetrics.FloatingToolbarBottomClearance = 92.dp`
- `M3EMetrics.FloatingSnackbarBottomOffset = 88.dp`（阅读进度 Snackbar 等避让浮动栏偏移）

---

## 3. 核心 M3E 组件签名速查（直接照抄调用）

### 3.1 分组圆角卡片与设置行（`core:designsystem`）
包路径：`com.huanchengfly.tieba.post.core.designsystem.component`

```kotlin
// 1. 分组区段（带标题 + 2dp 内部间距）
@Composable
fun M3EGroupedSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    itemSpacing: Dp = M3ESpacing.GroupItemGap,
    content: @Composable ColumnScope.() -> Unit,
)

// 2. 分组容器列
@Composable
fun M3EGroupedColumn(
    modifier: Modifier = Modifier,
    itemSpacing: Dp = M3ESpacing.GroupItemGap,
    content: @Composable ColumnScope.() -> Unit,
)

// 3. 通用分组卡片（自动按 Single/Top/Middle/Bottom 衔接圆角）
@Composable
fun M3EGroupedCard(
    position: M3EGroupPosition = M3EGroupPosition.Single,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
    contentColor: Color = contentColorFor(containerColor),
    border: BorderStroke? = null,
    outerRadius: Dp = M3ERadius.GroupOuter,
    innerRadius: Dp = M3ERadius.GroupInner,
    contentPadding: PaddingValues = PaddingValues(M3ESpacing.CardPadding),
    content: @Composable ColumnScope.() -> Unit,
)

// 4. 分组标准列表项（设置页/功能入口/个人页）
@Composable
fun M3ESegmentedItem(
    position: M3EGroupPosition,
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
    ...
)

// 5. 分组 M3E 开关项（自带勾选/叉号图标与触觉反馈）
@Composable
fun M3ESegmentedSwitchItem(
    position: M3EGroupPosition,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    ...
)
```

### 3.2 主框架浮动导航岛（`core:designsystem`，已由 `MainPage` 接入）
包路径：`com.huanchengfly.tieba.post.core.designsystem.component`

- `MainPage` 已默认接入 `M3EFloatingNavDock`，且在外层挂载了 `nestedScroll(floatingDockState.nestedScrollConnection)`，**所有一级页内部的滚动容器会自动驱动底栏优雅沉降与弹回**。
- 一级页可通过以下 Local / Helper 读取状态与底部安全留白：
  - `LocalM3EFloatingDockState.current`（可主动调用 `.show()` / `.hide()`）
  - `LocalM3EFloatingDockClearance.current`
  - `m3eFloatingDockBottomPadding(extra = 12.dp)`（已包含 `WindowInsets.navigationBars`）
  - `MainPage.kt` 导出的 `bottomNavigationPlaceholder` 已自动对齐 `LocalM3EFloatingDockClearance`，一级页沿用 `MyScaffold(bottomBar = bottomNavigationPlaceholder, bottomBarAtop = isFloatingNavigationBar)` 或直接使用 `m3eScreenContentPadding(hasFloatingNavDock = true)` 即可确保**滚动内容流畅穿过底栏下方且末项永不被遮挡**。

### 3.3 内页浮动操作栏（`core:designsystem` — ForumPage / ThreadPage / PhotoViewPage 专用）
包路径：`com.huanchengfly.tieba.post.core.designsystem.component`

```kotlin
// 1. 创建滚动沉降控制器（挂到 LazyColumn 的 Modifier.nestedScroll(scrollBehavior)）
val toolbarScrollBehavior = rememberM3EFloatingToolbarScrollBehavior()

// 2. 内页浮动操作条 + 分离式主动作 FAB
@Composable
fun M3EFloatingActionToolbar(
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    vibrant: Boolean = false,
    colors: FloatingToolbarColors = ...,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp),
    floatingActionButton: (@Composable () -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
)

// 3. 分离式主动作 FAB（如发帖 / 回帖）
@Composable
fun M3EFloatingToolbarPrimaryFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    shape: Shape = SquircleShape.Medium,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
)

// 4. 浮动操作条内部胶囊动作按钮（支持选中态、计数器、Badge、Tooltip）
@Composable
fun M3EFloatingToolbarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    label: String? = null,
    badgeText: String? = null,
)

// 5. 轻量胶囊悬浮条（看图页顶/底条、跳楼按钮等）
@Composable
fun M3EFloatingPillContainer(...)

// 6. 底部安全留白工具（防止列表末项与 Snackbar 被浮动操作条遮挡）
@Composable fun m3eFloatingToolbarBottomPadding(extra: Dp = 0.dp): Dp
@Composable fun M3EFloatingToolbarSpacer(extra: Dp = 0.dp)
```

> **内页 Snackbar 避让规范**：在 `ThreadPage` / `ForumPage` 中展示阅读进度或提示 Snackbar 时，请给 `SnackbarHost` 添加 `Modifier.padding(bottom = M3EMetrics.FloatingSnackbarBottomOffset)`（或放在浮动条上方），严禁与 `M3EFloatingActionToolbar` 重叠。

### 3.4 Expressive 交互控件（`core:ui`）
包路径：`com.huanchengfly.tieba.post.core.ui.component`

```kotlin
// 1. M3E 连接式单选按钮组（探索筛选、消息「回复/提到/赞」、搜索 Tab、排序）
@Composable
fun <T> M3EConnectedButtonGroup(
    options: List<M3EConnectedOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    ...
)

// 2. M3E 分裂式按钮（关注/签到 + 下拉菜单等）
@Composable
fun M3ESplitActionButton(
    label: String,
    onPrimaryClick: () -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingContentDescription: String? = null,
    tonal: Boolean = false,
)

// 3. M3E 变形加载指示器 & 波形进度条
@Composable fun M3ELoadingIndicator(modifier: Modifier = Modifier, contained: Boolean = false, ...)
@Composable fun M3ELinearWavyProgress(modifier: Modifier = Modifier, progress: (() -> Float)? = null, ...)
@Composable fun M3ECircularWavyProgress(modifier: Modifier = Modifier, progress: (() -> Float)? = null, ...)

// 4. 药丸标签（楼主/等级/IP/热搜/历史）& 数据统计胶囊条 & 搜索胶囊
@Composable fun M3EPillTag(text: String, ..., leadingIcon: ImageVector? = null, onClick: (() -> Unit)? = null)
@Composable fun M3EStatPillBar(stats: List<M3EStatItem>, modifier: Modifier = Modifier, ...)
@Composable fun M3ESearchPill(placeholder: String, onClick: () -> Unit, modifier: Modifier = Modifier, ...)
@Composable fun M3ESwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, ...)
```

### 3.5 统一顶栏、弹窗、抽屉与边距工具（`core:ui`）
包路径：`com.huanchengfly.tieba.post.core.ui.component`

```kotlin
// 1. 统一 M3E 底部抽屉（28dp 顶圆角 + surfaceContainerLow + 自动 navigationBarsPadding）
@Composable
fun M3EModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    title: String? = null,
    subtitle: String? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    ...
)

// 2. 统一 M3E 对话框（28dp 圆角 + surfaceContainerHigh + 胶囊主按钮）
@Composable
fun M3EAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    cancelText: String? = null,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    text: @Composable () -> Unit,
)

// 3. M3E 顶栏家族（单行 / MediumFlexible / LargeFlexible + 圆形 tonal 返回按钮）
@Composable fun M3EBackButton(onClick: () -> Unit, ...)
@Composable fun M3ETopAppBar(title: String, onBack: (() -> Unit)? = null, ...)
@Composable fun M3EMediumTopAppBar(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, ...)
@Composable fun M3ELargeTopAppBar(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, ...)

// 4. 统一 edge-to-edge 列表 contentPadding 助手
@Composable
fun m3eScreenContentPadding(
    top: Dp = M3ESpacing.Sm,
    horizontal: Dp = M3ESpacing.ScreenHorizontal,
    hasFloatingNavDock: Boolean = false,
    hasFloatingToolbar: Boolean = false,
    extraBottom: Dp = M3ESpacing.Lg,
): PaddingValues
```

---

## 4. 双 Eco 并行分工边界（严禁越界以保零冲突）

为保证两位 Eco 并行开发且合并零冲突，**禁止修改以下阶段一已锁定文件**：
- `app/build.gradle.kts`、`app/src/main/AndroidManifest.xml`
- `core/designsystem/**`、`core/ui/**`、`core/data/**`
- `app/src/main/java/com/huanchengfly/tieba/post/MainActivityV2.kt`
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/main/MainPage.kt`
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/main/MainEntryProvider.kt`

### Eco面 负责目录（四大一级页 + 核心阅读与创作链路）
所有路径前缀均为 `app/src/main/java/com/huanchengfly/tieba/post/`：

1. `ui/page/main/home/**` — 首页（M3E 顶栏 + `M3ESearchPill`、常逛吧/关注吧分组圆角卡片、一键签到 Expressive 按钮、等级徽章）
2. `ui/page/main/explore/**` — 探索页（`M3EConnectedButtonGroup` 筛选、通透表面层级瀑布流/信息流卡片、圆角媒体预览）
3. `ui/page/main/notifications/**` — 消息页（`M3EConnectedButtonGroup`「回复 / 提到 / 赞」、分组圆角消息卡与未读 tonal 高亮）
4. `ui/page/main/user/**` — 我的主页 Tab（M3E 头图卡片、`M3EStatPillBar`、`M3EGroupedSection` / `M3ESegmentedItem` 功能入口）
5. `ui/page/hottopic/**` — 热议榜列表与话题详情页
6. `ui/page/forum/**` — 吧页及子页（弹性折叠吧头、关注/签到胶囊按钮或 `M3ESplitActionButton`、置顶贴分组卡片、底部 **`M3EFloatingActionToolbar` + 分离式发帖 `M3EFloatingToolbarPrimaryFab`**）
7. `ui/page/thread/**` — 帖子详情页（楼层卡片与表面层次、楼主/等级/IP `M3EPillTag`、圆角多图排版、底部 **`M3EFloatingActionToolbar`（只看楼主/排序/收藏/跳楼/分享）+ 分离式回帖 FAB**，并确保阅读进度 Snackbar 避让 `M3EMetrics.FloatingSnackbarBottomOffset`）
8. `ui/page/subposts/**` — 楼中楼分组展示与 M3E 底部抽屉样式
9. `ui/page/reply/**` — 发帖/回帖编辑器（药丸工具栏、圆角附件预览、M3E 表情面板）
10. `ui/page/photoview/**` — 看图页（`M3EFloatingPillContainer` 浮动顶/底控条与跳楼层胶囊按钮）

### Eco鹅 负责目录（设置、搜索、用户资料、历史收藏、登录引导与全局弹窗）
所有路径前缀均为 `app/src/main/java/com/huanchengfly/tieba/post/`：

1. `ui/page/settings/**` — 全套 Android 16 M3E 分组圆角卡片设置页（`M3ELargeTopAppBar` + `M3EGroupedSection` + `M3ESegmentedItem` / `M3ESegmentedSwitchItem` + 主题与浮动底栏偏好）
2. `ui/page/search/**` — 全局搜索及子 Tab（药丸搜索栏、热搜与历史 `M3EPillTag`、`M3EConnectedButtonGroup` 筛选、清爽结果分组卡片）
3. `ui/page/user/**` — 他人/个人资料详情页及编辑、粉丝、关注、关注的吧、发言/贴子子页
4. `ui/page/history/**` — 浏览记录（`M3ELargeTopAppBar` + 分组圆角记录卡片）
5. `ui/page/threadstore/**` — 我的收藏（`M3ELargeTopAppBar` + 分组圆角收藏卡片）
6. `ui/page/login/**` & `ui/page/welcome/**` — 登录页与欢迎引导/权限页（M3E 大圆角卡片、清晰表面层级与全胶囊 CTA 按钮）
7. `ui/page/report/**` & `ui/page/webview/**` — 举报页与内置 WebView 页（`M3ETopAppBar` + `M3ELinearWavyProgress`）
8. `ui/page/dialogs/**` 以及 `ui/widgets/compose/Dialogs.kt`、`ui/widgets/compose/Switch.kt`、`ui/widgets/compose/preference/**` — 统一升级全站通用 Dialog / Switch / Preference 视觉至 28dp 圆角与 M3E 表面层级

---

## 5. 验收检查清单（每位 Eco 提交前自检）

- [ ] 无任何硬编码白/黑底色或旧式 `HorizontalDivider` 堆砌，页面层次依赖 `m3eCardContainer` / `m3eGroupedItemContainer` / `m3eFloatingContainer` 自然建立
- [ ] 一级页底部留白遵循 `bottomNavigationPlaceholder` / `m3eFloatingDockBottomPadding()`，列表末项绝不被 `M3EFloatingNavDock` 遮挡
- [ ] 吧页/帖子页使用 `M3EFloatingActionToolbar` + `rememberM3EFloatingToolbarScrollBehavior()`，且列表末项与 Snackbar 避让 `m3eFloatingToolbarBottomPadding()` / `M3EMetrics.FloatingSnackbarBottomOffset`
- [ ] 保留全部原有业务逻辑、登录态判断、导航路由、平板/折叠屏自适应与分享/点赞/收藏交互，功能零回归
- [ ] `./gradlew :app:assembleDebug` 编译通过无报错
