package com.huanchengfly.tieba.post.ui.miuix

import android.graphics.Shader
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope

/**
 * 被展开页覆盖时的「背景层」效果：全屏高斯模糊 + 轻微景深缩小 + 浅压暗。
 *
 * HyperOS 的组件展开里，前景卡片从源矩形长大成全屏，**底下的整页**同时被模糊、缩小到
 * 约 96% 并在边缘压暗一层，形成前后两层分离的景深；前景容器本身保持不透明的 `surface`。
 *
 * 实现要点：
 * 1. 进度只读 [LocalNavTransitionScope] 的 `relativeDepth`（0 = 自己就是栈顶，1 = 被一层完全覆盖），
 *    并且**只在 `graphicsLayer` / `drawWithContent` 里读**——这两处是绘制阶段，读快照不会触发
 *    重组，120Hz 展开/收起期间被覆盖页一帧都不用重组。
 * 2. 模糊走 Android 12+ 硬件 `RenderEffect`：直接作用在这块图层上，不需要再套一层
 *    `LayerBackdrop` 离屏采样，因此不会和主页已有的玻璃顶栏/侧栏捕获管线打架。
 * 3. `progress` 回到 0（回到主页）或到 1（帖子页完全铺满）时立刻把 `renderEffect` 置空，
 *    静止时零模糊开销；API < 31 没有 `RenderEffect`，退化成「只缩小 + 加深压暗」，不做 CPU 模糊。
 *
 * @param maxBlurRadius 完全覆盖时的模糊半径
 * @param minDepthScale 完全覆盖时缩到的最小比例（不要再叠加 `NavDisplayEffects` 的缩放）
 * @param maxDimAlpha 支持硬件模糊时的最大压暗
 * @param fallbackDimAlpha 无硬件模糊（API < 31）时的最大压暗，稍重一点补足景深
 */
@Composable
fun Modifier.navDepthBlurBackdrop(
    maxBlurRadius: Dp = 22.dp,
    minDepthScale: Float = 0.96f,
    maxDimAlpha: Float = 0.08f,
    fallbackDimAlpha: Float = 0.14f,
): Modifier {
    val transitionScope = LocalNavTransitionScope.current
    val density = LocalDensity.current
    val maxBlurPx = remember(density, maxBlurRadius) { with(density) { maxBlurRadius.toPx() } }
    val supportsRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    return this
        .graphicsLayer {
            val progress = transitionScope.relativeDepth.coerceIn(0f, 1f)
            val isTransitioning = progress > 0.001f && progress < 0.999f

            val depthScale = 1f + (minDepthScale - 1f) * progress
            scaleX = depthScale
            scaleY = depthScale

            renderEffect = if (supportsRenderEffect && isTransitioning) {
                // 半径量化到整像素：省掉每帧新建一个次像素级 blur 的代价，视觉上仍是连续变大。
                val blurPx = (maxBlurPx * progress).coerceAtLeast(1f).let { kotlin.math.ceil(it) }
                android.graphics.RenderEffect
                    .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            } else {
                // 静止（0）与被完全覆盖（1）时立即释放 GPU 模糊。
                null
            }
        }
        .drawWithContent {
            drawContent()
            val progress = transitionScope.relativeDepth.coerceIn(0f, 1f)
            if (progress > 0.001f && progress < 0.999f) {
                val alpha = (if (supportsRenderEffect) maxDimAlpha else fallbackDimAlpha) * progress
                drawRect(color = Color.Black.copy(alpha = alpha))
            }
        }
}
