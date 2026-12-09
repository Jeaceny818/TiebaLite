package com.huanchengfly.tieba.post.ui.page.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.miuix.GlassPopupExitKeepAliveMs
import com.huanchengfly.tieba.post.ui.miuix.GlassPopupPortal
import com.huanchengfly.tieba.post.ui.miuix.LocalLiquidGlassPopupBackdrop
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows

/** 弹层与收起胶囊之间的竖向间距（文档 4.2 的 8.dp）。 */
internal val CollapsedSubMenuGap = 8.dp

/**
 * [GlassNavigationRail] 收起为顶部胶囊（`CollapsedTop`）时，主 tab 再无二级页签入口：
 * 页内 `TabRow` 因 `LocalMainTopBarTitleHidden` 隐藏，展开态的内联 `secondaryItems` 也不在胶囊里。
 *
 * 这里在**被点中的 tab 槽位**正下方挂玻璃弹层：
 * - 横向中心取 [tabAnchorBounds] 的中心，而不是整个胶囊的中心；
 * - 缩放/淡入的 `TransformOrigin` 由 tab 中心在最终面板内的比例算出（文档 4.2 的
 *   `pivotFractionX`，纵向 `pivotFractionY = 0f`），所以面板从被点的 `动态` / `消息` 上长出来；
 * - 视觉沿用官方 `GlassPopupDefaults`（玻璃材质、描边、阴影、24.dp 圆角与行样式），
 *   与页面其他下拉菜单一致；
 * - 宿主仍是 [GlassPopupPortal]（Scaffold 的 `GlassPopupHostState`），开合全部走应用内弹层。
 *
 * @param show 是否展开。由调用方（`MiuixRailNavigationSuite`）的再点击逻辑驱动。
 * @param onDismissRequest 点外部 / 返回手势收起。
 * @param tabAnchorBounds 选中 tab 在窗口坐标系里的槽位矩形（由胶囊矩形等分推导）。
 * @param items 当前目的地的二级页签（动态：关注/推荐/热榜；消息：回复我的/提到我的/赞/私信）。
 * @param selectedIndex 当前选中的二级页签下标，-1 表示尚未定位。
 * @param backdrop 弹层采样的背景；优先页面给的弹层捕获，其次导航捕获。
 */
@Composable
internal fun RailCollapsedSubMenu(
    show: Boolean,
    onDismissRequest: () -> Unit,
    tabAnchorBounds: Rect,
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    backdrop: Backdrop?,
) {
    // 官方 glass 契约：弹层必须在退场动画期间保持挂载，show=false 时组件自己渐隐。
    // 必须在调用点（rail suite 内）读取弹层捕获：portal 的 entry 内容在 Scaffold 根覆盖层
    // 组合，那里拿不到页面深层提供的 LocalLiquidGlassPopupBackdrop。
    val popupBackdrop = LocalLiquidGlassPopupBackdrop.current ?: backdrop
    val mounted = remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) {
            mounted.value = true
        } else {
            delay(GlassPopupExitKeepAliveMs)
            mounted.value = false
        }
    }

    GlassPopupPortal(visible = mounted) {
        RailCollapsedSubMenuPanel(
            show = show,
            onDismissRequest = onDismissRequest,
            tabAnchorBounds = tabAnchorBounds,
            items = items,
            selectedIndex = selectedIndex,
            onSelected = onSelected,
            backdrop = popupBackdrop,
        )
    }
}

@Composable
private fun RailCollapsedSubMenuPanel(
    show: Boolean,
    onDismissRequest: () -> Unit,
    tabAnchorBounds: Rect,
    items: List<GlassNavigationItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    backdrop: Backdrop?,
) {
    // 宿主在 Scaffold 覆盖层里可能不是窗口原点，先用窗口坐标记录宿主矩形，
    // 再把窗口坐标的锚点换算成宿主局部坐标。
    var hostBounds by remember { mutableStateOf(Rect.Zero) }

    val density = LocalDensity.current
    val panelWidth = GlassPopupDefaults.MinWidth
    val panelWidthPx = with(density) { panelWidth.toPx() }
    val safeMarginPx = with(density) { GlassPopupDefaults.SafeMargin.toPx() }
    val gapPx = with(density) { CollapsedSubMenuGap.toPx() }

    // 横向：tab 中心 ↔ 面板中心；越界时贴安全边，pivot 随之夹在 0..1。
    val panelLeft = if (hostBounds == Rect.Zero) {
        tabAnchorBounds.center.x - panelWidthPx / 2f
    } else {
        (tabAnchorBounds.center.x - panelWidthPx / 2f).coerceIn(
            hostBounds.left + safeMarginPx,
            (hostBounds.right - panelWidthPx - safeMarginPx)
                .coerceAtLeast(hostBounds.left + safeMarginPx),
        )
    }
    val panelTop = tabAnchorBounds.bottom + gapPx
    val localLeft = panelLeft - hostBounds.left
    val localTop = panelTop - hostBounds.top
    val pivotFractionX = if (panelWidthPx > 0f) {
        ((tabAnchorBounds.center.x - panelLeft) / panelWidthPx).coerceIn(0f, 1f)
    } else {
        0.5f
    }

    // 官方 dropdown 的开合时钟：尺寸与淡入各一条 spring，首帧从关闭态起步，
    // 因此即使宿主在 show=true 的这一帧才挂载，也保留完整入场形变。
    val visibility = remember { MutableTransitionState(false) }
    LaunchedEffect(show) { visibility.targetState = show }
    val transition = rememberTransition(visibility, label = "railCollapsedSubMenu")
    val sizeProgress by transition.animateFloat(
        transitionSpec = { GlassMotion.arcBounds(targetState) },
        label = "railCollapsedSubMenuSize",
    ) { if (it) 1f else 0f }
    val fade by transition.animateFloat(
        transitionSpec = { GlassMotion.arcFade(targetState) },
        label = "railCollapsedSubMenuFade",
    ) { if (it) 1f else 0f }

    val scale = GlassMotion.ARC_START_WIDTH + (1f - GlassMotion.ARC_START_WIDTH) * sizeProgress

    val shape = GlassPopupDefaults.shape()
    val material = GlassPopupDefaults.material()
    val stroke = GlassPopupDefaults.stroke()
    val containerColor = GlassPopupDefaults.containerColor()

    BackHandler(enabled = show) { onDismissRequest() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { hostBounds = it.boundsInWindow() },
    ) {
        // 点外部收起。面板是后绘制的兄弟节点，命中测试优先，不会把面板内的点击吃掉。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = show,
                    onClick = onDismissRequest,
                )
        )

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = localLeft.roundToInt(),
                        y = localTop.roundToInt(),
                    )
                }
                .width(panelWidth)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(pivotFractionX, 0f)
                    scaleX = scale
                    scaleY = scale
                    alpha = fade
                }
                .glassPanel(
                    backdrop = backdrop,
                    shape = shape,
                    style = GlassDefaults.Style,
                    material = material,
                    stroke = stroke,
                    shadow = GlassShadows.Regular,
                    shading = false,
                    fallback = Modifier
                        .clip(shape)
                        .background(containerColor),
                )
                .clip(shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = show,
                    onClick = {},
                )
        ) {
            Column(modifier = Modifier.padding(vertical = GlassPopupDefaults.ContentPaddingVertical)) {
                items.forEachIndexed { index, item ->
                    GlassPopupItem(
                        text = item.label.orEmpty(),
                        icon = item.icon,
                        selected = index == selectedIndex,
                        enabled = show,
                        onClick = {
                            onSelected(index)
                            onDismissRequest()
                        },
                    )
                }
            }
        }
    }
}