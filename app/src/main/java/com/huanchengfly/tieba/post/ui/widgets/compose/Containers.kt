package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.huanchengfly.tieba.post.LocalWindowAdaptiveInfo

@Composable
@NonRestartableComposable
fun Container(
    modifier: Modifier = Modifier,
    fluid: Boolean = false,
    maxWidth: Dp = Dp.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val info = LocalWindowAdaptiveInfo.current
    val widthFraction = when {
        fluid -> 1f
        info.windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND) -> 0.75f
        info.windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND) -> 0.87f
        else -> 1f
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            // maxWidth 必须排在 fillMaxWidth 之后：先按比例取宽，再硬性封顶（比例不足时不起作用）。
            modifier = modifier.fillMaxWidth(widthFraction).widthIn(max = maxWidth),
        ) {
            content()
        }
    }
}

@Composable
fun OneTimeMeasurer(modifier: Modifier = Modifier, content: @Composable BoxScope.(IntSize?) -> Unit) {
    var size: IntSize? by remember { mutableStateOf(null) }

    Box(
        modifier = if (size == null) modifier.onSizeChanged { size = it } else modifier
    ) {
        content(size)
    }
}

// un-inlined box
@Composable
fun StrongBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier, content = content)
}
