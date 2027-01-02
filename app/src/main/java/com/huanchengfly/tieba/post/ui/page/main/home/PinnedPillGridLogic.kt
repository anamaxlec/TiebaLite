package com.huanchengfly.tieba.post.ui.page.main.home

/**
 * Pure layout math for the pinned "常看贴吧" tray on Home.
 *
 * Replaces the old intrinsic-width FlowRow (which left ~1/3 of every row empty) with an
 * equal-width responsive grid: phones always get 2 full-width columns, tablets / unfolded
 * foldables widen to 3-4 columns based on the available width.
 */
internal object PinnedPillGridLogic {
    const val MinColumns = 2
    const val MaxColumns = 4

    /** Target minimum cell width used to pick wider (3-4 column) layouts on large screens. */
    const val TargetCellWidthDp = 168f

    fun columnCount(maxWidthDp: Float): Int {
        if (!maxWidthDp.isFinite() || maxWidthDp <= 0f) return MinColumns
        return (maxWidthDp / TargetCellWidthDp).toInt().coerceIn(MinColumns, MaxColumns)
    }

    /** Splits [itemCount] items into rows of at most [columns] indices (last row may be partial). */
    fun rows(itemCount: Int, columns: Int): List<List<Int>> {
        if (itemCount <= 0) return emptyList()
        val safeColumns = columns.coerceIn(1, MaxColumns)
        return (0 until itemCount).chunked(safeColumns)
    }
}
