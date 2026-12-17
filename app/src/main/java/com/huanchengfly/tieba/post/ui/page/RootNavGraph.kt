package com.huanchengfly.tieba.post.ui.page

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import com.huanchengfly.tieba.post.LocalWindowAdaptiveInfo
import com.huanchengfly.tieba.post.findActivity
import com.huanchengfly.tieba.post.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.ui.common.AppNavigator
import com.huanchengfly.tieba.post.ui.common.canLaunchWithKit
import com.huanchengfly.tieba.post.ui.common.tryLaunchWithKit
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.theme.MiuixTheme

const val TB_LITE_DOMAIN = "tblite"

/** 大屏阈值：与帖子页内部双栏一致，再窄两栏都放不下。 */
private const val WIDE_WINDOW_MIN_WIDTH_DP = WIDTH_DP_EXPANDED_LOWER_BOUND

@Composable
fun RootNavGraph(
    backStack: NavBackStack,
    navigator: AppNavigator,
    settingsRepo: SettingsRepository,
) {
    val isWideWindow = LocalWindowAdaptiveInfo.current.windowSizeClass
        .isWidthAtLeastBreakpoint(WIDE_WINDOW_MIN_WIDTH_DP)
    val context = LocalContext.current
    val kitScope = rememberCoroutineScope()
    // staticCompositionLocalOf 不会因值变化刷新读取方，所以走稳定 lambda + 最新值。
    val isWide by rememberUpdatedState(isWideWindow)

    // 帖子一律整页压入主栈。
    //
    // 之前大屏会把帖子分流到右栏（占 48% 宽），结果：首页瀑布流在点击瞬间被腰斩重排，
    // expansion() 记录的源卡片矩形跟着跳变；右栏按半屏重测断点，帖子页内部的左右双栏
    // 永远触发不了；看图器也被限制在单侧 NavDisplay 里。
    //
    // 宽屏同样不走 Kit 二级窗口：帖子必须留在主栈里，帖内双栏与全屏看图才能拿到真实窗口宽度。
    val openThread: (Destination.Thread) -> Unit = remember(navigator, context, kitScope) {
        { route ->
            val kitActivity = if (!isWide && canLaunchWithKit(route.threadId)) context.findActivity() else null
            if (kitActivity != null) {
                kitScope.launch {
                    if (!tryLaunchWithKit(kitActivity, route)) navigator.navigate(route)
                }
            } else {
                navigator.navigate(route)
            }
        }
    }

    // Follow the platform's actual screen corners. An unknown radius is not evidence of a
    // rounded display: keeping 0.dp lets Expansion finish flush with a rectangular window.
    val navCornerClipRadius = if (context.findActivity()?.isInMultiWindowMode == true) {
        0.dp
    } else {
        rememberNavSystemCornerRadius()
    }
    SharedTransitionLayout {
        CompositionLocalProvider(LocalThreadOpener provides openThread) {
            NavDisplay(
                backStack = backStack,
                onBack = { navigator.navigateUp() },
                effects = NavDisplayEffects(
                    // Expansion uses this only while moving; settled pages are unclipped.
                    cornerClipRadius = navCornerClipRadius,
                    cornerClipMode = NavCornerClipMode.All,
                    backdropColor = MiuixTheme.colorScheme.surface,
                ),
            ) {
                allDestinations(
                    navigator = navigator,
                    settingsRepo = settingsRepo,
                    isMainOnTop = { backStack.lastOrNull() is Destination.Main },
                )
            }
        }
    }
}
