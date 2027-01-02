@file:Suppress("ObjectPropertyName", "UnusedReceiverParameter")

package com.huanchengfly.tieba.post.core.designsystem.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * M3E rounded solid downward triangle used for every dropdown / expand-collapse affordance.
 *
 * Built from a single symmetric triangle whose three vertices are rounded with quadratic corner
 * arcs (corner radius ≈ 2.2 units on a 24-unit viewport), so it stays plump and legible even at
 * 16-18dp while reading as one consistent glyph family across the app.
 */
val Icons.Rounded.DropdownTriangle: ImageVector
    get() {
        if (_DropdownTriangle != null) {
            return _DropdownTriangle!!
        }
        _DropdownTriangle = ImageVector.Builder(
            name = "Icons.Rounded.DropdownTriangle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            materialPath {
                // Start on the top edge just right of the top-left rounded corner.
                moveTo(8.4f, 8f)
                // Top edge to just before the top-right rounded corner.
                lineTo(15.6f, 8f)
                // Top-right corner (control point = sharp vertex 17.8, 8).
                quadTo(17.8f, 8f, 16.51f, 9.78f)
                // Right edge down toward the bottom tip.
                lineTo(13.29f, 14.22f)
                // Bottom tip rounded corner (control point = 12, 16).
                quadTo(12f, 16f, 10.71f, 14.22f)
                // Left edge back up toward the top-left.
                lineTo(7.49f, 9.78f)
                // Top-left corner closing back to the start.
                quadTo(6.2f, 8f, 8.4f, 8f)
                close()
            }
        }.build()

        return _DropdownTriangle!!
    }

private var _DropdownTriangle: ImageVector? = null
