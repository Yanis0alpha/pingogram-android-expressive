package dev.kyralabs.pingogram.feature.chat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scrim
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.ui.component.rememberSelectionBack
import dev.kyralabs.pingogram.core.ui.preview.PingogramPreview
import dev.kyralabs.pingogram.core.ui.preview.PingogramPreviews
import dev.kyralabs.pingogram.core.ui.theme.predictiveBackScale
import dev.kyralabs.pingogram.core.ui.theme.sizes
import dev.kyralabs.pingogram.core.ui.theme.spacing
import dev.kyralabs.pingogram.feature.chat.R
import dev.kyralabs.pingogram.feature.chat.ui.content.Playback
import dev.kyralabs.pingogram.feature.chat.ui.content.downloadableFileId
import dev.kyralabs.pingogram.feature.chat.ui.preview.ChatPreviewData
import dev.kyralabs.pingogram.feature.chat.ui.privacy.PrivacyHiding
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import dev.kyralabs.pingogram.core.ui.R as UiR

/**
 * The floating actions of a long-pressed message (`REQUIREMENTS.md` FR-C6, FR-C7; `docs/DESIGN_SYSTEM.md` §6 "Message
 * actions"), so the message stays in view as they open: the [message] lifted where it was ([anchor]) over a [Scrim],
 * with the conversation behind it blurred ([blurBehindMenu], API 31+), its quick reactions above it and its actions
 * below.
 *
 * - **Reactions**: a pill of the quick reactions ([ReactionToggleButton]s, which morph when chosen), scrolling
 *   sideways where they do not fit, ending in the medium icon button that opens the reactions picker
 *   ([MoreReactionsButton]) in a bottom sheet over the menu ([MessageActionsBottomSheet]).
 * - **Menu**: Material 3 Expressive menu groups ([DropdownMenuGroup], [MenuDefaults.groupShape] and
 *   [MenuDefaults.itemShape]): the everyday actions, then reporting and deleting in `error` in a group of their own.
 *   The groups sit in this overlay rather than in a `DropdownMenuPopup` window, so that the message, its reactions and
 *   its menu move as one and the predictive back gesture reaches them.
 * - Reactions avoid the fixed bubble and the toolbar replaces the composer visually.
 * - **Text**: a second long press on the lifted message selects its text ([SelectionContainer]), which the platform's
 *   text toolbar copies; where the user may reply to it, the toolbar's "Quote" replies quoting the selection
 *   ([LiftedText]).
 * - **Motion**: the scrim and the blur fade in on the default effects spring as the reactions and the menu grow from
 *   the bubble on the fast spatial spring. A reaction or an action, a tap on the scrim and back fade them out (the
 *   message returning to its place), then send their event; the back gesture is predictive, shrinking them to 90%
 *   ([predictiveBackScale]).
 *
 * Its touch path only: screen readers that explore by touch and short windows get the bottom sheet
 * ([MessageLiftState.lift]).
 */
@Suppress("LongParameterList") // The actions, where the message was and its side, the lift, events, the message.
@Composable
internal fun MessageActionsMenu(
    sheet: MessageActionsSheet,
    anchor: LiftAnchor,
    isOutgoing: Boolean,
    lift: MessageLiftState,
    onEvent: (ChatEvent) -> Unit,
    modifier: Modifier = Modifier,
    message: @Composable () -> Unit,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val scope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.motionScheme
    val motion = remember(lift, scope) { MenuMotion(lift, scope, motionScheme) }
    LaunchedEffect(motion) { motion.open() }
    // However the menu leaves (its own close, or the actions closing elsewhere), nothing stays lifted or blurred.
    DisposableEffect(lift) { onDispose { lift.clear() } }
    val close: (ChatEvent) -> Unit = remember(motion) { { event -> motion.close { currentOnEvent(event) } } }
    val back = rememberSelectionBack(enabled = !motion.closing) { close(ChatEvent.DismissMessageActions) }
    val alignEnd = isOutgoing
    val endIsRight = LocalLayoutDirection.current == LayoutDirection.Ltr
    val originX = if (alignEnd == endIsRight) 1f else 0f
    var more by remember(sheet.messageId) { mutableStateOf(false) }
    val focus = rememberMenuFocus(lift)
    Box(modifier.fillMaxSize().menuFocus(focus) { close(ChatEvent.DismissMessageActions) }) {
        Scrim(
            contentDescription = stringResource(R.string.message_actions_close),
            onClick = { close(ChatEvent.DismissMessageActions) },
            alpha = { lift.visibility },
        )
        MenuLayout(
            anchor = anchor,
            alignRight = alignEnd == endIsRight,
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(MaterialTheme.spacing.small)
                    .predictiveBackScale { back.value },
        ) {
            Box(Modifier.popIn(motion, lift, TransformOrigin(originX, 1f))) {
                if (sheet.reactions.isNotEmpty() || sheet.picker != null) {
                    ReactionsBar(
                        sheet = sheet,
                        entrance = { lift.visibility },
                        onReaction = { close(ChatEvent.ToggleReaction(sheet.reactionsMessageId, it.label)) },
                        onMore = { currentOnEvent(ChatEvent.ExpandReactions) },
                    )
                }
            }
            LiftedText(sheet, onQuote = { close(it) }, content = message)
            ActionToolbar(
                actions = sheet.actions,
                onAction = { close(it.eventFor(sheet)) },
                onMore = { more = true },
                modifier = Modifier.popIn(motion, lift, TransformOrigin(0.5f, 1f)),
            )
        }
    }
    if (more || (sheet.showsPicker && sheet.picker != null)) {
        MessageActionsBottomSheet(sheet, onEvent = { event ->
            if (more && event == ChatEvent.CollapseReactions && !sheet.showsPicker) more = false
            else onEvent(event)
        }, onClose = close)
    }
}

/**
 * The lifted message in a [SelectionContainer], scrolling where it is taller than its room. Where [sheet] offers
 * replying, its text selection's menu (the platform's text toolbar) offers "Quote" after its own items, which goes to
 * [onQuote] as [ReplyEvent.Quote] with what is selected, read as the menu opens.
 */
@Composable
private fun LiftedText(
    sheet: MessageActionsSheet,
    onQuote: (ReplyEvent) -> Unit,
    content: @Composable () -> Unit,
) {
    val selection = rememberSelectionState()
    val canQuote = MessageAction.Reply in sheet.actions
    val quoteLabel = stringResource(R.string.quote_action)
    val currentOnQuote by rememberUpdatedState(onQuote)
    val messageId = sheet.messageId
    val quote =
        if (canQuote) {
            Modifier.appendTextContextMenuComponents {
                val selected = selection.selectedTexts.map { it.text }
                if (selected.any { it.isNotBlank() }) {
                    item(QuoteMenuKey, quoteLabel, R.drawable.ic_format_quote) {
                        close()
                        currentOnQuote(ReplyEvent.Quote(messageId, selected))
                    }
                }
            }
        } else {
            Modifier
        }
    SelectionContainer(
        state = selection,
        modifier = Modifier.verticalScroll(rememberScrollState()).testTag(LIFTED_MESSAGE_TAG).then(quote),
        content = content,
    )
}

/** The key of "Quote" in the lifted text's selection menu. */
private data object QuoteMenuKey

/**
 * The bubble of the open [actions] in [items] where a long press lifted it for the floating menu
 * ([MessageLiftState.anchor]), decided once as they open: not when they open at the reactions picker (a bubble's
 * "+N"), nor for a message no longer in the list, whose actions then show in their sheet.
 */
@Composable
internal fun liftedBubble(
    actions: MessageActionsSheet?,
    items: List<ChatItem>?,
    lift: MessageLiftState,
): ChatItem.Bubble? {
    val id = actions?.messageId
    val lifted = remember(id) { actions != null && !actions.showsPicker && lift.anchor?.messageId == id }
    return items.takeIf { lifted }?.firstOrNull { it is ChatItem.Bubble && it.id == id } as? ChatItem.Bubble
}

/**
 * The lifted copy of [bubble], as the list shows it (its file and uploads from [transfers], its [playback]); nothing
 * in it acts but the text selection around it, and, while the privacy screen hides it ([privacy], FR-X25), the tap
 * that shows it, as on its row.
 */
@Composable
internal fun LiftedBubble(
    bubble: ChatItem.Bubble,
    transfers: ChatTransfers,
    playback: MessagePlayback?,
    resources: BubbleResources,
    privacy: PrivacyHiding = PrivacyHiding.None,
) {
    val transferStates = transfers.collect()
    val fileState = transferStates.fileState(bubble.content.downloadableFileId)
    val bubblePlayback = playback?.takeIf { it.messageId == bubble.id }?.playback ?: Playback.Stopped
    BubbleRowContent(
        bubble = bubble,
        fileState = fileState,
        playback = bubblePlayback,
        resources = resources,
        onEvent = {},
        uploads = transferStates.uploadsOf(bubble),
        isSelected = false,
        modifier = Modifier.fillMaxWidth(),
        privacy = privacy,
    )
}

/** Keep the bubble at its window coordinates, even if only part of it is visible. */
@Composable
private fun MenuLayout(
    anchor: LiftAnchor,
    alignRight: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gap = MaterialTheme.spacing.small
    Layout(content, modifier) { measurables, constraints ->
        val (barMeasurable, messageMeasurable, menuMeasurable) = measurables
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gapPx = gap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val bar = barMeasurable.measure(loose)
        val barSpace = if (bar.height > 0) bar.height + gapPx else 0
        val anchorWidth = anchor.bounds.width.roundToInt()
        val menu = menuMeasurable.measure(loose)
        val message = messageMeasurable.measure(Constraints(anchorWidth, anchorWidth, 0, maxOf(height, anchor.bounds.height.roundToInt())))
        layout(width, height) {
            val origin = coordinates?.positionInWindow() ?: Offset.Zero
            val left = (anchor.bounds.left - origin.x).roundToInt()
            val top = (anchor.bounds.top - origin.y).roundToInt()
            val toolbarTop = height - menu.height
            val below = top + message.height + gapPx
            val reactionTop = when {
                top >= barSpace -> top - barSpace
                below + barSpace <= toolbarTop -> below
                else -> 0
            }

            fun x(childWidth: Int): Int {
                val aligned = if (alignRight) left + anchorWidth - childWidth else left
                return aligned.coerceIn(0, (width - childWidth).coerceAtLeast(0))
            }
            message.place(left, top)
            bar.place(x(bar.width), reactionTop.coerceIn(0, (toolbarTop - barSpace).coerceAtLeast(0)))
            menu.place((width - menu.width) / 2, toolbarTop)
        }
    }
}

/** The quick reactions in a pill of the menu's color, scrolling sideways, then the button that opens the picker. */
@Composable
private fun ReactionsBar(
    sheet: MessageActionsSheet,
    entrance: () -> Float,
    onReaction: (ReactionOption) -> Unit,
    onMore: () -> Unit,
) {
    val spacing = MaterialTheme.spacing
    val style = rememberReactionButtonStyle()
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = MenuDefaults.ShadowElevation,
    ) {
        Row(
            modifier = Modifier.padding(spacing.extraSmall),
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            ) {
                sheet.reactions.forEachIndexed { index, reaction ->
                    ReactionToggleButton(
                        modifier = Modifier.graphicsLayer {
                            val progress = (entrance() * 1.4f - index.coerceAtMost(5) * 0.08f).coerceIn(0f, 1f)
                            alpha = progress
                            scaleX = 0.75f + progress * 0.25f
                            scaleY = scaleX
                        },
                        reaction = reaction,
                        picture = sheet.pictureOf(reaction.label),
                        style = style,
                        onToggle = { onReaction(reaction) },
                    )
                }
            }
            if (sheet.picker != null) MoreReactionsButton(onMore)
        }
    }
}

/** Keep common permitted actions in reach; all others remain available in the full sheet. */
@Composable
private fun ActionToolbar(
    actions: ImmutableList<MessageAction>,
    onAction: (MessageAction) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier,
) {
    val quick = remember(actions) {
        listOf(MessageAction.Reply, MessageAction.Copy, MessageAction.Forward, MessageAction.Edit, MessageAction.Select)
            .filter { it in actions }.take(4)
    }
    Surface(
        modifier = modifier.testTag(MESSAGE_ACTIONS_TAG),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 4.dp,
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState())) {
                quick.forEach { action ->
                    FilledTonalIconButton(
                        onClick = { onAction(action) },
                        modifier = Modifier.testTag("message_action_${action.name}"),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(painterResource(action.icon), stringResource(action.label))
                    }
                }
            }
            FilledTonalIconButton(onClick = onMore, shapes = IconButtonDefaults.shapes()) {
                Icon(painterResource(UiR.drawable.ic_more_vert), stringResource(R.string.chat_more_options))
            }
        }
    }
}

/** Grows from [origin] on the [motion]'s pop and fades with the [lift]'s visibility, in the draw phase. */
private fun Modifier.popIn(
    motion: MenuMotion,
    lift: MessageLiftState,
    origin: TransformOrigin,
): Modifier =
    graphicsLayer {
        val scale = motion.pop.value
        scaleX = scale
        scaleY = scale
        alpha = lift.visibility
        transformOrigin = origin
    }

/** Fade the composer and overlay reciprocally without translating the bubble. */
@Stable
private class MenuMotion(
    private val lift: MessageLiftState,
    private val scope: CoroutineScope,
    private val motionScheme: MotionScheme,
) {
    val pop = Animatable(POP_FROM)
    var closing by mutableStateOf(false)
        private set

    private var fade: Job? = null

    fun open() {
        fade = scope.launch { fadeTo(1f, motionScheme.defaultEffectsSpec()) }
        scope.launch { pop.animateTo(1f, motionScheme.fastSpatialSpec()) }
    }

    fun close(then: () -> Unit) {
        if (closing) return
        closing = true
        fade?.cancel()
        scope.launch {
            fadeTo(0f, motionScheme.fastEffectsSpec())
            then()
        }
    }

    private suspend fun fadeTo(
        target: Float,
        spec: AnimationSpec<Float>,
    ) = animate(lift.visibility, target, animationSpec = spec) { value, _ -> lift.visibility = value }
}

/** The floating menu of the user's own message 6 in the private chat, lifted from the middle of the window. */
@PingogramPreviews
@Composable
private fun MessageActionsMenuPreview() {
    PingogramPreview {
        val density = LocalDensity.current
        val window = LocalWindowInfo.current.containerSize
        val spacing = MaterialTheme.spacing
        val sizes = MaterialTheme.sizes
        val lift =
            remember(density, window) {
                with(density) {
                    val left = spacing.medium.toPx()
                    val bounds =
                        Rect(
                            offset = Offset(left, sizes.illustrationMaxSize.toPx()),
                            size = Size(window.width - 2 * left, sizes.headlineBadge.toPx()),
                        )
                    MessageLiftState(LiftAnchor(ChatPreviewData.ownMessageActions.messageId, bounds)).apply {
                        visibility = 1f
                    }
                }
            }
        ChatScreen(state = ChatPreviewData.ownActionsSheet, onEvent = {}, onBack = {}, lift = lift)
    }
}

/** How small the reactions and the menu start, of their size. */
private const val POP_FROM = 0.8f

/** The lifted copy of the message, for tests. */
internal const val LIFTED_MESSAGE_TAG = "lifted_message"

/** The actions' scrolling column, in the menu and the sheet alike: the benchmarks scroll it to "Delete". */
internal const val MESSAGE_ACTIONS_TAG = "message_actions"
