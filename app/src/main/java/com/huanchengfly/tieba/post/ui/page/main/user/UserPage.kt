package com.huanchengfly.tieba.post.ui.page.main.user

import com.huanchengfly.tieba.post.ui.miuix.AppIcons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.utils.overScrollVertical
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.ClientVersion
import com.huanchengfly.tieba.post.navigateDebounced
import com.huanchengfly.tieba.post.ui.common.theme.compose.onNotNull
import com.huanchengfly.tieba.post.ui.miuix.LocalLiquidGlassBackdrop
import com.huanchengfly.tieba.post.ui.miuix.rememberMiuixEnterAlwaysScrollBehavior
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconColors
import com.huanchengfly.tieba.post.ui.page.settings.SettingsIconTile
import com.huanchengfly.tieba.post.ui.page.settings.SettingsTileIcons
import com.huanchengfly.tieba.post.ui.page.main.MainNavigationSuiteType.Companion.isFloatingNavigationBar
import com.huanchengfly.tieba.post.ui.page.main.bottomNavigationPlaceholder
import com.huanchengfly.tieba.post.ui.page.main.LocalMainTopBarTitleHidden
import com.huanchengfly.tieba.post.ui.page.main.calculateMainNavigationSuiteType
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.placeholder
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.common.currentAppNavigator

private val UserPageHorizontalPadding = 16.dp

private val UserMenuIconEndPadding = 8.dp

private val UserAvatarSize = 56.dp

@Composable
private fun UserHeaderPlaceholder(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(UserAvatarSize)
                    .placeholder(shape = CircleShape),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "",
                    style = MiuixTheme.textStyles.title2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholder(),
                )
                Text(
                    text = "",
                    style = MiuixTheme.textStyles.footnote1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholder(),
                )
            }
        }
    }
}

@Composable
private fun StatCardPlaceholder(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .height(76.dp)
                .fillMaxWidth()
                .placeholder()
        )
    }
}

/**
 * Account card header (Xiaomi account app style): one group card holding the round avatar,
 * the name / UID stack and a trailing chevron; the whole card taps through to profile.
 */
@Composable
private fun UserHeader(
    modifier: Modifier = Modifier,
    userName: String,
    avatar: String?,
    uid: Long,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(
                data = avatar,
                size = UserAvatarSize,
                contentDescription = stringResource(id = R.string.desc_user_avatar),
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = userName,
                    style = MiuixTheme.textStyles.title2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "UID $uid",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = AppIcons.ChevronForward,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Grouped stat card: three columns of big numbers, HyperOS group-card style.
 */
@Composable
private fun StatCard(
    posts: String?,
    fans: String?,
    concerned: String?,
    modifier: Modifier = Modifier,
    onPostsClick: (() -> Unit)? = null,
    onFansClick: (() -> Unit)? = null,
    onFollowClick: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
    ) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatCardItem(
                modifier = Modifier.onNotNull(onPostsClick) { clickable(onClick = it) },
                title = stringResource(R.string.title_stat_posts_num),
                stat = posts,
            )

            StatCardItem(
                modifier = Modifier.onNotNull(onFansClick) { clickable(onClick = it) },
                title = stringResource(R.string.text_stat_fans),
                stat = fans,
            )

            StatCardItem(
                modifier = Modifier.onNotNull(onFollowClick) { clickable(onClick = it) },
                title = stringResource(R.string.text_stat_follow),
                stat = concerned,
            )
        }
    }
}

@Composable
private fun RowScope.StatCardItem(title: String, stat: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stat ?: 0.toString(), style = MiuixTheme.textStyles.title2)

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun LoginTipCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        MenuRow(
            icon = SettingsTileIcons.Account,
            iconColor = SettingsIconColors.Blue,
            text = stringResource(id = R.string.tip_login),
            onClick = onClick,
        )
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    iconColor: Color,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = text,
        startAction = {
            SettingsIconTile(
                icon = icon,
                color = iconColor,
                modifier = Modifier.padding(end = UserMenuIconEndPadding),
                enabled = enabled,
            )
        },
        onClick = onClick,
        enabled = enabled,
    )
}

@Composable
fun UserPage(viewModel: UserViewModel = viewModel()) {
    val navigator = currentAppNavigator
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    // 与动态页完全同一条原生链：官方 GlassTopAppBar + enterAlways 滚动行为（heightOffsetLimit
    // 从第 0 帧就钉 0，不依赖 wrapper 的 SideEffect 覆盖）驱动 band 的 contentOffset ramp 与回弹玻璃。
    val scrollBehavior = rememberMiuixEnterAlwaysScrollBehavior()
    val scrollState = rememberScrollState()

    MyScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            // 两个玻璃面都采样 Scaffold 的全屏捕获，必须在 topBar 槽内读：MyScaffold 在 Miuix
            // Scaffold 外层提供 LocalLiquidGlassBackdrop，页面正文里读出来恒为 null。
            val glassBackdrop = LocalLiquidGlassBackdrop.current
            // 官方 isContentScrolled 语义：竖排滚动容器的偏移量作为 band 淡入信号
            // （scrollBehavior 的 offset ramp 之外的兜底信号）。
            val contentScrolled by remember { derivedStateOf { scrollState.value > 0 } }

            GlassTopAppBar(
                title = if (LocalMainTopBarTitleHidden.current) {
                    ""
                } else {
                    stringResource(R.string.my_page_title)
                },
                isContentScrolled = contentScrolled,
                expandable = false,
                progressiveBlur = true,
                backdrop = glassBackdrop,
                scrollBehavior = scrollBehavior,
                actions = {
                    // 与动态页同款：按钮自带材质并直接采样 Scaffold 捕获，不依赖 band 的采样门控，
                    // 静止态也保持磨砂胶囊。
                    GlassIconButton(
                        onClick = {
                            navigator.navigateDebounced(Destination.SettingsPage.Settings)
                        },
                        inheritTopBarMaterial = false,
                        backdrop = glassBackdrop,
                    ) {
                        Icon(
                            imageVector = AppIcons.SettingsOutline,
                            contentDescription = stringResource(R.string.title_settings),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
        bottomBar = bottomNavigationPlaceholder, // MainPage BottomNavBar placeholder
        bottomBarAtop = calculateMainNavigationSuiteType().isFloatingNavigationBar,
    ) { contentPaddings ->
        val account = LocalAccount.current

        // 捕获不需要页面自己再包一层：MyScaffold 的 content Box 已经把整页（含滚动节点与下拉
        // 容器）录入 glassBackdrop，ProvideRecordingBackdrop 让页面侧的 miuixLayerBackdrop 成为
        // no-op，所以这里直接放 PullToRefreshBox。
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = viewModel::onRefresh,
            contentPadding = contentPaddings,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // 官方 pageScrollModifiers 顺序：overScroll 外、nestedScroll 内
                    // （反了会让回弹先吃掉顶部下拉，顶栏模糊带闪没）。
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    // 滚动必须始终生效：旧代码在窗口足够高时跳过 verticalScroll，
                    // scrollState.value 恒 0，顶栏渐进模糊永远点不亮。
                    .verticalScroll(scrollState)
                    .padding(contentPaddings)
                    .padding(horizontal = UserPageHorizontalPadding)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                // 头部与统计卡共用同一组 account / isLoading 条件，合成一个 when：
                // 已登录 / 加载中 / 未登录三条分支各自产出同一棵 Compose 子树。
                when {
                    account != null -> {
                        UserHeader(
                            modifier = Modifier.clickable {
                                navigator.navigateDebounced(Destination.UserProfile(uid = account.uid))
                            },
                            userName = account.nickname ?: account.name,
                            // portrait 必须做 key：换号后头像 URL 不能沿用上一账号的缓存
                            avatar = remember(account.portrait) {
                                StringUtil.getAvatarUrl(account.portrait)
                            },
                            uid = account.uid,
                        )

                        StatCard(
                            modifier = Modifier.padding(top = 8.dp),
                            posts = account.posts,
                            fans = account.fans,
                            concerned = account.concerned,
                            onPostsClick = {
                                navigator.navigateDebounced(
                                    Destination.UserProfile(uid = account.uid, showPostsTab = true)
                                )
                            },
                            onFansClick = {
                                navigator.navigateDebounced(Destination.UserFansList(uid = account.uid))
                            },
                            onFollowClick = {
                                navigator.navigateDebounced(Destination.UserFollowList(uid = account.uid))
                            },
                        )
                    }

                    isLoading -> {
                        UserHeaderPlaceholder()
                        StatCardPlaceholder(modifier = Modifier.padding(top = 8.dp))
                    }

                    else -> {
                        LoginTipCard(onClick = { navigator.navigateDebounced(Destination.Login) })
                    }
                }

                SmallTitle(text = stringResource(R.string.my_section_content))
                Card(modifier = Modifier.fillMaxWidth()) {
                    MenuRow(
                        icon = SettingsTileIcons.Favorite,
                        iconColor = SettingsIconColors.Red,
                        text = stringResource(id = R.string.title_my_collect),
                        enabled = account != null,
                        onClick = { navigator.navigateDebounced(Destination.ThreadStore) },
                    )
                    MenuRow(
                        icon = SettingsTileIcons.History,
                        iconColor = SettingsIconColors.Blue,
                        text = stringResource(id = R.string.title_history),
                        onClick = { navigator.navigateDebounced(Destination.History) },
                    )
                    MenuRow(
                        icon = SettingsTileIcons.Service,
                        iconColor = SettingsIconColors.Orange,
                        text = stringResource(id = R.string.my_info_service_center),
                        enabled = account != null,
                        onClick = {
                            navigator.navigateDebounced(
                                Destination.WebView(
                                    initialUrl = "https://tieba.baidu.com/mo/q/hybrid-main-service/uegServiceCenter?cuid=${CuidUtils.getNewCuid()}&cuid_galaxy2=${CuidUtils.getNewCuid()}&cuid_gid=&timestamp=${System.currentTimeMillis()}&_client_version=${ClientVersion.TIEBA_V12.version}&nohead=1"
                                )
                            )
                        },
                    )
                    MenuRow(
                        icon = SettingsTileIcons.OkSign,
                        iconColor = SettingsIconColors.Green,
                        text = stringResource(id = R.string.title_oksign),
                        enabled = account != null,
                        onClick = { navigator.navigateDebounced(Destination.SettingsPage.OKSign) },
                    )
                }

                SmallTitle(text = stringResource(R.string.my_section_other))
                Card(modifier = Modifier.fillMaxWidth()) {
                    MenuRow(
                        icon = SettingsTileIcons.Account,
                        iconColor = SettingsIconColors.Blue,
                        text = stringResource(id = R.string.title_account_manage),
                        onClick = {
                            if (account != null) {
                                navigator.navigateDebounced(Destination.SettingsPage.AccountManage)
                            } else {
                                navigator.navigateDebounced(Destination.Login)
                            }
                        },
                    )
                    MenuRow(
                        icon = SettingsTileIcons.About,
                        iconColor = SettingsIconColors.Blue,
                        text = stringResource(id = R.string.my_info_about),
                        onClick = { navigator.navigateDebounced(Destination.SettingsPage.About) },
                    )
                }

                // 列表现在始终可滚动，剩余空间本来就在底部，不需要再用 weight 撑开
                // （scrollable Column 里 weight 拿不到有界高度）。
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
