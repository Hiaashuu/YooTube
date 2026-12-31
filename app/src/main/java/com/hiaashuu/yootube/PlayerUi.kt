package com.hiaashuu.yootube

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.exp
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW

internal val StageTopGap = 0.dp

private const val TitleMaxLines = 3

private const val StatusBlackFromUp = 0.25f

private const val StatusBlackEnd = 0.9f
internal val StageSideGap = 0.dp
internal val StageRadius = 0.dp
internal val MiniHeight = 70.dp
internal val MiniRadius = 24.dp
internal val MiniThumbStart = 7.dp
internal val MiniThumbWidth = 92.dp
internal val MiniThumbHeight = 52.dp
internal val MiniThumbRadius = 17.dp

internal const val StageMinAspect = 0.8f
internal const val StageMaxAspect = 2.4f

internal const val StageMaxHeightShare = 0.6f

private const val DetailsFadeStart = 0.55f

sealed interface PlayerLayout {

    data object Phone : PlayerLayout

    data class Tablet(val moreWidth: Dp) : PlayerLayout

    data class Book(val foldX: Dp) : PlayerLayout
}

@Composable
fun PlayerScreen(
    state: PlayerState,
    morph: PlayerMorph,
    onOpen: (VideoItem) -> Unit,
    onCollapse: () -> Unit,
    onFullscreen: () -> Unit,

    bottomClearance: androidx.compose.ui.unit.Dp,

    layout: PlayerLayout = PlayerLayout.Phone,

    statusBleed: Dp = 0.dp,

    barBusy: Boolean = false,
) {
    val c = MaterialTheme.colorScheme
    val item = state.current ?: return

    val interactive = state.expanded || morph.dragging

    DisposableEffect(morph) { onDispose { morph.settle(0f, reducedMotion = false) } }
    val showDetails by remember { derivedStateOf { state.expanded || morph.dragging || morph.progress.value > DetailsFadeStart } }
    val details = state.details
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var descriptionOpen by remember(item.id) { mutableStateOf(false) }

    val reduced = rememberReducedMotion()
    val fold = remember { Animatable(if (AudioOnly.enabled) 1f else 0f) }
    LaunchedEffect(AudioOnly.enabled) {
        val target = if (AudioOnly.enabled) 1f else 0f
        if (reduced) fold.snapTo(target) else fold.animateTo(target, spring(dampingRatio = 1f, stiffness = 260f, visibilityThreshold = 0.0005f))
    }

    val blackStatus = {
        val g = morph.geometry

        val start = if (g == null) StatusBlackFromUp else ((g.miniThumb.top - g.screen.height * (1f - StatusBlackFromUp)) / (g.miniThumb.top - g.stage.top))
        ramp(morph.progress.value, start.coerceIn(0f, StatusBlackEnd - 0.1f), StatusBlackEnd) * (1f - fold.value)
    }
    LaunchedEffect(Unit) { snapshotFlow { blackStatus() > 0.5f }.collect { StatusBarOverVideo.on = it } }
    DisposableEffect(Unit) { onDispose { StatusBarOverVideo.on = false } }

    val pageColor = c.surface
    val miniColor = c.surfaceContainerHighest

    LaunchedEffect(item.id) { Ambient.clear() }
    LaunchedEffect(state.expanded, Ambient.on, AudioOnly.enabled) {
        Ambient.sampling = Ambient.on && state.expanded && !AudioOnly.enabled
        if (!Ambient.sampling) return@LaunchedEffect
        try {
            while (true) {
                if (Ambient.image == null) Ambient.sampleNow()
                kotlinx.coroutines.delay(2_000)
            }
        } finally {
            Ambient.sampling = false
        }
    }
    Box(
        Modifier
            .fillMaxSize()

            .graphicsLayer {
                val g = morph.geometry ?: return@graphicsLayer
                val p = morph.progress.value

                val full = Rect(Offset.Zero, size)
                val frame = Rect(
                    lerpF(g.miniCard.left, full.left, p), lerpF(g.miniCard.top, full.top, p),
                    lerpF(g.miniCard.right, full.right, p), lerpF(g.miniCard.bottom, full.bottom, ramp(p, 0.3f)),
                )
                shape = RoundRectClip(frame, lerpF(g.miniRadius, 0f, p.coerceIn(0f, 1f)))
                clip = true
            }
            .drawBehind {
                val p = morph.progress.value

                drawRect(lerpColor(miniColor, pageColor, ramp(p, 0f, 0.6f)))
            }

            .then(if (interactive) Modifier.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } } else Modifier),
    ) {
        ActionMessage(state, Modifier.align(Alignment.BottomCenter).zIndex(1f).padding(bottom = bottomClearance + 8.dp))
        UpNextPill(
            state = state,
            suppressed = barBusy || state.sheet != null || state.actionMessage != null || !state.expanded || morph.dragging,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(1f)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomClearance + 8.dp),
        )

        val listLook = Modifier.graphicsLayer {
            val p = morph.progress.value

            alpha = if (p < 1f && state.sheet.isPanel) 0f else ramp(p, DetailsFadeStart)
            val g = morph.geometry
            translationY = if (g != null) lerpF(g.miniThumb.bottom - g.stage.bottom, 0f, p) else 0f
        }
        @Composable
        fun DetailsList(modifier: Modifier) = LazyColumn(
            modifier = modifier.nestedScroll(morph.nestedScroll).then(listLook),
            contentPadding = PaddingValues(bottom = bottomClearance + 16.dp),
        ) {

            item(key = "stuck") { StuckNote(state, Modifier.padding(horizontal = 16.dp)) }
            item(key = "info") {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(18.dp))

                        val titleStyle = LocalTextStyle.current.merge(
                            androidx.compose.ui.text.TextStyle(
                                fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp, lineHeight = 26.sp, letterSpacing = (-0.6).sp,
                            ),
                        )
                        val titleMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

                        val shownTitle = state.translatedTitle ?: item.title
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val chevron = 30.dp
                            val long = remember(shownTitle, constraints.maxWidth, titleStyle) {
                                titleMeasurer.measure(
                                    shownTitle, titleStyle,
                                    constraints = androidx.compose.ui.unit.Constraints(maxWidth = constraints.maxWidth),
                                ).lineCount > TitleMaxLines
                            }
                            if (!long) {
                                Text(shownTitle, style = titleStyle)
                            } else {
                                val turn by animateFloatAsState(if (descriptionOpen) 180f else 0f, label = "titleChevron")
                                Row(
                                    Modifier.fillMaxWidth().pressable(pressedScale = 0.98f) { descriptionOpen = !descriptionOpen },
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        shownTitle, style = titleStyle, modifier = Modifier.weight(1f).animateContentSize(),
                                        maxLines = if (descriptionOpen) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        Icons.Rounded.ExpandMore,
                                        contentDescription = stringResource(if (descriptionOpen) R.string.player_description_less else R.string.player_description_more),
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 4.dp, top = 1.dp).size(chevron - 4.dp).graphicsLayer { rotationZ = turn },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val upcoming = state.upcoming

                        val liveWatching = if (state.isLive) (state.liveChat.watching.takeIf { it >= 0 } ?: details?.item?.views ?: item.views).takeIf { it >= 0 }?.let { watchingLine(it) } else null
                        val stats = when {

                            upcoming != null -> listOfNotNull(
                                scheduledLine(upcoming.startsAt),
                                item.views.takeIf { it > 0 }?.let { waitingLine(it) },
                            ).joinDots()

                            state.isLive -> listOfNotNull(
                                liveWatching,
                                details?.liveSince?.let { liveSinceLine(it) },
                                details?.likes?.takeIf { it > 0 }?.let { plural(R.plurals.player_likes, compactQuantity(it), formatCount(it)) },
                            ).joinDots()
                            else -> listOfNotNull(
                                item.views.takeIf { it >= 0 }?.let { viewsLine(it) },
                                displayAge(item.uploaded)?.ifBlank { null },
                                details?.likes?.takeIf { it > 0 }?.let { plural(R.plurals.player_likes, compactQuantity(it), formatCount(it)) },
                            ).joinDots()
                        }
                        val hasDescription = !details?.description?.text.isNullOrBlank()

                        val more = if (hasDescription) stringResource(if (descriptionOpen) R.string.player_description_less else R.string.player_description_more) else null
                        Text(
                            androidx.compose.ui.text.buildAnnotatedString {

                                val lead = liveWatching?.takeIf { stats.startsWith(it) }.orEmpty()
                                if (lead.isNotEmpty()) withStyle(androidx.compose.ui.text.SpanStyle(color = LiveRed, fontWeight = FontWeight.ExtraBold)) { append(lead) }
                                append(stats.removePrefix(lead))
                                if (more != null) {
                                    append("  ")
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = c.onSurface, fontWeight = FontWeight.ExtraBold)) { append(more) }
                                }
                            },
                            modifier = if (hasDescription) Modifier.pressable(pressedScale = 0.98f) { descriptionOpen = !descriptionOpen } else Modifier,
                            color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        )
                        if (descriptionOpen && details != null) {
                            val translated = state.translatedDescription
                            DescriptionText(
                                if (translated != null) Description(translated) else details.description,
                                state,
                                Modifier.padding(top = 10.dp),
                            )
                            CopyAction(translated ?: details.description.text)
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val openChannel = LocalChannelOpener.current
                            val channelUrl = details?.item?.channelUrl ?: item.channelUrl

                            Row(
                                Modifier.weight(1f).pressable(enabled = channelUrl != null, pressedScale = 0.97f) { channelUrl?.let(openChannel) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                            ChannelAvatar(details?.item?.avatar ?: item.avatar, item.channel, size = 46)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.channel, modifier = Modifier.channelMarquee(), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                details?.subscribers?.takeIf { it > 0 }?.let {
                                    Text(subscribersLine(it), color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            }
                            state.accountState?.let { account ->
                                val subscribed = account.subscribed ?: return@let
                                val channelId = account.channelId ?: channelUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }
                                SubscribeWithBell(
                                    subscribed,
                                    channel = channelId?.let { BellChannel(it, item.channel.ifBlank { null }, details?.item?.avatar ?: item.avatar) },
                                    onSubscribe = state::toggleSubscribe,
                                    onMessage = { state.actionMessage = it },
                                )
                            }
                        }
                        if (upcoming != null) {

                            NotifyMeButton(item, upcoming.startsAt, onMessage = { state.actionMessage = it })
                        } else {

                        PlayerActions(state)
                        QueueCard(state, onOpen = { state.sheet = PlayerSheet.Queue })

                        LiveChatCard(state.liveChat, onOpen = { state.sheet = PlayerSheet.Chat })

                        if (layout == PlayerLayout.Phone && !(state.liveChat.entry != null && state.comments.disabled)) {
                            CommentsCard(state.comments, onOpen = { state.sheet = PlayerSheet.Comments })
                        }
                        }
                    }
            }
            if (layout == PlayerLayout.Phone) {

                    val related = state.related.filterNot { FeedFilters.blocksChannel(it) || Dismissed.hides(it) }
                    if (related.isNotEmpty()) {
                        item(key = "moreTitle") { SectionTitle(stringResource(R.string.player_more_videos)) }
                        items(related, key = { "rel-" + it.id }) { video ->

                            SwipeVideo(video, Modifier.padding(horizontal = 20.dp), inset = VideoRowInset, corner = VideoRowCorner) {
                                VideoRow(video, onClick = { onOpen(video) })
                            }
                        }
                    } else if (state.relatedLoading) {
                        item(key = "relatedLoading") {
                            Box(Modifier.fillMaxWidth().padding(top = 40.dp), Alignment.Center) {
                                GoogleExpressiveLoadingIndicator(size = 42.dp, contained = true)
                            }
                        }
                    } else if (state.relatedError != null) {
                        item(key = "relatedError") {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(state.relatedError.orEmpty(), color = c.onSurfaceVariant, fontSize = 13.5.sp, lineHeight = 18.sp)
                                FilterPill(stringResource(R.string.video_try_again), selected = false) { state.retryRelated() }
                            }
                        }
                    } else if (state.current?.upcoming != true && state.details != null) {
                        item(key = "relatedEmpty") {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(stringResource(R.string.video_drawer_empty), color = c.onSurfaceVariant, fontSize = 13.5.sp)
                                FilterPill(stringResource(R.string.video_try_again), selected = false) { state.retryRelated() }
                            }
                        }
                    }
            } else {
                inlineComments(state.comments)
            }
        }
        when (layout) {
            PlayerLayout.Phone -> Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(top + StageTopGap))

                VideoStage(state, morph, fold, onCollapse, onFullscreen, interactive)

                if (!showDetails) Spacer(Modifier.weight(1f)) else DetailsList(Modifier.weight(1f))
            }

            is PlayerLayout.Tablet -> Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f)) {
                    Spacer(Modifier.height(top + StageTopGap))
                    VideoStage(state, morph, fold, onCollapse, onFullscreen, interactive)
                    if (!showDetails) Spacer(Modifier.weight(1f)) else DetailsList(Modifier.weight(1f))
                }
                if (showDetails) {
                    MoreVideosColumn(
                        state, onOpen,

                        contentPadding = PaddingValues(top = top + 4.dp, bottom = bottomClearance + 16.dp),
                        modifier = Modifier.width(layout.moreWidth).fillMaxHeight().then(listLook),
                    )
                }
            }

            is PlayerLayout.Book -> Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(top + StageTopGap))
                VideoStage(state, morph, fold, onCollapse, onFullscreen, interactive)
                if (!showDetails) Spacer(Modifier.weight(1f)) else Row(Modifier.weight(1f)) {
                    DetailsList(Modifier.width(layout.foldX))
                    MoreVideosColumn(
                        state, onOpen,

                        contentPadding = PaddingValues(bottom = bottomClearance + 16.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight().then(listLook),
                    )
                }
            }
        }

        val vignette = remember(pageColor) { vignetteBrush(pageColor, opaqueAtTop = false) }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottom + 130.dp)
                .graphicsLayer { alpha = ramp(morph.progress.value, DetailsFadeStart) }
                .drawBehind { drawRect(vignette) },
        )

        if (interactive) BottomGestureGuard(Modifier.align(Alignment.BottomCenter))

        MorphingMiniDetails(state, morph)

        LaunchedEffect(showDetails) { if (!showDetails && state.sheet.isPanel) state.sheet = null }
        if (state.sheet.isPanel && showDetails) {

            val restTop = morph.geometry?.let { g -> with(LocalDensity.current) { g.stage.bottom.toDp() } + 10.dp } ?: panelRestTop(state)
            Box(
                when (layout) {
                    is PlayerLayout.Book -> Modifier.fillMaxHeight().width(layout.foldX)
                    is PlayerLayout.Tablet -> Modifier.fillMaxSize().padding(end = layout.moreWidth)
                    PlayerLayout.Phone -> Modifier.fillMaxSize()
                }
                    .graphicsLayer {
                    val p = morph.progress.value
                    alpha = ramp(p, DetailsFadeStart)
                    val g = morph.geometry
                    translationY = if (g != null) lerpF(g.miniThumb.bottom - g.stage.bottom, 0f, p) else 0f
                },
            ) {
                when (state.sheet) {
                    PlayerSheet.Transcript -> TranscriptPanel(state, partialTop = restTop, onClose = { state.sheet = null })
                    PlayerSheet.Chat -> LiveChatPanel(state.liveChat, partialTop = restTop, onClose = { state.sheet = null })
                    else -> CommentsPanel(state.comments, partialTop = restTop, onClose = { state.sheet = null })
                }
            }
        }
    }

    Box(
        Modifier
            .layout { measurable, constraints ->

                val bleed = statusBleed.roundToPx()
                val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + bleed, maxWidth = constraints.maxWidth + bleed))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
            }
            .height(top)
            .graphicsLayer { alpha = blackStatus() }
            .background(Color.Black),
    )
}

@Composable
private fun MoreVideosColumn(state: PlayerState, onOpen: (VideoItem) -> Unit, contentPadding: PaddingValues, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val related = state.related.filterNot { FeedFilters.blocksChannel(it) || Dismissed.hides(it) }
    val channel = state.current?.channel.orEmpty()
    val fromChannel = remember(related, channel) { related.filter { channel.isNotBlank() && it.channel == channel } }

    var filter by remember(state.current?.id) { mutableIntStateOf(0) }
    val shown = when (filter) {
        1 -> fromChannel
        2 -> related.filter { it !in fromChannel }
        else -> related
    }
    LazyColumn(modifier, contentPadding = contentPadding) {
        item(key = "title") { SectionTitle(stringResource(R.string.player_more_videos)) }
        if (fromChannel.isNotEmpty() && fromChannel.size < related.size) item(key = "filters") {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPill(stringResource(R.string.player_more_all), filter == 0) { filter = 0 }
                FilterPill(stringResource(R.string.player_more_from, channel), filter == 1) { filter = 1 }
                FilterPill(stringResource(R.string.player_more_related), filter == 2) { filter = 2 }
            }
        }
        items(shown, key = { "more-" + it.id }) { video ->
            SwipeVideo(video, Modifier.padding(horizontal = 16.dp), inset = VideoRowInset, corner = VideoRowCorner) {
                VideoRow(video, onClick = { onOpen(video) })
            }
        }
        if (related.isEmpty() && state.relatedLoading) item(key = "relatedLoading") {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp), Alignment.Center) {
                GoogleExpressiveLoadingIndicator(size = 42.dp, contained = true)
            }
        }
        if (related.isEmpty() && !state.relatedLoading && state.relatedError != null) item(key = "relatedError") {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(state.relatedError.orEmpty(), color = c.onSurfaceVariant, fontSize = 13.5.sp, lineHeight = 18.sp)
                FilterPill(stringResource(R.string.video_try_again), selected = false) { state.retryRelated() }
            }
        }
        if (related.isEmpty() && !state.relatedLoading && state.relatedError == null && state.current?.upcoming != true && state.details != null) item(key = "relatedEmpty") {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.video_drawer_empty), color = c.onSurfaceVariant, fontSize = 13.5.sp)
                FilterPill(stringResource(R.string.video_try_again), selected = false) { state.retryRelated() }
            }
        }
    }
}

@Composable
internal fun FilterPill(text: String, selected: Boolean, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) c.primary else c.surfaceContainerHigh, label = "filterPill")
    val ink by animateColorAsState(if (selected) c.onPrimary else c.onSurfaceVariant, label = "filterInk")
    Box(
        Modifier.height(36.dp).pressable(onLongClick = onLongClick, onClick = onClick).clip(RoundedCornerShape(18.dp)).background(bg).padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun panelRestTop(state: PlayerState): Dp {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    return top + StageTopGap + (screenW - StageSideGap * 2) / state.stageAspect + 10.dp
}

@Composable
private fun VideoStage(state: PlayerState, morph: PlayerMorph, fold: Animatable<Float, *>, onCollapse: () -> Unit, onFullscreen: () -> Unit, interactive: Boolean) {
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()

    val aspect by animateFloatAsState(
        state.stageAspect,
        if (reduced) snap() else spring(dampingRatio = 1f, stiffness = 380f),
        label = "stageAspect",
    )
    val pullUp = remember { Animatable(0f) }
    val pullDistance = with(LocalDensity.current) { FullscreenPull.toPx() }

    var decided by remember { mutableStateOf(false) }
    var pulling by remember { mutableStateOf(false) }

    val swell = { 1f + 0.06f * (1f - exp(-pullUp.value / (pullDistance * 1.5f))) }
    val folded = { if (PlayerControls.inBar) fold.value * ramp(morph.progress.value, 0.8f) else 0f }
    val stage = Modifier
        .graphicsLayer { clip = folded() > 0.001f }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val k = 1f - folded()
            layout(placeable.width, (placeable.height * k).roundToInt()) {
                placeable.placeWithLayer(0, 0) {
                    alpha = ramp(k, 0.1f, 0.85f)
                    translationY = -placeable.height * 0.3f * (1f - k)
                }
            }
        }
        .padding(horizontal = StageSideGap)
        .fillMaxWidth()
        .aspectRatio(aspect)
        .graphicsLayer {
            val k = swell()
            scaleX = k
            scaleY = k
            transformOrigin = TransformOrigin(0.5f, 0f)
        }

        .graphicsLayer {
            val g = morph.geometry
            val p = morph.progress.value
            if (g != null) {
                val f = g.videoFrame(size, p)
                scaleX = f.scale
                scaleY = f.scale
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = f.offset.x
                translationY = f.offset.y

                shape = RoundRectClip(f.window, lerpF(g.thumbRadius / f.startScale, g.stageRadius, p.coerceIn(0f, 1f)))
            } else {
                shape = RoundedCornerShape(StageRadius)
            }
            clip = true

            shadowElevation = 14.dp.toPx() * (1f - p).coerceIn(0f, 1f)
            ambientShadowColor = Color.Black.copy(alpha = 0.25f)
            spotShadowColor = Color.Black.copy(alpha = 0.35f)
        }
        .draggable(
            state = rememberDraggableState { delta ->
                if (!decided) {
                    decided = true
                    pulling = delta < 0f && state.expanded && !state.fullscreen && !AudioOnly.enabled && !state.audioOnlyDownload && morph.progress.value >= 0.999f
                }
                if (pulling) scope.launch(start = CoroutineStart.UNDISPATCHED) { pullUp.snapTo((pullUp.value - delta).coerceAtLeast(0f)) }
                else morph.dragBy(delta)
            },
            orientation = Orientation.Vertical,
            onDragStopped = { velocity ->
                val wasPulling = pulling
                decided = false
                pulling = false
                if (wasPulling) {
                    if (pullUp.value > pullDistance || velocity < -PlayerMorph.FLING_PX_PER_S) onFullscreen()
                    if (reduced) pullUp.snapTo(0f) else pullUp.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                } else {
                    morph.settle(velocity, reduced)
                }
            },
        )

    val controlsAlpha = { ramp(morph.progress.value, 0.7f) }

    val audio = AudioOnly.enabled
    val cover = remember { Animatable(if (audio) 1f else 0f) }
    val gather = remember { Animatable(if (audio) 1f else 0f) }
    LaunchedEffect(audio) {
        if (reduced) { cover.snapTo(if (audio) 1f else 0f); gather.snapTo(if (audio) 1f else 0f); return@LaunchedEffect }
        if (audio) {
            launch { cover.animateTo(1f, tween(AudioSwitchMs, easing = Motion.Emphasized)) }
            delay(AudioSwitchMs / 3L)
            gather.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 420f))
        } else {

            launch { gather.animateTo(0f, tween(AudioSwitchMs / 2, easing = Motion.Emphasized)) }
            cover.animateTo(0f, tween(AudioSwitchMs, easing = Motion.Emphasized))
        }
    }
    val showVideo by remember { derivedStateOf { !AudioOnly.enabled || cover.value < 1f } }
    val showAudio by remember { derivedStateOf { AudioOnly.enabled || cover.value > 0f } }

    val onVideo = !PlayerControls.inBar
    val edge = remember { EdgeScrub() }
    Box(
        Modifier
            .zIndex(1f)
            .videoEdge(
                state, edge,
                enabled = onVideo && interactive && !audio,
                shown = { if (onVideo) ramp(morph.progress.value, 0.85f) * (1f - cover.value) else 0f },
                scale = swell,
            ),
    ) {
    Box(stage) {
        if (showVideo) {
            VideoContent(
                state = state,
                fullscreen = false,
                interactive = interactive,

                onInactiveTap = { state.expanded = true },
                onCollapse = onCollapse,
                onToggleFullscreen = onFullscreen,
                controlsAlpha = controlsAlpha,
                edge = if (onVideo) edge else null,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (state.upcoming != null) UpcomingStage(state, Modifier.fillMaxSize().graphicsLayer { alpha = ramp(morph.progress.value, 0.5f) })

        if (state.isLive && !state.atLiveEdge && state.sheet.isPanel && PlayerControls.inBar) {
            GoLivePill(state, Modifier.align(Alignment.TopStart).padding(10.dp).graphicsLayer { alpha = controlsAlpha() }, onVideo = true, enabled = interactive)
        }
        if (showAudio) {
            AudioOnlyStage(
                state = state,
                interactive = interactive && audio,
                onInactiveTap = { state.expanded = true },
                progress = { morph.progress.value },
                controlsAlpha = controlsAlpha,
                cover = { cover.value },
                gather = { gather.value },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
    }
}

private const val AudioSwitchMs = 360

private val FullscreenPull = 64.dp

@Composable
private fun PlayerActions(state: PlayerState) {
    Row(
        Modifier
            .padding(top = 14.dp)
            .bleed(20.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.accountState != null) AccountActions(state) else PlaylistPill(state)
        val context = LocalContext.current
        val item = state.current

        if (!state.isLive) item?.let { video -> DownloadPill(video) { state.downloadTarget = state.details?.item ?: video } }

        if (state.canTranslateDescription || state.translatedDescription != null) {
            val translated = state.translatedDescription != null
            ActionPill(
                icon = Icons.Rounded.Translate,
                label = stringResource(
                    when {
                        state.descriptionTranslating -> R.string.comments_translating
                        translated -> R.string.comments_original
                        else -> R.string.comments_translate
                    },
                ),
                active = translated,
                flourish = null,
                shape = RoundedCornerShape(22.dp),
                description = stringResource(R.string.comments_translate),
            ) { if (translated) state.showOriginalDescription() else state.translateDescription() }
        }
        ActionPill(
            icon = Icons.Rounded.Share,
            label = stringResource(R.string.player_share),
            active = false,
            flourish = null,
            shape = RoundedCornerShape(22.dp),
            description = stringResource(R.string.player_share),
        ) { item?.let { shareLink(context, "https://youtu.be/${it.id}", it.title) } }

        if (state.captions.tracks.isNotEmpty()) {
            ActionPill(
                icon = Icons.Rounded.Subtitles,
                label = stringResource(R.string.player_transcript),
                active = false,
                flourish = null,
                shape = RoundedCornerShape(22.dp),
                description = stringResource(R.string.player_transcript),
            ) { state.sheet = PlayerSheet.Transcript }
        }
    }
}

private fun Modifier.bleed(x: androidx.compose.ui.unit.Dp) = layout { measurable, constraints ->
    val extra = (x * 2).roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
    )
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
}

@Composable
private fun AccountActions(state: PlayerState) {
    val like = state.accountState?.like ?: LikeStatus.None
    var lastLikes by remember { mutableStateOf(state.displayLikes) }
    val likes = state.displayLikes
    val rising = likes >= lastLikes
    SideEffect { lastLikes = likes }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        ActionPill(
            icon = if (like == LikeStatus.Like) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
            label = likes.takeIf { it > 0 }?.let { formatCount(it) },
            active = like == LikeStatus.Like,
            flourish = Flourish.Pop,
            labelRollsUp = rising,
            shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 8.dp, bottomEnd = 8.dp),
            description = stringResource(R.string.player_like),
        ) { state.setLike(LikeStatus.Like) }
        ActionPill(
            icon = if (like == LikeStatus.Dislike) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,

            label = state.displayDislikes?.takeIf { it > 0 }?.let { formatCount(it) },
            active = like == LikeStatus.Dislike,
            flourish = Flourish.Droop,
            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp),
            description = stringResource(R.string.player_dislike),
        ) { state.setLike(LikeStatus.Dislike) }
    }

    PlaylistPill(state)
}

@Composable
private fun PlaylistPill(state: PlayerState) {
    ActionPill(
        icon = Icons.Rounded.LibraryAdd,
        label = stringResource(R.string.player_playlist),
        active = false,
        flourish = null,
        shape = RoundedCornerShape(22.dp),
        description = stringResource(R.string.player_save_to_playlist),
    ) { state.current?.let(state::openPlaylists) }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    active: Boolean,

    flourish: Flourish?,
    shape: androidx.compose.ui.graphics.Shape,
    description: String,
    labelRollsUp: Boolean = true,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val bg by androidx.compose.animation.animateColorAsState(if (active) c.primary else c.surfaceContainerHigh, tween(220), label = "pillBg")
    val tint by androidx.compose.animation.animateColorAsState(if (active) c.onPrimary else c.onSurface, tween(220), label = "pillInk")
    Row(
        modifier = Modifier
            .squishOn(active)
            .height(44.dp)
            .pressable(onClick = onClick)

            .background(bg, shape)
            .animateContentSize(spring(dampingRatio = 0.7f, stiffness = 500f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (flourish == null) Icon(icon, description, tint = tint, modifier = Modifier.size(20.dp))
        else FlourishIcon(icon, description, active = active, kind = flourish, tint = tint, size = 20.dp, sparkColor = c.primary)
        if (label != null) {
            Spacer(Modifier.width(7.dp))
            RollingText(label, tint, up = labelRollsUp)
        }
    }
}

@Composable
private fun DownloadPill(video: VideoItem, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val e = Downloads.entry(video.id)
    val ready = e?.ready == true
    val busy = e != null && !ready && e.status != Downloads.Status.Failed
    val waiting = busy && Downloads.waitingForWifi
    val progress by androidx.compose.animation.core.animateFloatAsState(if (busy && !waiting) e!!.progress else 0f, tween(240, easing = Motion.Emphasized), label = "dlPill")
    val bg by androidx.compose.animation.animateColorAsState(if (ready) c.primary else c.surfaceContainerHigh, tween(220), label = "dlBg")
    val tint by androidx.compose.animation.animateColorAsState(if (ready) c.onPrimary else c.onSurface, tween(220), label = "dlInk")
    val label = when {
        ready -> stringResource(R.string.dl_action_done)
        waiting -> stringResource(R.string.dl_action_waiting)
        busy -> stringResource(R.string.dl_percent, (e!!.progress * 100).toInt().toString())
        else -> stringResource(R.string.dl_action)
    }
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .squishOn(ready)
            .height(44.dp)
            .pressable(onClick = onClick)
            .clip(shape)
            .background(bg)
            .drawBehind { if (progress > 0f) drawRect(c.primary.copy(alpha = 0.28f), size = androidx.compose.ui.geometry.Size(size.width * progress, size.height)) }
            .animateContentSize(spring(dampingRatio = 0.7f, stiffness = 500f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            when { ready -> Icons.Rounded.DownloadDone; waiting -> Icons.Rounded.Wifi; else -> Icons.Rounded.Download },
            stringResource(R.string.dl_action), tint = tint, modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(label, color = tint, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
private fun ActionMessage(state: PlayerState, modifier: Modifier) {
    val message = state.actionMessage ?: return
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(2_500)
        state.actionMessage = null
    }
    val c = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(CircleShape)
            .background(c.inverseSurface)
            .padding(horizontal = 18.dp, vertical = 11.dp),
    ) { Text(message, color = c.inverseOnSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
}

@Composable
fun MiniPlayer(state: PlayerState, onExpand: () -> Unit, modifier: Modifier = Modifier, showVideo: Boolean = true) {
    val c = MaterialTheme.colorScheme
    val settings = LocalAppThemeSettings.current
    val item = state.current ?: return
    val shape = CircleShape
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(MiniHeight)
            .pressable(pressedScale = 0.98f, onClick = onExpand)
            .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.22f))
            .clip(shape)
            .then(if (settings.cardBorders) Modifier.border(1.dp, c.outlineVariant.copy(alpha = 0.65f), shape) else Modifier)
            .background(c.surfaceContainerHigh)
    ) {
        Row(Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = MiniThumbWidth, height = MiniThumbHeight).clip(RoundedCornerShape(16.dp))) {
                if (showVideo) {
                    Box(Modifier.fillMaxSize().background(Color.Black))
                    Thumbnail(item.thumbnail, Modifier.fillMaxSize(), radius = 0)

                    if (!AudioOnly.enabled) {
                        Box(Modifier.fillMaxSize().aspectFit(state.stageAspect, cover = true)) {
                            LocalVideoSurface.current(Modifier.fillMaxSize().aspectFit(state.videoAspect).hideStaleVideo(state))
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            MiniDetails(state, interactive = true)
        }
    }
}

@Composable
private fun RowScope.MiniDetails(state: PlayerState, interactive: Boolean) {
    val c = MaterialTheme.colorScheme
    val item = state.current ?: return
    Box(Modifier.weight(1f).fillMaxHeight()) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.onSurface,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Text(
                    item.channel,
                    modifier = Modifier.channelMarquee(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(c.primary)
                    .pressable(enabled = interactive, onClick = state::togglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = c.onPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            val nextEnabled = interactive && state.canPlayNext && !state.isLive
            CircularActionIconButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.video_next),
                onClick = { if (nextEnabled) state.playNextUp() },
                size = 36.dp,
                iconSize = 18.dp,
                containerColor = c.surfaceContainerHighest,
                contentColor = if (nextEnabled) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.4f),
                enabled = nextEnabled,
            )
            Spacer(Modifier.width(6.dp))
            CircularActionIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.player_close),
                onClick = { if (interactive) state.close() },
                size = 36.dp,
                iconSize = 18.dp,
                containerColor = c.surfaceContainerHighest,
                contentColor = c.onSurfaceVariant,
                enabled = interactive,
            )
        }
        val progress = if (state.seekSpanMs > 0) (state.shownPositionMs.toFloat() / state.seekSpanMs).coerceIn(0f, 1f) else 0f
        Box(
            Modifier.align(Alignment.BottomStart).padding(end = 136.dp, bottom = 6.dp)
                .fillMaxWidth().height(3.5.dp).clip(CircleShape).background(c.primary.copy(alpha = 0.20f)),
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress).clip(CircleShape).background(c.primary))
        }
    }
}

@Composable
private fun MorphingMiniDetails(state: PlayerState, morph: PlayerMorph) {
    val g = morph.geometry ?: return
    Row(
        Modifier

            .layout { measurable, _ ->
                val p = morph.progress.value
                val gap = 12.dp.toPx()
                val f = g.videoFrame(g.stage.size, p)
                val start = g.stage.left + f.offset.x + f.scale * f.window.right + gap
                val videoCenterY = g.stage.top + f.offset.y + f.scale * f.window.center.y
                val frameRight = lerpF(g.miniCard.right, g.screen.width, p)
                val width = (frameRight - 8.dp.toPx() - start).coerceAtLeast(0f).toInt()
                val height = MiniHeight.roundToPx()
                val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(width, height))
                layout(width, height) {
                    placeable.placeRelative(start.toInt(), (videoCenterY - height / 2f).toInt())
                }
            }
            .graphicsLayer { alpha = 1f - ramp(morph.progress.value, 0f, 0.3f) },
        verticalAlignment = Alignment.CenterVertically,
    ) { MiniDetails(state, interactive = false) }
}

@Composable
private fun UpNextPill(
    state: PlayerState,
    suppressed: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()
    val liveCountdown = if (suppressed) null else state.upNextCountdown
    val liveNext = if (liveCountdown != null) state.queue.firstOrNull() else null
    val active = liveCountdown != null && liveNext != null

    var shownNext by remember { mutableStateOf<VideoItem?>(null) }
    var shownCountdown by remember { mutableStateOf<UpNextCountdown?>(null) }
    if (active) {
        shownNext = liveNext
        shownCountdown = liveCountdown
    }
    val progress by animateFloatAsState(
        if (active) 1f else 0f,
        if (reduced) snap() else if (active) spring(dampingRatio = 0.82f, stiffness = 460f) else tween(180, easing = Motion.Emphasized),
        label = "upNextPill",
    )
    if (progress <= 0.005f) {
        if (!active) { shownNext = null; shownCountdown = null }
        return
    }
    val next = shownNext ?: return
    val countdown = shownCountdown ?: return
    val ringProgress by animateFloatAsState(
        countdown.progress,
        if (reduced) snap() else tween(110),
        label = "upNextRing",
    )
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier
            .widthIn(max = 390.dp)
            .fillMaxWidth()

            .graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * 16.dp.toPx()
                val s = 0.96f + 0.04f * progress
                scaleX = s
                scaleY = s
                this.shape = shape
                clip = true
                shadowElevation = 14.dp.toPx()
                ambientShadowColor = Color.Black
                spotShadowColor = Color.Black
            }
            .background(c.surfaceContainerHighest)
            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(next.thumbnail, Modifier.width(56.dp).aspectRatio(16f / 9f), radius = 12)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.ui_up_next_in, countdown.secondsLeft),
                color = c.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.3.sp,
                maxLines = 1,
            )
            Text(
                next.title,
                color = c.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .pressable(enabled = active) { state.cancelUpNext() }
                .clip(CircleShape)
                .background(c.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.ui_cancel),
                color = c.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(6.dp))
        val trackColor = c.primary.copy(alpha = 0.22f)
        val arcColor = c.primary
        Box(
            Modifier
                .size(40.dp)
                .pressable(enabled = active) { state.playNextUp() },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 3.dp.toPx()
                val inset = stroke / 2f
                val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * ringProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(c.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.bar_tool_next),
                    tint = c.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
