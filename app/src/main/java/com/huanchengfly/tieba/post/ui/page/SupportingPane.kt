package com.huanchengfly.tieba.post.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.window.core.layout.WindowSizeClass
import com.huanchengfly.tieba.post.LocalWindowAdaptiveInfo

/**
 * 打开帖子：统一整页压入主导航栈。
 *
 * 所有帖子入口（帖子流、搜索、消息、历史、收藏、吧内、话题、帖内原帖卡）都经过这里，
 * 保证每个入口的展开行为一致。
 */
val LocalThreadOpener = staticCompositionLocalOf<(Destination.Thread) -> Unit> {
    { error("No thread opener is available") }
}

/**
 * 当前窗口的尺寸类。帖子页据此决定是否启用内部双栏（左主贴 + 右评论）。
 */
@ReadOnlyComposable
@Composable
fun currentWindowSizeClass(): WindowSizeClass =
    LocalWindowAdaptiveInfo.current.windowSizeClass
