package com.huanchengfly.tieba.post.ui.page.reply

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.LocalHabitSettings
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.miuix.AppIcons
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.reply.ReplyViewModel.Companion.MAX_SELECTABLE_IMAGE
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.StrongBox
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.EmoticonUtil
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.keyboardAnimationHeight
import com.huanchengfly.tieba.post.utils.keyboardMaxHeight
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 发主题贴时标题的最大字数。 */
private const val ThreadTitleMaxLength = 31

/**
 * 输入面板模式：软键盘与表情 / 图片面板互斥，只有一个能占据底部区域。
 *
 * - [NONE]：无面板，底部留白完全交给输入法
 * - [KEYBOARD]：已显式请求软键盘，底部留白同样由输入法接管
 * - [EMOJI] / [IMAGE]：固定高度面板，此时必须收起软键盘
 */
internal enum class InputPanelMode { NONE, KEYBOARD, EMOJI, IMAGE }

/**
 * 页面内、由页面状态驱动的评论 / 发主题贴输入浮层。
 *
 * 所有回复入口（帖子页主贴与楼层、楼中楼、发主题贴）都走这一个浮层，容器、圆角、拖拽手柄、
 * 键盘与面板互斥逻辑完全一致，不再有任何入口压入横向导航栈。
 *
 * 必须在 Miuix [top.yukonga.miuix.kmp.basic.Scaffold] 子树内调用。[viewModel] 请在宿主页面按
 * 回复目标创建（每个目标一个实例），草稿即随该实例常驻。
 */
@Composable
fun CommentInputSheet(
    show: Boolean,
    params: Destination.Reply,
    viewModel: ReplyViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val account = LocalAccount.current
    val curTbs = params.tbs ?: account?.tbs.orEmpty()
    val hideReplyWarning = LocalHabitSettings.current.hideReplyWarning
    val isTopicThread = viewModel.isTopicThread

    val isUploading by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isUploading,
        initial = false,
    )
    val isSending by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isSending,
        initial = false,
    )
    val isReplying by remember { derivedStateOf { isUploading || isSending } }
    val selectedImageList by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::selectedImageList,
        initial = persistentListOf(),
    )
    val isOriginImage by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isOriginImage,
        initial = false,
    )

    val pickMediasLauncher =
        rememberLauncherForActivityResult(PickMultipleVisualMedia(MAX_SELECTABLE_IMAGE)) { uris ->
            if (uris.isEmpty()) return@rememberLauncherForActivityResult
            viewModel.send(ReplyUiIntent.AddImage(uris.map { it.toString() }))
        }

    var fieldValue by remember { mutableStateOf(TextFieldValue("")) }
    var threadTitle by remember { mutableStateOf("") }
    var panelMode by remember { mutableStateOf(InputPanelMode.NONE) }
    val focusRequester = remember { FocusRequester() }
    val fieldInteraction = remember { MutableInteractionSource() }

    // 草稿：ViewModel 按回复目标常驻，误触关闭后重开同一目标会自动回填
    LaunchedEffect(params) {
        viewModel.getDraft()?.let { fieldValue = TextFieldValue(it.toString()) }
    }

    fun showKeyboard() {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    // 切到面板必须先收键盘；切回键盘则等键盘动画起来后再撤面板，避免两者叠在一起把内容顶出屏幕
    fun switchToPanel(target: InputPanelMode) {
        when {
            target == InputPanelMode.NONE || target == InputPanelMode.KEYBOARD -> {
                if (panelMode == InputPanelMode.EMOJI || panelMode == InputPanelMode.IMAGE) {
                    coroutineScope.launch {
                        showKeyboard()
                        delay(500)
                        panelMode = InputPanelMode.KEYBOARD
                    }
                } else {
                    panelMode = target
                }
            }

            target == panelMode -> switchToPanel(InputPanelMode.KEYBOARD)

            else -> {
                keyboardController?.hide()
                panelMode = target
            }
        }
    }

    val imeAnimatedHeight by keyboardAnimationHeight()
    val imeMaxHeight by keyboardMaxHeight()
    val isFloatingIme = imeMaxHeight <= Dp.Hairline
    val panelHeight = if (isFloatingIme) 250.dp else imeMaxHeight
    val isKeyboardMode = panelMode == InputPanelMode.NONE || panelMode == InputPanelMode.KEYBOARD
    val isImeVisible = imeAnimatedHeight > Dp.Hairline

    // 面板展开时点输入框不会再次触发焦点变化，所以改用“键盘重新升起”这个上升沿切回键盘
    var lastImeHeight by remember { mutableStateOf(Dp.Hairline) }
    LaunchedEffect(imeAnimatedHeight) {
        val rising = lastImeHeight <= Dp.Hairline && imeAnimatedHeight > Dp.Hairline
        lastImeHeight = imeAnimatedHeight
        if (rising && (panelMode == InputPanelMode.EMOJI || panelMode == InputPanelMode.IMAGE)) {
            panelMode = InputPanelMode.KEYBOARD
        }
    }

    LaunchedEffect(show) {
        if (!show) return@LaunchedEffect
        delay(100) // 等浮层入场动画启动后再抢焦点，避免首帧卡顿
        if (hideReplyWarning) showKeyboard()
    }

    viewModel.onEvent<CommonUiEvent.Toast> {
        Toast.makeText(context, it.message, it.length).show()
    }

    var waitUploadSuccessToSend by remember { mutableStateOf(false) }
    viewModel.onEvent<ReplyUiEvent.UploadSuccess> {
        if (!waitUploadSuccessToSend) return@onEvent
        waitUploadSuccessToSend = false
        viewModel.onSendReplyWithImage(it.resultList, threadTitle = threadTitle, curTbs = curTbs)
    }
    viewModel.onEvent<ReplyUiEvent.ReplySuccess> {
        if (it.expInc.isEmpty()) {
            context.toastShort(R.string.toast_add_thread_success_default)
        } else {
            context.toastShort(R.string.toast_reply_success, it.expInc)
        }
        viewModel.deleteDraft()
        onDismiss()
    }

    if (!hideReplyWarning) {
        var warningDismissed by rememberSaveable { mutableStateOf(false) }
        if (!warningDismissed) {
            val warningDialogState = rememberDialogState()
            if (warningDialogState.show) {
                ReplyWarningDialog(
                    dialogState = warningDialogState,
                    onDismiss = {
                        warningDismissed = true
                        showKeyboard()
                    },
                    onLaunchOfficialApp = {
                        context.launchOfficialApp(viewModel.threadId, viewModel.postId)
                    },
                    onBack = onDismiss,
                )
            }
            LaunchedEffect(Unit) {
                delay(AnimationConstants.DefaultDurationMillis.toLong())
                warningDialogState.show = true
            }
        }
    }

    StrongBox {
        BackHandler(enabled = panelMode == InputPanelMode.EMOJI || panelMode == InputPanelMode.IMAGE) {
            switchToPanel(InputPanelMode.KEYBOARD)
        }
    }

    val allowImages = params.postId == null || params.postId == 0L
    val canSend = fieldValue.text.isNotBlank() || selectedImageList.isNotEmpty()
    val topTitle = if (isTopicThread) {
        stringResource(R.string.title_thread)
    } else {
        stringResource(R.string.title_reply)
    }
    val replyHint = when {
        isTopicThread -> stringResource(R.string.tip_thread_content)
        params.replyUserName != null &&
            ((params.postId != null && params.postId != 0L) || (params.subPostId != null && params.subPostId != 0L)) ->
            stringResource(R.string.hint_reply, params.replyUserName)

        else -> stringResource(R.string.tip_reply)
    }

    OverlayBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        // 底部留白由内容根容器统一处理（见下方 Column），不叠加组件内置的 imePadding。
        defaultWindowInsetsPadding = false,
        // 面板内容不参与拖拽关闭，避免滚动表情时误触收起
        enableNestedScroll = false,
        // 留在当前页面自己的 Scaffold 弹层，分栏布局下不会盖到另一个窗格
        renderInRootScaffold = false,
        insideMargin = DpSize(0.dp, 0.dp),
        // 断点矩阵：Compact 贴满（窗口本身窄于 640dp），Medium / Expanded 居中限宽 640dp。
        sheetMaxWidth = 640.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 根容器统一吃输入法与导航栏留白：键盘可见时 WindowInsets.ime 已覆盖导航栏区域，
                // 只吃 ime；键盘收起（面板模式 / 未弹键盘）时补导航栏净空。两者二选一，
                // 避免 imePadding 与 navigationBarsPadding 叠加在键盘上方留出白边。
                .then(
                    if (isKeyboardMode && isImeVisible) {
                        Modifier.imePadding()
                    } else {
                        Modifier.navigationBarsPadding()
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = topTitle,
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Text(
                    text = fieldValue.text.length.toString(),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            if (isTopicThread) {
                TextField(
                    value = threadTitle,
                    onValueChange = {
                        if (it.length <= ThreadTitleMaxLength) threadTitle = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    label = stringResource(id = R.string.hint_thread_title),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }

            TextField(
                value = fieldValue,
                onValueChange = {
                    fieldValue = it
                    viewModel.updateDraft(it.text)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .focusRequester(focusRequester)
                    .onFocusChanged { if (it.isFocused) switchToPanel(InputPanelMode.KEYBOARD) },
                label = replyHint,
                useLabelAsPlaceholder = true,
                singleLine = false,
                minLines = 3,
                maxLines = 6,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                interactionSource = fieldInteraction,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { switchToPanel(InputPanelMode.EMOJI) },
                    modifier = Modifier.size(Sizes.Tiny),
                ) {
                    Icon(
                        imageVector = AppIcons.Smile,
                        contentDescription = stringResource(id = R.string.insert_emotions),
                    )
                }

                if (allowImages) {
                    IconButton(
                        onClick = { switchToPanel(InputPanelMode.IMAGE) },
                        modifier = Modifier.size(Sizes.Tiny),
                    ) {
                        BadgedBox(
                            badge = {
                                if (selectedImageList.isNotEmpty()) {
                                    Badge(
                                        containerColor = MiuixTheme.colorScheme.primary,
                                        contentColor = MiuixTheme.colorScheme.onPrimary,
                                        content = { Text(text = selectedImageList.size.toString()) },
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = AppIcons.ImageOutline,
                                contentDescription = stringResource(id = R.string.insert_photo),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isReplying) {
                    CircularProgressIndicator(size = Sizes.Tiny, strokeWidth = 2.dp)
                } else {
                    IconButton(
                        onClick = {
                            if (selectedImageList.isEmpty()) {
                                viewModel.onSendReply(threadTitle = threadTitle, curTbs = curTbs)
                            } else {
                                waitUploadSuccessToSend = true
                                viewModel.send(
                                    ReplyUiIntent.UploadImages(
                                        params.forumName,
                                        selectedImageList,
                                        isOriginImage,
                                    )
                                )
                            }
                        },
                        enabled = canSend,
                        modifier = Modifier.size(Sizes.Tiny),
                    ) {
                        Icon(
                            imageVector = AppIcons.Send,
                            contentDescription = stringResource(id = R.string.send_reply),
                        )
                    }
                }
            }

            when (panelMode) {
                InputPanelMode.EMOJI -> EmoticonPanel(
                    modifier = Modifier.height(panelHeight),
                    emoticons = viewModel.emoticons,
                    onEmoticonClick = { emoticon ->
                        val emoText = EmoticonUtil.inlineTextFormat(name = emoticon.name)
                        val start = fieldValue.selection.min
                        val end = fieldValue.selection.max
                        val text = fieldValue.text
                        fieldValue = TextFieldValue(
                            text = text.substring(0, start) + emoText + text.substring(end),
                            selection = TextRange(start + emoText.length),
                        )
                        viewModel.updateDraft(fieldValue.text)
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    },
                )

                InputPanelMode.IMAGE -> ImagePanel(
                    selectedImages = selectedImageList,
                    onAddImageClicked = {
                        pickMediasLauncher.launch(
                            PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemoveImage = { viewModel.send(ReplyUiIntent.RemoveImage(it)) },
                    isOriginImage = isOriginImage,
                    onIsOriginImageChange = {
                        viewModel.send(ReplyUiIntent.ToggleIsOriginImage(it))
                    },
                    modifier = Modifier.height(panelHeight),
                )

                // 键盘模式下的底部留白由根容器的 imePadding / navigationBarsPadding 接管
                InputPanelMode.NONE, InputPanelMode.KEYBOARD -> Unit
            }
        }
    }
}
