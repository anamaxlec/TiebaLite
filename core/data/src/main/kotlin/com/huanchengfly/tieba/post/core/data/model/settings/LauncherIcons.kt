package com.huanchengfly.tieba.post.core.data.model.settings

enum class LauncherIcons {
    NEW_ICON, NEW_ICON_THEMED, NEW_ICON_INVERT, OLD_ICON;

    fun supportThemedIcon(): Boolean = this == NEW_ICON

    /**
     * Manifest component that carries this launcher icon:
     * - [NEW_ICON] is the primary `MainActivityV2` activity itself (manifest default enabled);
     * - the other three are `activity-alias` entries toggled by `AppIconUtil.setIcon`.
     */
    fun activityClassName(): String = when (this) {
        NEW_ICON -> "com.huanchengfly.tieba.post.MainActivityV2"
        NEW_ICON_THEMED -> "com.huanchengfly.tieba.post.MainActivityIconThemed"
        NEW_ICON_INVERT -> "com.huanchengfly.tieba.post.MainActivityIconInvert"
        OLD_ICON -> "com.huanchengfly.tieba.post.MainActivityIconOld"
    }

    companion object {
        /** Manifest default enabled state when no explicit component override has been written. */
        fun isEnabledByDefault(icon: LauncherIcons): Boolean = icon == NEW_ICON
    }
}
