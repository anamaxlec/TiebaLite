package com.huanchengfly.tieba.post.ui.page.settings.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastRoundToInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.FloatProducer
import com.huanchengfly.tieba.post.core.ui.component.M3ETopAppBar
import com.huanchengfly.tieba.post.core.ui.component.m3eScreenContentPadding
import com.huanchengfly.tieba.post.core.ui.util.findActivity
import com.huanchengfly.tieba.post.core.ui.util.isListDetail
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import androidx.compose.foundation.layout.PaddingValues
import kotlin.math.abs

private const val FONT_SCALE_MIN = 0.8f
private const val FONT_SCALE_MAX = 1.6f // Maximum 2.0f
private const val FONT_SCALE_STEP = FONT_SCALE_MAX - FONT_SCALE_MIN

// Progress to font scale
private fun Float.toFontScale() = FONT_SCALE_MIN + (this * FONT_SCALE_STEP).fastRoundToInt() / 10f // Round to one decimal

// Font scale to progress
private fun Float.toProgress() = ((this - FONT_SCALE_MIN) * 10).fastRoundToInt() / FONT_SCALE_STEP

private fun getSizeTextHint(sliderPosition: Float): Int {
    return when (sliderPosition.fastRoundToInt()) {
        0 -> R.string.text_size_small
        in 1..2 -> R.string.text_size_little_small
        3 -> R.string.text_size_default
        in 4..6 -> R.string.text_size_little_large
        in 7..8 -> R.string.text_size_large
        else -> R.string.text_size_very_large
    }
}

@Composable
fun AppFontPage(onBack: () -> Unit, vm: AppFontViewModel = hiltViewModel()) {
    MyScaffold(
        topBar = {
            if (isListDetail()) return@MyScaffold
            M3ETopAppBar(
                title = stringResource(id = R.string.title_custom_font_size),
                onBack = onBack,
            )
        },
        content = { paddingValues ->
            val context = LocalContext.current
            val fontScale by vm.fontScale.collectAsStateWithLifecycle()
            val fontScaleChanged by vm.fontScaleChanged.collectAsStateWithLifecycle()

            AppFontContent(
                modifier = Modifier.padding(paddingValues),
                fontScale = fontScale,
                onFontScaleChanged = vm::onFontScaleChanged,
                isFontScaleChanged = fontScaleChanged,
                onCancel = onBack,
                onSave = {
                    vm.onSave()
                    context.findActivity()!!.recreate()
                    onBack()
                }
            )
        }
    )
}

@Composable
private fun AppFontContent(
    modifier: Modifier = Modifier,
    fontScale: Float,
    onFontScaleChanged: (Float) -> Unit,
    isFontScaleChanged: Boolean,
    onCancel: () -> Unit = {},
    onSave: () -> Unit = {}
) {
    if (fontScale < 0f) return // Initializing

    val chatTextStyle = MaterialTheme.typography.bodyLarge
    val fontSize = chatTextStyle.fontSize / LocalDensity.current.fontScale * fontScale
    val previewStyle = MaterialTheme.typography.copy(
        bodyLarge = chatTextStyle.copy(fontSize = fontSize, lineHeight = fontSize * 1.35f)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Sm),
        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Lg),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(M3ERadius.Card),
            color = MaterialTheme.colorScheme.m3eCardContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier.padding(M3ESpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
            ) {
                Text(
                    text = stringResource(id = R.string.title_custom_font_size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                MaterialTheme(typography = previewStyle) {
                    ProvideTextStyle(chatTextStyle) {
                        ChatBubbleText(
                            modifier = Modifier.align(Alignment.End),
                            text = stringResource(id = R.string.bubble_want_change_font_size),
                            fontSize = fontSize,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.height(M3ESpacing.Md))
                        ChatBubbleText(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .align(Alignment.Start),
                            text = stringResource(id = R.string.bubble_change_font_size),
                            containerColor = MaterialTheme.colorScheme.m3eFloatingContainer,
                            fontSize = fontSize,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(M3ERadius.Card),
            color = MaterialTheme.colorScheme.m3eCardContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = M3ESpacing.Lg,
                    end = M3ESpacing.Lg,
                    top = M3ESpacing.Md,
                    bottom = M3ESpacing.Xs,
                ),
            ) {
                TextHintSlider(defaultProgress = { fontScale.toProgress() }) {
                    onFontScaleChanged(it.toFontScale())
                }
            }
        }

        Spacer(modifier = Modifier.weight(1.0f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = M3ESpacing.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = M3ESpacing.Xl, vertical = M3ESpacing.Md),
            ) {
                Text(text = stringResource(id = R.string.button_cancel), fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onSave,
                enabled = isFontScaleChanged,
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(),
                contentPadding = PaddingValues(horizontal = M3ESpacing.Xl, vertical = M3ESpacing.Md),
            ) {
                Text(text = stringResource(id = R.string.button_finish), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TextHintSlider(
    modifier: Modifier = Modifier,
    defaultProgress: FloatProducer,
    onProgressChanged: (Float) -> Unit
) {
    var progress by remember { mutableFloatStateOf(defaultProgress()) }
    val hintText by remember { derivedStateOf { getSizeTextHint(progress) } }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(id = R.string.title_custom_font_size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(id = hintText),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(M3ESpacing.Xs))
        Slider(
            value = progress,
            onValueChange = {
                if (abs(it - progress) > 0.01f) {
                    onProgressChanged(it)
                }
                progress = it
            },
            steps = 7,
            valueRange = 0f..10f,
        )
    }
}

@Composable
private fun ChatBubbleText(
    modifier: Modifier = Modifier,
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = contentColorFor(containerColor),
    fontSize: TextUnit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(
            topStart = M3ERadius.Card,
            topEnd = M3ERadius.Card,
            bottomEnd = M3ERadius.GroupInner,
            bottomStart = M3ERadius.Card,
        ),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Md),
            color = contentColor,
            fontSize = fontSize,
            lineHeight = fontSize * 1.2f
        )
    }
}

@Preview
@Composable
private fun AppFontContentPreview() {
    TiebaLiteTheme {
        AppFontContent(fontScale = 1.2f, onFontScaleChanged = {}, isFontScaleChanged = false)
    }
}
