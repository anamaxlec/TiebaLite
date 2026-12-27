package com.huanchengfly.tieba.post.core.data.model.settings

enum class DarkPreference {
    FOLLOW_SYSTEM, ALWAYS, DISABLED
}

/**
 * 底部导航栏标签显示模式
 *
 * @since 4.0.0-beta.4.3
 * */
enum class NavigationLabel {
    ALWAYS, SELECTED, NONE
}

/**
 * User UI Settings
 *
 * @param appIcon 应用图标
 * @param appIconThemed 应用图标使用动态取色
 * @param bottomNavFloating 主页底部导航栏悬浮模式
 * @param bottomNavLabel 主页底部导航栏标签显示模式，默认 [NavigationLabel.NONE]（纯图标精简底栏）
 * @param darkAmoled 纯黑背景颜色
 * @param darkPreference 夜间模式偏好
 * @param darkenImage 夜间模式压暗缩略图
 * @param hideExplore 隐藏主页「动态」入口
 * @param reduceEffect 减弱模糊效果
 * @param reduceMotion 减弱动态效果
 * @param setupFinished 设置向导已完成
 * @param homeForumList 吧列表单列显示
 * @param showHistoryInHome 首页显示最近逛的吧
 * @param fullWidthCard 兼容旧字段（卡片外框始终保持 4dp Flare 边距）
 * @param fullWidthContent 正文全宽排版（关闭后正文缩进对齐昵称起点，头像下方留白）
 * @param hideBottomNavOnScroll 向下滚动时自动隐藏浮动底栏，关闭后固定常驻
 * */
data class UISettings(
    val appIcon: LauncherIcons = LauncherIcons.NEW_ICON,
    val appIconThemed: Boolean = false,
    val bottomNavFloating: Boolean = true,
    val bottomNavLabel: NavigationLabel = NavigationLabel.NONE,
    val darkAmoled: Boolean = false,
    val darkPreference: DarkPreference = DarkPreference.FOLLOW_SYSTEM,
    val darkenImage: Boolean = true,
    val hideExplore: Boolean = false,
    val reduceEffect: Boolean = false,
    val reduceMotion: Boolean = false,
    val setupFinished: Boolean = false,
    val homeForumList: Boolean = false,
    val showHistoryInHome: Boolean = true,
    val fullWidthCard: Boolean = true,
    val fullWidthContent: Boolean = true,
    val hideBottomNavOnScroll: Boolean = true,
)