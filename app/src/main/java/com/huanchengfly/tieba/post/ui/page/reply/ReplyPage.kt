package com.huanchengfly.tieba.post.ui.page.reply

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.clickableNoIndication
import com.huanchengfly.tieba.post.ui.miuix.AppIcons
import com.huanchengfly.tieba.post.ui.miuix.LocalLiquidGlassPopupBackdrop
import com.huanchengfly.tieba.post.ui.page.reply.ReplyViewModel.Companion.MAX_SELECTABLE_IMAGE
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.EmoticonInlineImage
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.utils.Emoticon
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.basic.Text as MiuixText

enum class ReplyType {
    NONE, //回贴
    TOPIC_THREAD, //发主题贴
}

/**
 * 回复输入面板的共享部件。
 *
 * 容器本体已统一到 [CommentInputSheet]（页面内浮层），原 `Destination.Reply` 导航页与
 * `ReplyPageBottomSheet` 已随路由一起移除，这里只保留被浮层复用的表情 / 图片面板与提示弹窗。
 */

@Composable
internal fun EmoticonPanel(
    modifier: Modifier = Modifier,
    emoticons: List<Emoticon>,
    onEmoticonClick: (Emoticon) -> Unit,
) {
    val emoSize = Sizes.Small

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = emoSize),
            modifier = Modifier.fillMaxWidth().overScrollVertical(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(emoticons) { emoticon ->
                EmoticonInlineImage(
                    modifier = Modifier.clickable { onEmoticonClick(emoticon) },
                    id = emoticon.id,
                    size = emoSize,
                    description = emoticon.name,
                )
            }
        }
    }
}

@Composable
internal fun ImagePanel(
    selectedImages: List<String>,
    onAddImageClicked: () -> Unit,
    onRemoveImage: (Int) -> Unit,
    isOriginImage: Boolean,
    onIsOriginImageChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconButtonBackground = MiuixTheme.colorScheme.primaryVariant
    val iconButtonContent = MiuixTheme.colorScheme.onPrimaryVariant

    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            itemsIndexed(selectedImages) { index, imageUri ->
                Box(
                    modifier = Modifier.fillMaxHeight().aspectRatio(1f),
                ) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = stringResource(id = R.string.desc_image),
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                    )

                    IconButton(
                        onClick = { onRemoveImage(index) },
                        modifier = Modifier.align(Alignment.TopEnd),
                        backgroundColor = iconButtonBackground,
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = stringResource(id = R.string.desc_remove_image),
                            tint = iconButtonContent,
                        )
                    }
                }
            }
            if (selectedImages.size < MAX_SELECTABLE_IMAGE) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .background(MiuixTheme.colorScheme.secondary)
                            .clickable(onClick = onAddImageClicked),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Add,
                            contentDescription = stringResource(id = R.string.desc_add_image),
                            modifier = Modifier.sizeIn(minWidth = 40.dp, minHeight = 40.dp),
                            tint = MiuixTheme.colorScheme.onSecondary
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .padding(vertical = 16.dp)
                .clickableNoIndication {
                    onIsOriginImageChange(!isOriginImage)
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                state = ToggleableState(isOriginImage),
                onClick = { onIsOriginImageChange(!isOriginImage) }
            )
            MiuixText(text = stringResource(id = R.string.origin_image))
        }
    }
}

private fun getDispatchUri(threadId: Long, postId: Long?): Uri {
    return if (postId != null) {
        Uri.parse("com.baidu.tieba://unidispatch/pb?obj_locate=comment_lzl_cut_guide&obj_source=wise&obj_name=index&obj_param2=chrome&has_token=0&qd=scheme&refer=tieba.baidu.com&wise_sample_id=3000232_2&hightlight_anchor_pid=${postId}&is_anchor_to_comment=1&comment_sort_type=0&fr=bpush&tid=${threadId}")
    } else {
        Uri.parse("com.baidu.tieba://unidispatch/pb?obj_locate=pb_reply&obj_source=wise&obj_name=index&obj_param2=chrome&has_token=0&qd=scheme&refer=tieba.baidu.com&wise_sample_id=3000232_2-99999_9&fr=bpush&tid=${threadId}")
    }
}

internal fun Context.launchOfficialApp(threadId: Long, postId: Long?) {
    val intent = Intent(Intent.ACTION_VIEW).setData(getDispatchUri(threadId, postId))
    val resolveInfos = packageManager
        .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        .filter { it.activityInfo.packageName != packageName }

    try {
        if (resolveInfos.isNotEmpty()) {
            startActivity(intent)
        } else {
            toastShort(R.string.toast_official_client_not_install)
        }
    } catch (_: ActivityNotFoundException) {
        toastShort(R.string.toast_official_client_not_install)
    }
}

@Composable
internal fun ReplyWarningDialog(
    modifier: Modifier = Modifier,
    dialogState: DialogState,
    onDismiss: () -> Unit,
    onLaunchOfficialApp: () -> Unit,
    onBack: () -> Unit,
) {
    GlassDialog(
        show = dialogState.show,
        onDismissRequest = { dialogState.show = false },
        onDismissFinished = onDismiss,
        // 回复浮层在宿主页面自己的 Scaffold 弹层里——renderInRootScaffold=true
        // 会把弹窗注册到主窗口渲染（垫在评论框下面）。false = 注册进当前页面 Scaffold。
        renderInRootScaffold = false,
        modifier = modifier,
        backdrop = LocalLiquidGlassPopupBackdrop.current,
        title = stringResource(id = R.string.title_dialog_reply_warning),
    ) {
        MiuixText(text = stringResource(id = R.string.message_dialog_reply_warning))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassDialogButton(
                onClick = {
                    dialogState.show = false
                    onLaunchOfficialApp()
                },
                modifier = Modifier.fillMaxWidth(),
                role = GlassDialogButtonRole.Primary,
            ) {
                MiuixText(
                    text = stringResource(id = R.string.button_official_client_reply),
                    style = MiuixTheme.textStyles.button,
                )
            }
            GlassDialogButton(
                onClick = { dialogState.show = false },
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiuixText(
                    text = stringResource(id = R.string.btn_continue_reply),
                    style = MiuixTheme.textStyles.button,
                )
            }
            GlassDialogButton(
                onClick = {
                    dialogState.show = false
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiuixText(
                    text = stringResource(id = R.string.btn_cancel_reply),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
    }
}
