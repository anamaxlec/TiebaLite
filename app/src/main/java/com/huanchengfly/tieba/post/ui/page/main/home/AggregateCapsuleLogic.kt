package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.runtime.Immutable

/**
 * Pure presentation/state helpers for the "聚合" capsule on Home's top tab strip.
 *
 * The capsule doubles as the aggregate feed's forum-filter + customize entry point so the feed
 * no longer needs a separate full-width chip row beneath the tabs:
 * - tapping "聚合" while on 关注 / 热榜 only switches back to the aggregate tab;
 * - tapping "聚合" while already settled on it toggles the M3E filter menu;
 * - once a single source forum is selected, the capsule label becomes that forum's name.
 */
internal object AggregateCapsuleLogic {

    enum class ClickAction { SWITCH_TO_AGGREGATE, TOGGLE_MENU }

    /** Everything the capsule + its dropdown menu need; used to keep recomposition scoped. */
    @Immutable
    data class CapsuleState(
        val hasForums: Boolean = false,
        val forumNames: List<String> = emptyList(),
        val selectedForumFilter: String? = null,
    ) {
        /** Selected filter clamped to the currently active source forums (null = 全部). */
        val effectiveFilter: String?
            get() = AggregateCapsuleLogic.normalizedFilter(selectedForumFilter, forumNames)
    }

    fun clickAction(isAggregateSelected: Boolean, hasForums: Boolean): ClickAction = when {
        !isAggregateSelected -> ClickAction.SWITCH_TO_AGGREGATE
        hasForums -> ClickAction.TOGGLE_MENU
        // Guest / no aggregate sources at all: behave like a plain tab, never open an empty menu.
        else -> ClickAction.SWITCH_TO_AGGREGATE
    }

    fun normalizedFilter(selectedFilter: String?, sourceForumNames: List<String>): String? =
        selectedFilter?.takeIf { it.isNotBlank() && it in sourceForumNames }

    fun capsuleLabel(
        defaultLabel: String,
        isAggregateSelected: Boolean,
        hasForums: Boolean,
        effectiveFilter: String?,
    ): String = if (isAggregateSelected && hasForums && !effectiveFilter.isNullOrBlank()) {
        effectiveFilter
    } else {
        defaultLabel
    }

    fun showDropdownIndicator(isAggregateSelected: Boolean, hasForums: Boolean): Boolean =
        isAggregateSelected && hasForums

    fun menuExpandedAfterClick(wasExpanded: Boolean): Boolean = !wasExpanded

    enum class FilterItemCheckAction { SELECT, DISMISS }

    /**
     * CheckableDropdownMenuItem reports `checked = false` when the already-selected row is tapped;
     * that must still dismiss the menu (same behavior as ListPref) instead of doing nothing.
     */
    fun filterItemCheckAction(checked: Boolean): FilterItemCheckAction =
        if (checked) FilterItemCheckAction.SELECT else FilterItemCheckAction.DISMISS

    /**
     * Primary M3E menu group model: "全部" (forumName == null) followed by every active source
     * forum, with exactly one entry marked selected (stale filters fall back to 全部).
     */
    data class FilterMenuEntry(val forumName: String?, val selected: Boolean)

    fun filterMenuEntries(
        forumNames: List<String>,
        selectedForumFilter: String?,
    ): List<FilterMenuEntry> {
        val effective = normalizedFilter(selectedForumFilter, forumNames)
        return buildList(1 + forumNames.size) {
            add(FilterMenuEntry(forumName = null, selected = effective == null))
            forumNames.forEach { name ->
                add(FilterMenuEntry(forumName = name, selected = name == effective))
            }
        }
    }
}
