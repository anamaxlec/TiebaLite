package com.huanchengfly.tieba.post.core.data.model.settings

/**
 * User customization for the Home aggregate feed.
 *
 * @param excludedForums forum names manually excluded from the aggregate feed
 * @param maxItemsPerForum hard cap of items per forum in the aggregate feed (0 = unlimited)
 * @param maxSharePercent soft share cap of items per forum in percent (0 = unlimited)
 */
data class AggregateFeedSettings(
    val excludedForums: Set<String> = emptySet(),
    val maxItemsPerForum: Int = 0,
    val maxSharePercent: Int = 0,
)
