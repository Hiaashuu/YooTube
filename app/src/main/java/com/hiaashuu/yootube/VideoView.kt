package com.hiaashuu.yootube

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import kotlin.math.hypot
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.exp
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculateZoom
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VideoContent(
    state: PlayerState,
    fullscreen: Boolean,
    onCollapse: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    controlsAlpha: () -> Float = { 1f },

    interactive: Boolean = true,
    onInactiveTap: () -> Unit = {},

    edge: EdgeScrub? = null,

    locked: Boolean = false,
    onLock: (() -> Unit)? = null,
    onUnlock: () -> Unit = {},
) {
    val overlay = fullscreen || !PlayerControls.inBar

    var controlsVisible by remember { mutableStateOf(false) }
    var touchedAt by remember { mutableLongStateOf(0L) }
    fun touched() { touchedAt = System.nanoTime() }

    var drop by remember { mutableStateOf<DropKind?>(null) }
    LaunchedEffect(controlsVisible, state.isPlaying, touchedAt, drop) {
        if (controlsVisible && state.isPlaying && drop == null) {
            delay(Motion.ControlsHideMs)
            controlsVisible = false
        }
    }
    val reduced = rememberReducedMotion()
    val visibleAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(240, easing = Motion.Emphasized),
        label = "controlsAlpha",
    )

    var burstSide by remember { mutableIntStateOf(1) }
    var burstSeconds by remember { mutableIntStateOf(0) }
    var burstTaps by remember { mutableIntStateOf(0) }
    var burstActive by remember { mutableStateOf(false) }
    LaunchedEffect(burstTaps) {
        if (burstTaps == 0) return@LaunchedEffect
        delay(SeekBurstWindowMs)
        burstActive = false
    }

    val nudge = remember { Animatable(0f) }
    LaunchedEffect(burstTaps) {
        if (burstTaps > 0 && !reduced) nudge.animateTo(0f, keyframes { durationMillis = 440; 1f at 130 })
    }
    val peekAlpha by animateFloatAsState(
        targetValue = if (burstActive) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(200, easing = Motion.Emphasized),
        label = "seekPeek",
    )

    LaunchedEffect(interactive) { if (!interactive) { controlsVisible = false; burstActive = false } }
    LaunchedEffect(controlsVisible, fullscreen) { if (!controlsVisible || !fullscreen) drop = null }
    BackHandler(enabled = drop != null) { drop = null }
    val currentInteractive by androidx.compose.runtime.rememberUpdatedState(interactive)
    val currentLocked by androidx.compose.runtime.rememberUpdatedState(locked)

    var lockHintAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(locked) {
        if (locked) { controlsVisible = false; burstActive = false; drop = null; lockHintAt = System.nanoTime() }
    }
    val currentInactiveTap by androidx.compose.runtime.rememberUpdatedState(onInactiveTap)
    fun toggleControls() { if (overlay) { controlsVisible = !controlsVisible; touched() } }
    SideEffect { edge?.controlsShown = controlsVisible && interactive }

    val scrubbing = edge?.fraction != null
    LaunchedEffect(scrubbing) { if (!scrubbing) touched() }
    val scrubFade by animateFloatAsState(
        if (scrubbing) 1f else 0f,
        if (reduced) tween(0) else tween(160, easing = Motion.Emphasized), label = "scrubFade",
    )
    fun seekStep(side: Int) {
        val moved = state.seekBy(side * SeekStep.ms)
        burstSeconds += ((abs(moved) + 500) / 1000).toInt()
        burstTaps++
    }

    val zoomTarget = if (!fullscreen) 0f else when (state.fullscreenAspect) {
        FullscreenAspect.Fit -> 0f
        FullscreenAspect.Zoom -> 1f
        FullscreenAspect.Fill -> 2f
    }
    val zoom = remember { Animatable(zoomTarget, visibilityThreshold = 0.0005f) }
    var pinching by remember { mutableStateOf(false) }

    val zoomFling = remember { floatArrayOf(0f) }
    LaunchedEffect(zoomTarget, pinching) {
        if (pinching) return@LaunchedEffect
        val velocity = zoomFling[0].also { zoomFling[0] = 0f }
        if (reduced) zoom.snapTo(zoomTarget)
        else zoom.animateTo(zoomTarget, spring(dampingRatio = 0.5f, stiffness = 380f, visibilityThreshold = 0.0005f), initialVelocity = velocity)
    }
    var stage by remember { mutableStateOf(IntSize.Zero) }
    val zoomScope = rememberCoroutineScope()
    val pip = LocalPictureInPicture.current
    val view = LocalView.current
    Box(
        modifier.background(Color.Black)
            .then(if (fullscreen) Modifier.clipToBounds() else Modifier)
            .onSizeChanged { stage = it }
            .then(if (!fullscreen || !FullscreenAspectSetting.pinchOn) Modifier else Modifier.pointerInput(state) {

                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var event = awaitPointerEvent(PointerEventPass.Initial)
                    while (event.changes.count { it.pressed } < 2) {
                        if (event.changes.none { it.pressed }) return@awaitEachGesture
                        event = awaitPointerEvent(PointerEventPass.Initial)
                    }
                    if (state.holdingFast || state.error != null || !currentInteractive || currentLocked) return@awaitEachGesture
                    val fill = fillScale(size.width.toFloat(), size.height.toFloat(), state.videoAspect)
                    val from = 1f + (fill - 1f) * zoom.value.coerceAtMost(1f)
                    var total = 1f
                    var started = false
                    val tracker = VelocityTracker1D(isDataDifferential = false)
                    try {
                        do {
                            total *= event.calculateZoom()
                            if (!started && abs(1f - total) * event.calculateCentroidSize(useCurrent = false) > viewConfiguration.touchSlop) {
                                started = true
                                pinching = true
                                controlsVisible = false
                                burstActive = false
                            }
                            if (started) {
                                event.changes.forEach { it.consume() }
                                if (fill > 1.005f && state.fullscreenAspect != FullscreenAspect.Fill) {
                                    val to = (stretched(from * total, fill) - 1f) / (fill - 1f)
                                    tracker.addDataPoint(event.changes.first().uptimeMillis, to)
                                    zoomScope.launch { zoom.snapTo(to) }
                                }
                            }
                            event = awaitPointerEvent(PointerEventPass.Initial)
                        } while (event.changes.count { it.pressed } >= 2)
                        if (!started) return@awaitEachGesture

                        val picked = when {
                            total > 1f + ZoomDecide && state.fullscreenAspect != FullscreenAspect.Fill -> FullscreenAspect.Zoom
                            total < 1f - ZoomDecide -> if (state.fullscreenAspect == FullscreenAspect.Fill) FullscreenAspect.Zoom else FullscreenAspect.Fit
                            else -> null
                        }
                        if (picked != null && picked != state.fullscreenAspect) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        if (picked != null) state.setFullscreenAspect(picked)
                        if (fill > 1.005f) zoomFling[0] = tracker.calculateVelocity().coerceIn(-ZoomFlingMax, ZoomFlingMax)
                    } finally {
                        pinching = false
                    }

                    while (event.changes.any { it.pressed }) {
                        event.changes.forEach { it.consume() }
                        event = awaitPointerEvent(PointerEventPass.Initial)
                    }
                }
            })
            .pointerInput(state) {
        val doubleTapMs = viewConfiguration.doubleTapTimeoutMillis
        coroutineScope {

            var pendingTap: Job? = null
            var pendingSide = 0
            var pendingAt = 0L
            awaitEachGesture {
                val down = awaitFirstDown()
                if (state.error != null && state.botCheck) return@awaitEachGesture
                if (currentLocked) {

                    down.consume()
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    lockHintAt = System.nanoTime()
                    return@awaitEachGesture
                }

                val holdable = currentInteractive && state.error == null && !burstActive && !state.fastHoldLocked
                val up = (if (!holdable) waitForUpOrCancellation() else try {
                    withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
                } catch (_: PointerEventTimeoutCancellationException) {
                    pendingTap?.cancel()
                    if (state.startFastHold()) {
                        controlsVisible = false
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                    val holdStartY = down.position.y
                    val lockThresholdPx = 38.dp.toPx()
                    var didLock = false
                    try {

                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { ch ->
                                if (!didLock && state.holdingFast && ch.position.y - holdStartY >= lockThresholdPx) {
                                    didLock = true
                                    state.lockFastHold()
                                    view.performHapticFeedback(
                                        if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM
                                        else HapticFeedbackConstants.CLOCK_TICK,
                                    )
                                }
                                ch.consume()
                            }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        state.endFastHold()
                    }
                    return@awaitEachGesture
                }) ?: return@awaitEachGesture
                up.consume()
                if (!currentInteractive) { currentInactiveTap(); return@awaitEachGesture }
                val x = up.position.x / size.width
                val side = if (x < 0.4f) -1 else if (x > 0.6f) 1 else 0
                if (burstActive && side == burstSide) { seekStep(side); return@awaitEachGesture }
                burstActive = false
                val waiting = pendingTap?.isActive == true
                pendingTap?.cancel()
                if (side == 0 || state.error != null) {
                    toggleControls()
                } else if (waiting && side == pendingSide && up.uptimeMillis - pendingAt < doubleTapMs) {
                    controlsVisible = false
                    burstSide = side
                    burstSeconds = 0
                    burstActive = true
                    seekStep(side)
                } else {
                    pendingSide = side
                    pendingAt = up.uptimeMillis
                    pendingTap = launch { delay(doubleTapMs); toggleControls() }
                }
            }
        }
    }) {
        Box(
            Modifier

                .fillMaxSize()
                .aspectFit(state.videoAspect)
                .onGloballyPositioned { pip?.updateVideoBounds(it.boundsInWindow()) },
        ) {

            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val fx = if (size.width > 0 && stage.width > 0) stage.width.toFloat() / size.width else 1f
                        val fy = if (size.height > 0 && stage.height > 0) stage.height.toFloat() / size.height else 1f
                        val s = fullscreenScale(zoom.value, fx, fy)
                        scaleX = s.width
                        scaleY = s.height
                    }
                    .clipToBounds(),
            ) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val n = nudge.value
                        translationX = burstSide * 5.dp.toPx() * n
                        scaleX = 1f + 0.03f * n
                        scaleY = 1f + 0.03f * n
                    },
                ) {

                    Thumbnail(state.current?.thumbnail, Modifier.fillMaxSize(), radius = 0)
                    LocalVideoSurface.current(Modifier.fillMaxSize().hideStaleVideo(state))
                }
            }

            if (state.error == null) {
                val captionLift by androidx.compose.animation.core.animateDpAsState(
                    when {
                        overlay && controlsVisible && interactive -> if (fullscreen) 72.dp else 56.dp
                        state.askSegment != null -> 50.dp
                        else -> if (fullscreen) 22.dp else 12.dp
                    },
                    if (reduced) tween(0) else spring(dampingRatio = 0.9f, stiffness = 380f),
                    label = "captionLift",
                )
                CaptionLayer(state, bottom = captionLift, alpha = controlsAlpha)
            }

            if (fullscreen && state.fullscreenChat && state.liveChat.entry?.off == false) {
                LiveChatColumn(state.liveChat, Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.34f))
            }

            if (edge == null) Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).graphicsLayer { alpha = peekAlpha }) {
                drawRect(Color.White.copy(alpha = 0.28f))
                val played = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
                drawRect(Color.White, size = Size(size.width * played, size.height))
            }
        }
        SeekBurstPill(burstSide, burstSeconds, burstTaps, burstActive, fullscreen)
        FastHoldPill(
            shown = state.holdingFast,
            locked = state.fastHoldLocked,
            speed = PlaybackSpeed.hold,
            fullscreen = fullscreen,
            onUnlock = {
                state.unlockFastHold()
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            },
            modifier = Modifier.align(Alignment.TopCenter)
                .then(if (fullscreen) Modifier.windowInsetsPadding(WindowInsets.displayCutout).padding(top = 20.dp) else Modifier.padding(top = 12.dp)),
        )

        val error = state.error
        if (error != null) {
            ErrorPanel(error, state, onCollapse = onCollapse)
            return@Box
        }

        val enabled = controlsVisible && interactive

        if (!controlsVisible && !state.isPlaying && (state.isBuffering || state.hidesStaleVideo || (state.loading && state.details == null))) {
            GoogleExpressiveLoadingIndicator(size = 44.dp, contained = false, color = Color.White, modifier = Modifier.align(Alignment.Center))
        }
        val botWait = 0f
        if (botWait > 0f) {
            Text(
                stringResource(R.string.video_bot_check_waiting),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 8f)),
                modifier = Modifier.align(Alignment.Center).padding(top = 76.dp, start = 32.dp, end = 32.dp).graphicsLayer { alpha = botWait },
            )
        }
        SkippedNote(state, Modifier.align(Alignment.TopCenter).padding(top = 12.dp).graphicsLayer { alpha = controlsAlpha() })

        if (!controlsVisible && !locked) {
            state.askSegment?.let { segment ->
                SkipSegmentPill(segment, enabled = true, modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                    touched(); state.skipSegment(segment)
                }
            }
        }
        if (overlay) Box(Modifier.fillMaxSize().graphicsLayer { alpha = visibleAlpha * controlsAlpha() * (1f - scrubFade) }) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.5f),
                        0.32f to Color.Black.copy(alpha = 0.08f),
                        0.58f to Color.Black.copy(alpha = 0.08f),
                        1f to Color.Black.copy(alpha = 0.62f),
                    ),
                ),
            )

            val tool = if (fullscreen) 40.dp else 36.dp
            val inset = if (fullscreen) Modifier.windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 12.dp, vertical = 8.dp) else Modifier

            val dropAnchors = remember { arrayOfNulls<LayoutCoordinates>(2) }
            var dropAnchor by remember { mutableStateOf(Rect.Zero) }
            var dropRoom by remember { mutableFloatStateOf(0f) }

            fun toggleDrop(kind: DropKind, slot: Int): Boolean {
                val box = dropAnchors[0]
                val pill = dropAnchors[slot]
                if (box == null || pill == null || !box.isAttached || !pill.isAttached) return false
                dropAnchor = box.localBoundingBoxOf(pill, clipBounds = false)
                dropRoom = box.size.height.toFloat()
                drop = if (drop == kind) null else kind
                return true
            }
            Box(Modifier.fillMaxSize().then(inset).onGloballyPositioned { dropAnchors[0] = it }) {

                Row(
                    Modifier.align(Alignment.TopStart).fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {

                    if (fullscreen) {
                        if (onLock != null) {
                            OverlayTile(stringResource(R.string.video_lock), enabled, tool, onClick = { onLock() }) { ink ->
                                Icon(Icons.Rounded.Lock, null, tint = ink, modifier = Modifier.size(tool * 0.5f))
                            }
                        }
                        Text(
                            state.current?.title.orEmpty(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        OverlayTile(
                            stringResource(R.string.comments_title), enabled, tool, filled = state.fullscreenComments,
                            onClick = {
                                touched()
                                state.fullscreenComments = !state.fullscreenComments
                                if (state.fullscreenComments) state.fullscreenChat = false
                            },
                        ) { ink -> Icon(Icons.Rounded.Comment, null, tint = ink, modifier = Modifier.size(tool * 0.46f)) }

                        if (state.liveChat.entry?.off == false) {
                            OverlayTile(
                                stringResource(if (state.fullscreenChat) R.string.live_chat_hide else R.string.live_chat_show), enabled, tool, filled = state.fullscreenChat,
                                onClick = {
                                    touched()
                                    state.fullscreenChat = !state.fullscreenChat
                                    if (state.fullscreenChat) state.fullscreenComments = false
                                },
                            ) { ink -> Icon(Icons.Rounded.ChatBubble, null, tint = ink, modifier = Modifier.size(tool * 0.46f)) }
                        }
                    } else {

                        Spacer(Modifier.weight(1f))
                        if (state.fastHoldLocked) {
                            LockedSpeedTile(
                                speed = state.speed,
                                height = tool,
                                enabled = enabled,
                                onClick = {
                                    touched()
                                    state.unlockFastHold()
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                },
                            )
                        }
                        OverlayTile(stringResource(R.string.video_audio_only), enabled, tool, filled = AudioOnly.enabled, onClick = { touched(); state.setAudioOnly(!AudioOnly.enabled) }) { ink ->
                            Icon(Icons.Outlined.Headphones, null, tint = ink, modifier = Modifier.size(tool * 0.5f))
                        }

                        if (pip?.supported == true && !state.audioOnlyDownload) {
                            OverlayTile(stringResource(R.string.video_pip), enabled, tool, onClick = {
                                touched()
                                controlsVisible = false
                                if (!pip.enter(state.videoAspect)) state.actionMessage = str(R.string.video_pip_off)
                            }) { ink -> Icon(Icons.Rounded.PictureInPictureAlt, null, tint = ink, modifier = Modifier.size(tool * 0.5f)) }
                        } else {
                            OverlayTile(stringResource(R.string.comments_title), enabled, tool, onClick = { touched(); state.sheet = PlayerSheet.Comments }) { ink ->
                                Icon(Icons.Rounded.Comment, null, tint = ink, modifier = Modifier.size(tool * 0.5f))
                            }
                        }

                        OverlayTile(
                            stringResource(R.string.video_captions), enabled, tool, filled = state.captions.on,
                            onClick = { touched(); controlsVisible = false; state.sheet = PlayerSheet.Captions },
                        ) { ink -> Icon(Icons.Rounded.ClosedCaption, null, tint = ink, modifier = Modifier.size(tool * 0.52f)) }
                        OverlayTile(
                            stringResource(R.string.video_quality), enabled, tool,
                            onClick = { touched(); controlsVisible = false; state.sheet = PlayerSheet.Quality },
                        ) { ink -> Icon(Icons.Rounded.HighQuality, null, tint = ink, modifier = Modifier.size(tool * 0.52f)) }
                    }
                    if (fullscreen) {

                        if (state.fastHoldLocked) {
                            LockedSpeedTile(
                                speed = state.speed,
                                height = tool,
                                enabled = enabled,
                                onClick = {
                                    touched()
                                    state.unlockFastHold()
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                },
                            )
                        }
                        OverlayTile(stringResource(R.string.video_audio_only), enabled, tool, filled = AudioOnly.enabled, onClick = { touched(); state.setAudioOnly(!AudioOnly.enabled) }) { ink ->
                            Icon(Icons.Outlined.Headphones, null, tint = ink, modifier = Modifier.size(tool * 0.5f))
                        }
                        if (pip?.supported == true) {
                            OverlayTile(stringResource(R.string.video_pip), enabled, tool, onClick = {
                                controlsVisible = false
                                if (!pip.enter(state.videoAspect)) state.actionMessage = str(R.string.video_pip_off)
                            }) { ink -> Icon(Icons.Rounded.PictureInPictureAlt, null, tint = ink, modifier = Modifier.size(tool * 0.5f)) }
                        }
                        OverlayTile(
                            stringResource(R.string.video_captions), enabled, tool, filled = state.captions.on || drop == DropKind.Captions,
                            onClick = { touched(); toggleDrop(DropKind.Captions, 1) },
                        ) { ink -> Icon(Icons.Rounded.ClosedCaption, null, tint = ink, modifier = Modifier.size(tool * 0.52f)) }
                        OverlayTile(
                            stringResource(R.string.video_quality), enabled, tool, filled = drop == DropKind.Quality,
                            onClick = { touched(); toggleDrop(DropKind.Quality, 1) },
                        ) { ink -> Icon(Icons.Rounded.HighQuality, null, tint = ink, modifier = Modifier.size(tool * 0.52f)) }
                        val changed = !PlaybackSpeed.isNormal(state.speed) || state.captions.on || state.isDubbedAudio
                        Box {
                            OverlayTile(
                                stringResource(R.string.video_settings), enabled, tool, filled = drop == DropKind.Settings,
                                modifier = Modifier.onGloballyPositioned { dropAnchors[1] = it },
                                onClick = { touched(); toggleDrop(DropKind.Settings, 1) },
                            ) { ink -> Icon(Icons.Rounded.Settings, null, tint = ink, modifier = Modifier.size(tool * 0.52f)) }
                            if (changed && drop != DropKind.Settings) Box(
                                Modifier.align(Alignment.TopEnd).padding(5.dp).size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    } else {

                        val changed = !PlaybackSpeed.isNormal(state.speed) || state.isDubbedAudio || AudioOnly.enabled
                        Box {
                            OverlayTile(
                                stringResource(R.string.video_settings), enabled, tool, filled = drop == DropKind.Settings,
                                modifier = Modifier.onGloballyPositioned { dropAnchors[1] = it },
                                onClick = { touched(); toggleDrop(DropKind.Settings, 1) },
                            ) { ink -> Icon(Icons.Rounded.MoreVert, null, tint = ink, modifier = Modifier.size(tool * 0.55f)) }
                            if (changed && drop != DropKind.Settings) Box(
                                Modifier.align(Alignment.TopEnd).padding(5.dp).size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                }

                val seek = if (fullscreen) 60.dp else 51.dp
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(if (fullscreen) 32.dp else 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val prevEnabled = enabled && state.canPlayPrevious
                    Box(Modifier.graphicsLayer { alpha = if (prevEnabled) 1f else 0.4f }) {
                        OverlayTransport(forward = false, enabled = prevEnabled, size = seek) {
                            touched()
                            state.playPrevious()
                        }
                    }
                    OverlayPlay(
                        playing = state.isPlaying,
                        buffering = state.isBuffering || (state.loading && state.details == null),
                        size = if (fullscreen) 78.dp else 66.dp,
                        enabled = enabled,
                    ) { touched(); state.togglePlay() }

                    val nextEnabled = enabled && state.canPlayNext && !state.isLive
                    Box(Modifier.graphicsLayer { alpha = if (nextEnabled) 1f else 0.4f }) {
                        OverlayTransport(forward = true, enabled = nextEnabled, size = seek) {
                            touched()
                            state.playNextUp()
                        }
                    }
                }

                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, bottom = if (fullscreen) 6.dp else 14.dp),
                ) {
                    var scrubPreview by remember { mutableStateOf<Long?>(null) }
                    if (fullscreen && scrubPreview != null) {
                        SeekbarThumbPreview(state, scrubPreview!!)
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.isLive) Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {

                            LiveChip(state, enabled = enabled, onTap = { touched() })
                            val landing = scrubPreview
                            val behind = if (landing != null) (state.liveEdgeMs - landing).coerceAtLeast(0L) else state.liveBehindMs
                            if (behind >= LiveBehindMs) {
                                Text(
                                    "  " + behindText(behind), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                                )
                                val aired = if (landing != null) state.liveAiredAt(landing).takeIf { it > 0 }?.let(::airedAtText) else null
                                Text(
                                    " " + (aired?.let { "· $it" } ?: stringResource(R.string.live_behind_live)),
                                    color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            val shownMs = scrubPreview ?: state.positionMs
                            Text(formatDuration(shownMs), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                " / " + formatDuration(state.durationMs),
                                color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            )
                            state.chapterAt(shownMs)?.let {
                                Text(
                                    " · $it", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        state.askSegment?.let { segment ->
                            SkipSegmentPill(segment, enabled = true) { touched(); state.skipSegment(segment) }
                        }
                        if (state.queue.isNotEmpty()) {
                            OverlayTile(stringResource(R.string.video_next), enabled, 34.dp, onClick = { touched(); state.playNextUp() }) { ink ->
                                Icon(Icons.Rounded.SkipNext, null, tint = ink, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (fullscreen || !state.audioOnlyDownload) {
                            OverlayTile(stringResource(if (fullscreen) R.string.video_exit_fullscreen else R.string.video_fullscreen), enabled, 34.dp, onClick = onToggleFullscreen) { ink ->
                                Icon(if (fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen, null, tint = ink, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                    if (fullscreen) {
                        Scrubber(
                            segments = if (SponsorBlock.enabled) state.segments.filter { it.action != SponsorBlock.Action.Off } else emptyList(),
                            positionMs = state.shownPositionMs,
                            bufferedMs = state.bufferedMs.coerceAtMost(state.seekSpanMs),

                            durationMs = state.seekSpanMs,
                            enabled = enabled,
                            onPreview = { scrubPreview = it; touched() },
                            onSeek = { scrubPreview = null; state.seekTo(it); touched() },

                            track = Color.White.copy(alpha = 0.32f),
                            buffered = Color.White.copy(alpha = 0.45f),
                            played = MaterialTheme.colorScheme.primary,
                            trackHeight = 3.dp,
                            chapters = state.details?.chapters.orEmpty().map { it.startMs },
                            moments = Moments.marks(state.current?.id),
                        )

                        if (state.isLive && state.durationMs > 0) Row(Modifier.fillMaxWidth().padding(top = 2.dp, end = 6.dp)) {
                            Text(windowStartText(state.durationMs), color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.live_now), color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                SettingsDrop(
                    state, drop == DropKind.Settings || drop == DropKind.Quality || drop == DropKind.Captions, dropAnchor, dropRoom,
                    onClose = { drop = null },
                    onMoment = { ms -> state.actionMessage = str(R.string.moment_saved, formatDuration(ms)) },

                    onAudioOnly = if (fullscreen) null else ({ touched(); state.setAudioOnly(!AudioOnly.enabled); drop = null }),
                    initialPage = drop.takeIf { it == DropKind.Quality || it == DropKind.Captions },
                )
            }
        }
        if (edge != null) EdgeScrubPreview(state, edge)
        if (fullscreen) LockPill(locked, lockHintAt, onUnlock, Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp))
    }
}

@Composable
private fun LockPill(locked: Boolean, hintAt: Long, onUnlock: () -> Unit, modifier: Modifier) {
    val reduced = rememberReducedMotion()
    var shown by remember { mutableStateOf(false) }
    val fill = remember { Animatable(0f) }
    LaunchedEffect(locked, hintAt) {
        shown = locked && hintAt != 0L
        if (!shown) return@LaunchedEffect
        delay(LockHintMs)

        while (fill.value > 0f) delay(200)
        shown = false
    }
    val alpha by animateFloatAsState(
        if (shown) 1f else 0f,
        if (reduced) tween(0) else tween(220, easing = Motion.Emphasized), label = "lockPill",
    )
    if (alpha == 0f && !shown) return
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    Row(
        modifier
            .graphicsLayer { this.alpha = alpha; val k = 0.92f + 0.08f * alpha; scaleX = k; scaleY = k }
            .clip(CircleShape)
            .background(Color(0xFF1E1E1E).copy(alpha = 0.78f))
            .then(
                if (!shown) Modifier else Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        val run = scope.launch {
                            fill.animateTo(1f, tween(UnlockHoldMs, easing = androidx.compose.animation.core.LinearEasing))
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onUnlock()
                            fill.snapTo(0f)
                        }
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        if (run.isActive) {
                            run.cancel()
                            scope.launch { fill.animateTo(0f, tween(180)) }
                        }
                    }
                },
            )
            .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 3.dp.toPx()
                val inset = stroke / 2f
                drawCircle(Color.White.copy(alpha = 0.18f), radius = size.minDimension / 2f - inset, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                drawArc(
                    c.primary, startAngle = -90f, sweepAngle = 360f * fill.value, useCenter = false,
                    topLeft = Offset(inset, inset), size = Size(size.width - stroke, size.height - stroke),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            }
            Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.video_hold_to_unlock), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

private const val LockHintMs = 2_500L
private const val UnlockHoldMs = 900

@Composable
fun AudioOnlyStage(
    state: PlayerState,
    interactive: Boolean,
    onInactiveTap: () -> Unit,
    progress: () -> Float,
    controlsAlpha: () -> Float,
    modifier: Modifier = Modifier,
    cover: () -> Float = { 1f },
    gather: () -> Float = { 1f },
) {
    val c = MaterialTheme.colorScheme
    val currentInteractive by androidx.compose.runtime.rememberUpdatedState(interactive)
    val currentInactiveTap by androidx.compose.runtime.rememberUpdatedState(onInactiveTap)

    Box(
        modifier
            .graphicsLayer { alpha = cover().coerceIn(0f, 1f) }
            .pointerInput(Unit) { detectTapGestures { if (!currentInteractive) currentInactiveTap() } },
    ) {
        Box(Modifier.fillMaxSize().aspectFit(16f / 9f)) {
            Thumbnail(state.current?.thumbnail, Modifier.fillMaxSize(), radius = 0)
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = ramp(progress(), 0.25f, 0.85f) }.background(c.surfaceContainer))
        val error = state.error
        if (error != null) {
            ErrorPanel(error, state, onCollapse = {})
            return@Box
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = controlsAlpha() * gather().coerceIn(0f, 1f) }) {
            SkippedNote(state, Modifier.align(Alignment.TopCenter).padding(top = 12.dp))

            if (!PlayerControls.inBar) {
                Row(
                    Modifier.align(Alignment.TopEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tile = c.surfaceContainerHighest
                    OverlayTile(stringResource(R.string.video_audio_only_on), interactive, 36.dp, filled = true, onClick = { state.setAudioOnly(false) }) { ink ->
                        Icon(Icons.Rounded.Headphones, null, tint = ink, modifier = Modifier.size(18.dp))
                    }
                    val stickySpeed = PlaybackSpeed.remember && !PlaybackSpeed.isNormal(state.speed)
                    OverlayPill(PlaybackSpeed.label(state.speed) + "×", stringResource(R.string.video_playback_speed), interactive, 36.dp, filled = stickySpeed, tile = tile) {
                        state.sheet = PlayerSheet.Speed
                    }

                    if (state.audioTracks.size > 1) {
                        val dubbed = state.isDubbedAudio
                        OverlayAudioButton(
                            code = state.activeAudioTrack?.shortCode.takeIf { dubbed },
                            description = stringResource(R.string.video_audio_track),
                            enabled = interactive,
                            size = 36.dp,
                            filled = dubbed,
                            tile = tile,
                        ) { state.sheet = PlayerSheet.Audio }
                    }
                }
            }

            val gap = 18.dp
            val skip = 51.dp
            val play = 66.dp
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {

                fun Modifier.slide(side: Int) = graphicsLayer {
                    translationX = -side * (1f - gather()) * (gap + (play + skip) / 2).toPx()
                }
                val tile = c.surfaceContainerHighest
                val prevEnabled = interactive && state.canPlayPrevious
                Box(Modifier.slide(-1).graphicsLayer { alpha = if (prevEnabled) 1f else 0.4f }) {
                    OverlayTransport(forward = false, enabled = prevEnabled, size = skip, tile = tile) { state.playPrevious() }
                }
                Box(Modifier.graphicsLayer { val k = lerpF(0.6f, 1f, gather()); scaleX = k; scaleY = k }) {
                    OverlayPlay(
                        playing = state.isPlaying,
                        buffering = state.isBuffering || (state.loading && state.details == null),
                        size = play,
                        enabled = interactive,
                    ) { state.togglePlay() }
                }
                val nextEnabled = interactive && state.canPlayNext && !state.isLive
                Box(Modifier.slide(1).graphicsLayer { alpha = if (nextEnabled) 1f else 0.4f }) {
                    OverlayTransport(forward = true, enabled = nextEnabled, size = skip, tile = tile) { state.playNextUp() }
                }
            }

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, bottom = 6.dp)
                    .graphicsLayer { translationY = (1f - gather()) * 16.dp.toPx() },
            ) {
                var scrubPreview by remember { mutableStateOf<Long?>(null) }
                if (scrubPreview != null) {
                    SeekbarThumbPreview(state, scrubPreview!!)
                    Spacer(Modifier.height(4.dp))
                }
                Row(Modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatDuration(scrubPreview ?: state.positionMs), color = c.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        " / " + formatDuration(state.durationMs),
                        color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    state.askSegment?.let { ask -> SkipSegmentPill(ask, enabled = interactive) { state.skipSegment(ask) } }
                }
                Scrubber(
                    segments = if (SponsorBlock.enabled) state.segments.filter { it.action != SponsorBlock.Action.Off } else emptyList(),
                    positionMs = state.positionMs,
                    bufferedMs = state.bufferedMs,
                    durationMs = state.durationMs,
                    enabled = interactive,
                    onPreview = { scrubPreview = it },
                    onSeek = { scrubPreview = null; state.seekTo(it) },
                    track = c.surfaceContainerHighest,
                    buffered = c.primary.copy(alpha = 0.3f),
                    played = c.primary,
                    trackHeight = 6.dp,
                    knob = 8.dp,
                    knobDragging = 10.dp,
                    moments = Moments.marks(state.current?.id),
                    momentColor = c.primary,
                )
            }
        }
    }
}

@Composable
private fun OverlayTile(
    description: String,
    enabled: Boolean,
    size: Dp,
    filled: Boolean = false,
    tile: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable (ink: Color) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    Box(
        modifier
            .squishOn(filled)
            .size(size)
            .pressable(enabled = enabled) { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
            .clip(CircleShape)
            .background(if (filled) c.primary else tile)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { content(if (filled) c.onPrimary else c.onSurface) }
}

@Composable
private fun OverlayPill(
    label: String,
    description: String,
    enabled: Boolean,
    height: Dp,
    filled: Boolean = false,
    tile: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    Box(
        modifier
            .squishOn(filled)
            .height(height)
            .widthIn(min = height)
            .pressable(enabled = enabled) { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
            .clip(CircleShape)
            .background(if (filled) c.primary else tile)
            .padding(horizontal = 11.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (filled) c.onPrimary else c.onSurface, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun LockedSpeedTile(
    speed: Float,
    height: Dp,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val label = PlaybackSpeed.label(speed) + "×"
    val description = stringResource(R.string.video_playback_speed) + " $label"
    Row(
        modifier
            .squishOn(true)
            .height(height)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(c.primary)
            .padding(horizontal = 10.dp)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Lock, null, tint = c.onPrimary, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, color = c.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun OverlayAudioButton(
    code: String?,
    description: String,
    enabled: Boolean,
    size: Dp,
    filled: Boolean,
    tile: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    val ink = if (filled) c.onPrimary else c.onSurface
    Row(
        modifier
            .squishOn(filled)
            .height(size)
            .widthIn(min = size)
            .pressable(enabled = enabled) { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
            .clip(CircleShape)
            .background(if (filled) c.primary else tile)
            .padding(horizontal = if (code != null) 10.dp else 0.dp)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.RecordVoiceOver, null, tint = ink, modifier = Modifier.size(size * 0.5f))
        if (code != null) {
            Spacer(Modifier.width(5.dp))
            Text(code, color = ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@Composable
private fun OverlayTransport(
    forward: Boolean,
    enabled: Boolean,
    size: Dp,
    tile: Color = MaterialTheme.colorScheme.surfaceVariant,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .pressable(enabled = enabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onClick()
            }
            .background(tile),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (forward) Icons.Rounded.SkipNext else Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(if (forward) R.string.video_next else R.string.ui_back),
            tint = c.onSurface,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
private fun OverlaySeek(side: Int, enabled: Boolean, size: Dp, tile: Color = MaterialTheme.colorScheme.surfaceVariant, onSeek: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reduced = rememberReducedMotion()
    val spin = remember { Animatable(0f) }
    Box(
        Modifier
            .size(size)
            .pressable(enabled = enabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onSeek()
                if (!reduced) scope.launch { spin.animateTo(0f, keyframes { durationMillis = 420; side * 50f at 150 }) }
            }
            .clip(CircleShape)
            .background(tile),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            seekIcon(forward = side > 0),
            contentDescription = seekLabel(side),
            tint = c.onSurface,
            modifier = Modifier.size(size * 0.51f).graphicsLayer { rotationZ = spin.value },
        )
    }
}

@Composable
private fun OverlayPlay(playing: Boolean, buffering: Boolean, size: Dp, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    Box(
        Modifier
            .size(size)
            .pressable(enabled = enabled) { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }
            .clip(CircleShape)
            .background(c.primary),
        contentAlignment = Alignment.Center,
    ) {
        if (buffering) {
            GoogleExpressiveLoadingIndicator(size = size * 0.48f, contained = false, color = c.onPrimary)
        } else {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(if (playing) R.string.video_pause else R.string.video_play),
                tint = c.onPrimary,
                modifier = Modifier.size(size * 0.46f).squishOn(playing),
            )
        }
    }
}

@Composable
fun Modifier.hideStaleVideo(state: PlayerState): Modifier {
    val hide = state.hidesStaleVideo || state.audioOnlyDownload
    val alpha by animateFloatAsState(
        targetValue = if (hide) 0f else 1f,
        animationSpec = if (hide || rememberReducedMotion()) tween(0) else tween(220, easing = Motion.Emphasized),
        label = "freshVideo",
    )
    return graphicsLayer { this.alpha = alpha }
}

private val EdgeLineHeight = 3.dp
private val EdgeLineScrubbing = 5.dp
private val EdgeKnob = 5.dp
private val EdgeKnobShown = 7.dp
private val EdgeKnobScrubbing = 9.dp

private val EdgeGrabHeight = 36.dp

private val EdgeKnobReach = 28.dp

private val EdgeChapterGap = 2.dp

@Stable
class EdgeScrub {
    var fraction by mutableStateOf<Float?>(null)
    var controlsShown by mutableStateOf(false)
}

@Composable
fun Modifier.videoEdge(state: PlayerState, edge: EdgeScrub, enabled: Boolean, shown: () -> Float, scale: () -> Float): Modifier {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    val reduced = rememberReducedMotion()
    val scrubbing = edge.fraction != null
    val spec = if (reduced) snap<Float>() else spring(dampingRatio = 0.7f, stiffness = 700f)
    val knob by animateFloatAsState(
        (if (scrubbing) EdgeKnobScrubbing else if (edge.controlsShown) EdgeKnobShown else EdgeKnob).value, spec, label = "edgeKnob",
    )
    val line by animateFloatAsState((if (scrubbing) EdgeLineScrubbing else EdgeLineHeight).value, spec, label = "edgeLine")
    val segments = if (SponsorBlock.enabled) state.segments.filter { it.action != SponsorBlock.Action.Off } else emptyList()
    val chapters = state.details?.chapters.orEmpty()
    val gestures = if (!enabled) Modifier else Modifier.pointerInput(state, edge) {

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val duration = state.seekSpanMs
            if (duration <= 0L || down.position.y < size.height - EdgeGrabHeight.toPx()) return@awaitEachGesture
            val knobX = size.width * (state.shownPositionMs.toFloat() / duration).coerceIn(0f, 1f)
            val onKnob = abs(down.position.x - knobX) < EdgeKnobReach.toPx()
            var moved = Offset.Zero
            var chapter: String? = null
            fun follow(x: Float) {
                val f = (x / size.width).coerceIn(0f, 1f)
                edge.fraction = f
                val now = state.chapterAt((f * duration).toLong())
                if (now != chapter) { chapter = now; view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
            }
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (edge.fraction == null) {

                        if (!change.pressed || state.holdingFast) break
                        moved += change.position - change.previousPosition
                        if (hypot(moved.x, moved.y) <= viewConfiguration.touchSlop) continue

                        if (!onKnob && abs(moved.x) <= abs(moved.y)) break
                        chapter = state.chapterAt(state.positionMs)
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    }
                    change.consume()
                    if (!change.pressed) {
                        edge.fraction?.let { state.seekTo((it * duration).toLong()) }
                        edge.fraction = null
                        break
                    }
                    follow(change.position.x)
                }
            } finally {

                edge.fraction = null
            }
        }
    }
    return this.then(gestures).drawWithContent {
        drawContent()
        val a = shown().coerceIn(0f, 1f)
        val duration = state.seekSpanMs
        if (a <= 0f || duration <= 0L) return@drawWithContent
        val k = scale()
        scale(k, k, pivot = Offset(size.width / 2f, 0f)) {
            val w = size.width
            val h = line.dp.toPx()
            val top = size.height - h
            fun at(ms: Long) = w * (ms.toFloat() / duration).coerceIn(0f, 1f)
            val played = edge.fraction?.let { it * w } ?: at(state.shownPositionMs)
            val cuts = chapters.map { at(it.startMs) }.filter { it > 0f && it < w }.sorted()
            val gap = EdgeChapterGap.toPx()

            fun span(color: Color, x0: Float, x1: Float) {
                var from = x0
                for (cut in cuts) {
                    if (cut >= x1) break
                    if (cut - gap / 2f > from) drawRect(color, Offset(from, top), Size(cut - gap / 2f - from, h), alpha = a)
                    from = maxOf(from, cut + gap / 2f)
                }
                if (x1 > from) drawRect(color, Offset(from, top), Size(x1 - from, h), alpha = a)
            }
            span(Color.White.copy(alpha = 0.32f), 0f, w)
            span(Color.White.copy(alpha = 0.45f), 0f, at(state.bufferedMs.coerceAtMost(duration)))
            span(c.primary, 0f, played)
            segments.forEach { seg ->
                val x0 = at(seg.startMs)
                val x1 = at(seg.endMs)
                if (x1 > x0) drawRect(seg.category.color, Offset(x0, top), Size(x1 - x0, h), alpha = a)
            }
            drawCircle(c.primary, radius = knob.dp.toPx(), center = Offset(played, top + h / 2f), alpha = a)
        }
    }
}

@Composable
private fun SeekbarThumbPreview(state: PlayerState, ms: Long) {
    val c = MaterialTheme.colorScheme
    val sheets = rememberStoryboardSheets(state)
    val duration = state.seekSpanMs.coerceAtLeast(1L)
    val fraction = (ms.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val board = state.details?.storyboards?.lastOrNull()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(constraints.maxWidth, p.height) {
                    val margin = 4.dp.toPx()
                    val x = (constraints.maxWidth * fraction - p.width / 2f)
                        .coerceIn(margin, (constraints.maxWidth - p.width - margin).coerceAtLeast(margin))
                    p.place(x.roundToInt(), 0)
                }
            },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (board != null) {
                val aspect = (board.frameWidth.toFloat() / board.frameHeight.coerceAtLeast(1)).coerceIn(0.8f, 2.4f)
                val thumbH = 74.dp
                val thumbW = thumbH * aspect
                StoryboardThumb(
                    sheets,
                    state.details?.storyboards.orEmpty(),
                    ms,
                    duration,
                    Modifier
                        .size(width = thumbW, height = thumbH)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surfaceContainerHigh),
                )
                Spacer(Modifier.height(4.dp))
            }
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(c.surfaceContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(formatDuration(ms), color = c.onSurface, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                state.chapterAt(ms)?.let {
                    Text(
                        " · $it",
                        color = c.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EdgeScrubPreview(state: PlayerState, edge: EdgeScrub) {
    val c = MaterialTheme.colorScheme
    val sheets = rememberStoryboardSheets(state)
    val fraction = edge.fraction ?: return
    val duration = state.seekSpanMs.coerceAtLeast(1L)
    val ms = (fraction * duration).toLong()
    val board = state.details?.storyboards?.lastOrNull()
    Column(
        Modifier.layout { measurable, constraints ->
            val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = (constraints.maxHeight - 24.dp.roundToPx()).coerceAtLeast(0)))
            layout(constraints.maxWidth, constraints.maxHeight) {
                val margin = 8.dp.toPx()
                val x = (constraints.maxWidth * fraction - p.width / 2f).coerceIn(margin, (constraints.maxWidth - p.width - margin).coerceAtLeast(margin))
                p.place(x.roundToInt(), constraints.maxHeight - p.height - 18.dp.roundToPx())
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (board != null) {
            val aspect = board.frameWidth.toFloat() / board.frameHeight
            StoryboardThumb(
                sheets, state.details?.storyboards.orEmpty(), ms, duration,
                Modifier

                    .layout { measurable, constraints ->
                        val hMax = minOf(90.dp.toPx(), (constraints.maxHeight - 40.dp.toPx()) * 0.9f).coerceAtLeast(0f)
                        val w = minOf(160.dp.toPx(), hMax * aspect)
                        val p = measurable.measure(Constraints.fixed(w.roundToInt(), (w / aspect).roundToInt()))
                        layout(p.width, p.height) { p.place(0, 0) }
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceVariant),
            )
            Spacer(Modifier.height(6.dp))
        }
        Row(
            Modifier.clip(CircleShape).background(c.surfaceVariant).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(formatDuration(ms), color = c.onSurface, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            state.chapterAt(ms)?.let {
                Text(
                    " · $it", color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp),
                )
            }
        }
    }
}

fun Modifier.aspectFit(aspect: Float, cover: Boolean = false) = layout { measurable, constraints ->
    val boxW = constraints.maxWidth.toFloat()
    val boxH = if (constraints.hasBoundedHeight) constraints.maxHeight.toFloat() else boxW / aspect

    val byHeight = (boxW / boxH > aspect) != cover
    val w = (if (byHeight) boxH * aspect else boxW).roundToInt()
    val h = (if (byHeight) boxH else boxW / aspect).roundToInt()
    val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
    layout(boxW.roundToInt(), boxH.roundToInt()) {
        placeable.place(((boxW - w) / 2f).roundToInt(), ((boxH - h) / 2f).roundToInt())
    }
}

@Composable
fun FullscreenPlayer(state: PlayerState, onExit: () -> Unit) {
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()

    val pull = remember { Animatable(0f) }
    val shrinkRange = with(LocalDensity.current) { ExitShrinkRange.toPx() }

    val sliders = rememberFullscreenSliders()

    var locked by remember { mutableStateOf(false) }
    BackHandler(enabled = locked) { locked = false }

    val drawer = remember { Animatable(0f, visibilityThreshold = 0.0005f) }
    var drawerOpen by remember { mutableStateOf(false) }
    var drawerPx by remember { mutableFloatStateOf(1f) }
    fun settleDrawer(open: Boolean) {
        drawerOpen = open
        scope.launch {
            drawer.animateTo(
                if (open) 1f else 0f,
                when {
                    reduced -> snap()
                    open -> spring(dampingRatio = 0.84f, stiffness = 520f, visibilityThreshold = 0.0005f)
                    else -> tween(220, easing = Motion.Exit)
                },
            )
        }
    }

    LaunchedEffect(state.current?.id) { if (drawerOpen) settleDrawer(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val drawerHeight = minOf(196.dp, maxHeight * 0.56f)
        val commentsWidth = minOf(340.dp, maxWidth * 0.42f)
        val density = LocalDensity.current
        drawerPx = with(density) { drawerHeight.toPx() }

        Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
        VideoContent(
            state = state,
            fullscreen = true,
            onCollapse = onExit,
            onToggleFullscreen = onExit,
            locked = locked,
            onLock = { locked = true },
            onUnlock = { locked = false },

            controlsAlpha = { 1f - drawer.value },
            modifier = Modifier
                .fillMaxSize()
                .then(

                    if (locked || drawerOpen) Modifier
                    else Modifier.fullscreenGestures(
                        sliders,
                        onPull = { px -> scope.launch(start = CoroutineStart.UNDISPATCHED) { pull.snapTo(px) } },
                        onRelease = { exit ->

                            if (exit) onExit()
                            else scope.launch { pull.animateTo(0f, if (reduced) snap() else spring(dampingRatio = 0.8f, stiffness = 500f)) }
                        },
                        onDrawerPull = { px -> scope.launch(start = CoroutineStart.UNDISPATCHED) { drawer.snapTo((px / drawerPx).coerceIn(0f, 1f)) } },
                        onDrawerRelease = ::settleDrawer,
                    ),
                )
                .graphicsLayer {

                    val k = if (reduced) 1f else 1f - ExitShrink * (1f - exp(-pull.value / shrinkRange))
                    scaleX = k
                    scaleY = k
                },
        )
        }
        if (state.fullscreenComments) {
            CommentsColumn(
                state.comments,
                onClose = { state.fullscreenComments = false },
                modifier = Modifier.fillMaxHeight().width(commentsWidth),
            )
        }
        }
        LevelStack(sliders)
        if (drawerOpen || drawer.value > 0f) {

            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false).consume()
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        settleDrawer(false)
                    }
                },
            )
            FullscreenDrawer(
                state,
                onDrag = { dy -> scope.launch(start = CoroutineStart.UNDISPATCHED) { drawer.snapTo((drawer.value - dy / drawerPx).coerceIn(0f, 1f)) } },
                onDragEnd = { velocity -> settleDrawer(drawer.value > 0.6f && velocity < 1200f) },
                onPicked = { settleDrawer(false) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .heightIn(max = drawerHeight)
                    .graphicsLayer { translationY = (1f - drawer.value) * size.height },
            )
        }

        BackHandler(enabled = drawerOpen) { settleDrawer(false) }
    }
}

private const val ExitShrink = 0.12f

private val ExitShrinkRange = 140.dp

@Composable
internal fun SkipSegmentPill(segment: SponsorBlock.Segment, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .height(32.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(segment.category.color.copy(alpha = 0.92f))
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (segment.category.color.luminance() > 0.45f) Color(0xFF151515) else Color.White
        Text(stringResource(R.string.video_skip_segment, segment.category.short), color = ink, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Icon(Icons.Rounded.SkipNext, null, tint = ink, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun SkippedNote(state: PlayerState, modifier: Modifier) {
    val skip = SponsorBlock.lastSkip?.takeIf { it.videoId == state.current?.id } ?: return
    LaunchedEffect(skip) {
        delay(4_000)
        if (SponsorBlock.lastSkip == skip) SponsorBlock.lastSkip = null
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.video_skipped_segment, formatDuration(skip.segment.lengthMs), skip.segment.category.short),
            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.video_undo),
            color = skip.segment.category.color, fontSize = 12.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.pressable { state.undoSkip(skip) }.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualitySheet(state: PlayerState, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val details = state.details ?: return
    val chosen = QualityPreference.height
    val count = 1 + details.qualities.size
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(
                    text = "PLAYBACK QUALITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.primary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.video_quality),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
                state.playingFormat?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(R.string.video_quality_playing, it),
                        color = c.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            val playingNow = (state.decodedHeight?.let { "${it}p" } ?: details.quality)?.let { " · " + stringResource(R.string.video_quality_auto_playing, it) }.orEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                QualityRow(
                    title = stringResource(R.string.video_quality_auto),
                    subtitle = stringResource(R.string.video_quality_auto_best) + playingNow,
                    selected = chosen == null,
                    position = cardPositionOf(0, count),
                ) {
                    state.setQuality(null); onDismiss()
                }
                details.qualities.forEachIndexed { idx, h ->
                    QualityRow(
                        title = "${h}p",
                        subtitle = qualityTag(h),
                        selected = chosen == h,
                        position = cardPositionOf(idx + 1, count),
                    ) { state.setQuality(h); onDismiss() }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioSheet(state: PlayerState, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val tracks = state.audioTracks
    if (tracks.isEmpty()) return
    val active = state.activeAudioTrack
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(
                    text = "AUDIO TRACK",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.primary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.video_audio_track),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                tracks.forEachIndexed { idx, track ->
                    QualityRow(
                        title = track.title(tracks),
                        subtitle = track.tagText(),
                        selected = active?.id == track.id,
                        position = cardPositionOf(idx, tracks.size),
                    ) {
                        state.setAudioTrack(track)
                        onDismiss()
                    }
                }
            }
        }
    }
}

private enum class DropKind { Settings, Quality, Speed, Audio, Captions, Sleep, Aspect }

@Composable
private fun BoxScope.SettingsDrop(
    state: PlayerState,
    open: Boolean,
    anchor: Rect,
    boxHeight: Float,
    onClose: () -> Unit,
    onMoment: (Long) -> Unit,

    onAudioOnly: (() -> Unit)? = null,
    initialPage: DropKind? = null,
) {
    val shown = dropShown(open)
    if (shown <= 0f || anchor == Rect.Zero) return
    val currentClose by androidx.compose.runtime.rememberUpdatedState(onClose)
    var page by remember { mutableStateOf<DropKind?>(initialPage) }
    LaunchedEffect(open, initialPage) { if (open) page = initialPage }
    BackHandler(enabled = open && page != null && page != initialPage) { page = null }
    val reduced = rememberReducedMotion()
    val width = if (state.audioTracks.size > 1) AudioDropWidth else HubWidth
    fun picked(scope: CoroutineScope) { scope.launch { delay(420); currentClose() } }
    OverlayDrop(
        open, shown, anchor, boxHeight,
        title = stringResource(
            when (page) {
                DropKind.Quality -> R.string.video_drop_quality
                DropKind.Speed -> R.string.video_drop_speed
                DropKind.Captions -> R.string.video_drop_captions
                DropKind.Audio -> R.string.video_drop_audio
                DropKind.Sleep -> R.string.video_sleep_timer
                DropKind.Aspect -> R.string.video_aspect_ratio
                else -> R.string.video_settings
            },
        ).let { if (page == null) it.uppercase(AppLanguage.locale) else it },
        openAt = { openRow(state, page) },
        onClose = onClose,
        cardWidth = width,
        page = page,
        onBack = if (page != null && page != initialPage) ({ page = null }) else null,
    ) { scope ->
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val dir = if (targetState != null) 1 else -1
                if (reduced) fadeIn(snap()) togetherWith fadeOut(snap())
                else (slideInHorizontally(tween(240, easing = Motion.Emphasized)) { dir * it / 4 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(180, easing = Motion.Exit)) { -dir * it / 5 } + fadeOut(tween(120)))
            },
            label = "settingsDrop",
        ) { p ->
            Column {
                when (p) {
                    null -> HubRows(state, open, onAudioOnly, onClose, onMoment) { page = it }
                    DropKind.Quality -> QualityRows(state, open) { picked(scope) }
                    DropKind.Speed -> SpeedRows(state, open) { picked(scope) }
                    DropKind.Captions -> CaptionRows(state, open) { picked(scope) }
                    DropKind.Audio -> AudioRows(state, open) { picked(scope) }
                    DropKind.Sleep -> SleepRows(open) { picked(scope) }
                    DropKind.Aspect -> AspectRows(state, open) { picked(scope) }
                    DropKind.Settings -> Unit
                }
            }
        }
    }
}

private fun openRow(state: PlayerState, page: DropKind?): Int = when (page) {
    DropKind.Quality -> (listOf<Int?>(null) + state.details?.qualities.orEmpty()).indexOf(QualityPreference.height)
    DropKind.Audio -> state.audioTracks.indexOfFirst { it.id == state.activeAudioTrack?.id }
    DropKind.Aspect -> state.fullscreenAspect.ordinal
    DropKind.Sleep -> when {
        SleepTimer.atEndOfVideo -> SleepChoices.size
        SleepTimer.minutes > 0 -> SleepChoices.indexOf(SleepTimer.minutes) + 1
        else -> 0
    }
    else -> 0
}

@Composable
private fun HubRows(
    state: PlayerState, open: Boolean, onAudioOnly: (() -> Unit)?,
    onClose: () -> Unit, onMoment: (Long) -> Unit, onOpen: (DropKind) -> Unit,
) {
    val quality = (state.decodedHeight?.let { "${it}p" } ?: state.details?.quality).orEmpty()
    var savingMoment by remember { mutableStateOf(false) }
    HubRow(
        Icons.Rounded.Tune, stringResource(R.string.video_quality),
        when {
            state.current?.id?.let { Downloads.isReady(it) } == true -> listOf(stringResource(R.string.dl_offline), quality).filter { it.isNotBlank() }.joinDots()
            QualityPreference.height == null -> listOf(stringResource(R.string.video_quality_auto), quality).filter { it.isNotBlank() }.joinDots()
            else -> quality
        },
    ) { onOpen(DropKind.Quality) }
    HubRow(
        Icons.Rounded.Speed, stringResource(R.string.video_playback_speed),
        if (PlaybackSpeed.isNormal(state.speed)) stringResource(R.string.video_speed_normal) else PlaybackSpeed.label(state.speed) + "×",
    ) { onOpen(DropKind.Speed) }
    HubRow(
        Icons.Rounded.ZoomOutMap, stringResource(R.string.video_aspect_ratio),
        stringResource(fullscreenAspectLabelRes(state.fullscreenAspect)),
    ) { onOpen(DropKind.Aspect) }
    if (state.captions.tracks.isNotEmpty()) HubRow(
        Icons.Rounded.ClosedCaption, stringResource(R.string.video_captions),
        if (state.captions.on) state.captions.choice?.label.orEmpty() else stringResource(R.string.video_captions_off),
    ) { onOpen(DropKind.Captions) }
    if (state.audioTracks.size > 1) HubRow(
        Icons.Rounded.RecordVoiceOver, stringResource(R.string.video_audio_track),
        state.activeAudioTrack?.title(state.audioTracks).orEmpty(),
    ) { onOpen(DropKind.Audio) }
    if (onAudioOnly != null) HubRow(
        Icons.Outlined.Headphones, stringResource(R.string.video_audio_only),
        stringResource(if (AudioOnly.enabled) R.string.settings_on else R.string.settings_off),
        chevron = false,
    ) { if (open) onAudioOnly() }
    HubRow(
        Icons.Rounded.Bookmark, stringResource(R.string.moment_add),
        if (Moments.marks(state.current?.id).isEmpty()) "" else formatDuration(state.positionMs),
        chevron = false,
    ) { if (open) savingMoment = true }
    HubRow(
        Icons.Rounded.Bedtime, stringResource(R.string.video_sleep_timer),
        when {
            SleepTimer.atEndOfVideo -> stringResource(R.string.video_sleep_end)
            SleepTimer.minutes > 0 -> stringResource(R.string.video_sleep_min, SleepTimer.minutes.toString())
            else -> stringResource(R.string.video_sleep_off)
        },
    ) { onOpen(DropKind.Sleep) }
    if (savingMoment) {
        val id = state.current?.id
        val at = state.positionMs
        val existing = Moments.byVideo[id].orEmpty().firstOrNull { kotlin.math.abs(it.ms - at) <= 1_000L }
        MomentDialog(
            at = at,
            existing = existing,
            onDismiss = { savingMoment = false },
            onSave = { note ->
                Moments.add(id, existing?.ms ?: at, note)
                onMoment(existing?.ms ?: at)
                savingMoment = false
                onClose()
            },
            onRemove = {
                Moments.remove(id, existing?.ms ?: at)
                savingMoment = false
                onClose()
            },
        )
    }
}

@Composable
private fun MomentDialog(at: Long, existing: Moment?, onDismiss: () -> Unit, onSave: (String) -> Unit, onRemove: () -> Unit) {
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    val c = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.moment_add), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) },
        text = {
            Column {
                Text(formatDuration(at), color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                BasicTextField(
                    value = note,
                    onValueChange = { note = it },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.merge(TextStyle(color = c.onSurface, fontSize = 15.sp)),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceContainerHighest).padding(12.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(note) }) { Text(stringResource(R.string.moment_save)) } },
        dismissButton = {
            Row {
                if (existing != null) TextButton(onClick = onRemove) { Text(stringResource(R.string.moment_remove), color = c.error) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancel)) }
            }
        },
        containerColor = c.surfaceContainerHigh,
    )
}

private val SleepChoices = listOf(15, 30, 45, 60)

@Composable
private fun SleepRows(open: Boolean, onPicked: () -> Unit) {
    val off = SleepTimer.minutes == 0 && !SleepTimer.atEndOfVideo
    DropRow(title = stringResource(R.string.video_sleep_off), tag = null, selected = off) {
        if (!open) return@DropRow
        SleepTimer.clear()
        onPicked()
    }
    SleepChoices.forEach { minutes ->
        DropRow(
            title = stringResource(R.string.video_sleep_min, minutes.toString()),
            tag = null,
            selected = SleepTimer.minutes == minutes,
        ) {
            if (!open) return@DropRow
            SleepTimer.set(minutes)
            onPicked()
        }
    }
    DropRow(title = stringResource(R.string.video_sleep_end), tag = null, selected = SleepTimer.atEndOfVideo) {
        if (!open) return@DropRow
        SleepTimer.setEndOfVideo(true)
        onPicked()
    }
}

@Composable
private fun HubRow(icon: ImageVector, title: String, value: String, chevron: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(bottom = DropRowGap)
            .fillMaxWidth()
            .height(HubRowHeight)
            .pressable(pressedScale = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(11.dp))
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        Text(
            value, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Right, modifier = Modifier.weight(1f),
        )
        if (chevron) Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun AspectRows(state: PlayerState, open: Boolean, onPicked: () -> Unit) {
    FullscreenAspect.entries.forEach { aspect ->
        DropRow(
            title = stringResource(fullscreenAspectLabelRes(aspect)),
            tag = null,
            selected = state.fullscreenAspect == aspect,
        ) {
            if (!open) return@DropRow
            state.setFullscreenAspectSetting(aspect)
            onPicked()
        }
    }
}

@Composable
private fun AudioRows(state: PlayerState, open: Boolean, onPicked: () -> Unit) {
    val tracks = state.audioTracks
    var pickedId by remember(state.details?.item?.id, state.activeAudioTrack?.id) { mutableStateOf(state.activeAudioTrack?.id) }
    tracks.forEach { track ->
        DropRow(title = track.title(tracks), tag = track.tagText(), selected = pickedId == track.id) {
            if (!open) return@DropRow
            pickedId = track.id
            state.setAudioTrack(track)
            onPicked()
        }
    }
}

@Composable
private fun CaptionRows(state: PlayerState, open: Boolean, onPicked: () -> Unit) {
    val cap = state.captions

    val options = remember { captionOptions(cap, all = false).filterIsInstance<CaptionOption.Pick>() }
    DropRow(title = stringResource(R.string.video_captions_off), tag = null, selected = !cap.on) {
        if (!open) return@DropRow
        cap.turn(false)
        onPicked()
    }
    options.forEach { option ->
        DropRow(
            title = option.title,
            tag = when {
                option.choice.translateTo == null -> if (option.choice.track.auto) stringResource(R.string.video_captions_tag_auto) else null
                option.busy -> stringResource(R.string.video_captions_tag_downloading)
                option.ready -> stringResource(R.string.video_captions_tag_translated)
                else -> stringResource(R.string.video_captions_tag_download)
            },
            selected = cap.shows(option),
        ) {
            if (!open) return@DropRow
            cap.pick(option.choice)
            onPicked()
        }
    }
}

@Composable
private fun QualityRows(state: PlayerState, open: Boolean, onPicked: () -> Unit) {
    val details = state.details ?: return
    val rows = remember(details) { listOf<Int?>(null) + details.qualities }
    var picked by remember { mutableStateOf(QualityPreference.height) }
    val playing = state.decodedHeight?.let { "${it}p" } ?: details.quality
    rows.forEach { h ->
        DropRow(
            title = if (h == null) stringResource(R.string.video_quality_auto) else "${h}p",
            tag = if (h == null) playing else qualityTag(h),
            selected = picked == h,
        ) {
            if (!open) return@DropRow
            picked = h
            if (h != QualityPreference.height) state.setQuality(h)
            onPicked()
        }
    }
}

@Composable
private fun SpeedRows(state: PlayerState, open: Boolean, onPicked: () -> Unit) {
    var picked by remember { mutableFloatStateOf(PlaybackSpeed.snap(state.speed)) }
    val rows = remember {
        val custom = picked.takeIf { s -> SpeedPresets.none { abs(it - s) < PlaybackSpeed.STEP / 2 } }
        (SpeedPresets + listOfNotNull(custom)).sorted()
    }
    fun same(a: Float, b: Float) = abs(a - b) < PlaybackSpeed.STEP / 2
    rows.forEach { s ->
        DropRow(
            title = PlaybackSpeed.label(s) + "×",
            tag = when {
                PlaybackSpeed.isNormal(s) -> stringResource(R.string.video_speed_normal)
                SpeedPresets.none { same(it, s) } -> stringResource(R.string.video_speed_custom)
                else -> null
            },
            selected = same(picked, s),
        ) {
            if (!open) return@DropRow
            picked = s
            state.commitSpeed(s)
            onPicked()
        }
    }
    Spacer(Modifier.height(5.dp))
    DropRow(title = stringResource(R.string.video_speed_every_video), tag = null, selected = PlaybackSpeed.remember) { if (open) state.toggleRememberSpeed() }
}

internal val SpeedPresets = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)

@Composable
private fun dropShown(open: Boolean): Float {
    val reduced = rememberReducedMotion()
    val shown by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = if (reduced) tween(0) else if (open) tween(420, easing = Motion.Pop) else tween(220, easing = Motion.Exit),
        label = "overlayDrop",
    )
    return shown
}

@Composable
private fun BoxScope.OverlayDrop(
    open: Boolean,
    shown: Float,
    anchor: Rect,
    boxHeight: Float,
    title: String,
    openAt: () -> Int,
    onClose: () -> Unit,
    cardWidth: Dp = DropWidth,

    page: Any? = null,

    onBack: (() -> Unit)? = null,
    rows: @Composable ColumnScope.(CoroutineScope) -> Unit,
) {
    val currentClose by androidx.compose.runtime.rememberUpdatedState(onClose)
    if (open) {
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitEachGesture {

                    awaitFirstDown(requireUnconsumed = false).consume()
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    currentClose()
                }
            },
        )
    }
    val density = LocalDensity.current
    val gap = with(density) { 8.dp.toPx() }
    val width = with(density) { cardWidth.toPx() }

    val room = with(density) { (boxHeight - anchor.bottom - gap).toDp() } - DropBottomReserve
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    LaunchedEffect(page) {

        withFrameNanos { }
        val index = openAt().coerceAtLeast(0)
        val row = with(density) { (DropRowHeight + DropRowGap).toPx() }
        val top = with(density) { DropHeaderHeight.toPx() } + index * row
        scroll.scrollTo((top - (scroll.viewportSize - row) / 2f).roundToInt().coerceAtLeast(0))
    }
    Column(
        Modifier
            .offset { IntOffset((anchor.right - width).roundToInt(), (anchor.bottom + gap).roundToInt()) }
            .width(cardWidth)
            .heightIn(max = room.coerceAtLeast(DropHeaderHeight + DropRowHeight * 2))
            .graphicsLayer {
                val s = 0.4f + 0.6f * shown
                scaleX = s
                scaleY = s
                alpha = (shown * 3f).coerceIn(0f, 1f)

                transformOrigin = TransformOrigin(1f - anchor.width / 2f / size.width, -10.dp.toPx() / size.height)
                shape = RoundedCornerShape(22.dp)
                clip = true
            }
            .background(Color(0xFF121216).copy(alpha = 0.72f))
            .verticalScroll(scroll)
            .padding(6.dp),
    ) {
        if (onBack != null) {
            Row(
                Modifier.height(BackRowHeight).fillMaxWidth().pressable(pressedScale = 0.97f, onClick = onBack).padding(start = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.ui_back), tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp, maxLines = 1)
            }
        } else Text(
            title,
            color = Color.White.copy(alpha = 0.55f), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp,
            maxLines = 1,
            modifier = Modifier.height(DropHeaderHeight).padding(start = 12.dp, top = 6.dp),
        )
        rows(scope)
    }
}

@Composable
private fun DropRow(title: String, tag: String?, selected: Boolean, onClick: () -> Unit) {
    val reduced = rememberReducedMotion()
    val check by animateFloatAsState(
        if (selected) 1f else 0f,
        if (reduced) tween(0) else if (selected) tween(380, easing = Motion.Pop) else tween(150),
        label = "dropCheck",
    )
    val fill by animateFloatAsState(if (selected) 0.16f else 0f, tween(if (reduced) 0 else 250), label = "dropFill")
    Row(
        Modifier
            .padding(bottom = DropRowGap)
            .fillMaxWidth()
            .height(DropRowHeight)
            .pressable(pressedScale = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = fill))
            .padding(start = 12.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        Text(
            tag.orEmpty(),
            color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Rounded.Check, if (selected) stringResource(R.string.video_selected) else null, tint = Color.White,
            modifier = Modifier.size(18.dp).graphicsLayer {
                scaleX = 0.3f + 0.7f * check
                scaleY = 0.3f + 0.7f * check
                alpha = check.coerceIn(0f, 1f)
            },
        )
    }
}

private val DropWidth = 184.dp

private val HubWidth = 240.dp
private val HubRowHeight = 40.dp

private val BackRowHeight = 34.dp
private val AudioDropWidth = 264.dp
private val DropRowHeight = 38.dp
private val DropRowGap = 1.dp
private val DropHeaderHeight = 24.dp

private val DropBottomReserve = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedSheet(state: PlayerState, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {

        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(
                stringResource(R.string.video_speed),
                fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp),
            )
            SpeedPanelContent(state)
            Spacer(Modifier.height(28.dp))
        }
    }
}

internal fun qualityTag(height: Int): String? = when {
    height >= 2160 -> "4K"
    height >= 1440 -> "QHD"
    height >= 1080 -> str(R.string.video_quality_full_hd)
    height >= 720 -> "HD"
    height <= 240 -> str(R.string.video_quality_data_saver)
    else -> null
}

@Composable
internal fun QualityRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    position: CardPosition = CardPosition.Single,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    GroupedCard(
        position = position,
        containerColor = if (selected) c.primaryContainer else c.surfaceContainerHigh,
        borderColor = if (selected) c.primary else null,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularIconWell(
                icon = Icons.Rounded.HighQuality,
                size = 38.dp,
                iconSize = 19.dp,
                containerColor = if (selected) c.primary else c.surfaceContainerHighest,
                contentColor = if (selected) c.onPrimary else c.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) c.onPrimaryContainer else c.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) c.onPrimaryContainer.copy(alpha = 0.8f) else c.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(c.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.video_selected),
                        tint = c.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private enum class WebFallbackState { TryingEmbed, TryingMobile, Playing, NeedsLogin }

@Composable
internal fun BoxScope.ErrorPanel(message: String, state: PlayerState, onCollapse: () -> Unit) {
    val videoId = state.current?.id?.takeIf { it.isNotBlank() }
    val sessionKey = Account.revision
    var webNeedsLogin by remember(videoId, sessionKey, message) { mutableStateOf(false) }
    if (state.botCheck && videoId != null && !webNeedsLogin) {
        EmbeddedYouTubePlayer(
            videoId = videoId,
            onPauseExo = { state.controller?.pause() },
            onNeedsLogin = { webNeedsLogin = true },
            thumbnailUrl = state.current?.thumbnail,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    val needsLogin = webNeedsLogin || message.contains("sign in", ignoreCase = true)
    val displayMessage = if (webNeedsLogin) stringResource(R.string.player_error_bot_check) else message
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)))
    Column(
        Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            if (needsLogin) Icons.Rounded.Lock else Icons.Rounded.ErrorOutline,
            null,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(displayMessage, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        val openSignIn = LocalSignInOpener.current
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (needsLogin && openSignIn != null) {
                Box(
                    Modifier.pressable(onClick = openSignIn).clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 18.dp, vertical = 9.dp),
                ) { Text(stringResource(R.string.ui_sign_in), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1) }
            }
            Box(
                Modifier.pressable(onClick = { webNeedsLogin = false; state.retry() }).clip(CircleShape).background(Color.White).padding(horizontal = 18.dp, vertical = 9.dp),
            ) { Text(stringResource(R.string.video_try_again), color = Color(0xFF141414), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1) }
        }
    }
}

@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedYouTubePlayer(
    videoId: String,
    onPauseExo: () -> Unit,
    onNeedsLogin: () -> Unit,
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val safeId = remember(videoId) { videoId.replace(Regex("[^A-Za-z0-9_-]"), "") }
    val sessionRevision = Account.revision
    val signedIn = Account.signedIn && !GuestMode.active
    val appOrigin = remember(context) { "https://${context.packageName}" }
    var stage by remember(safeId, sessionRevision) {
        mutableStateOf(if (signedIn) WebFallbackState.TryingMobile else WebFallbackState.TryingEmbed)
    }
    var mobileLoaded by remember(safeId, sessionRevision) { mutableStateOf(false) }

    val pinPlayerJs = remember {
        """
        (function() {
            if (location.hostname.indexOf('youtube.com') === -1 || location.pathname !== '/watch') return;
            var id = 'hitube-stage-style';
            if (!document.getElementById(id)) {
                var s = document.createElement('style');
                s.id = id;
                s.textContent = 'html,body{margin:0!important;padding:0!important;background:#000!important;overflow:hidden!important;}' +
                    'ytm-mobile-topbar-renderer,#header-bar,ytm-item-section-renderer,ytm-single-column-watch-next-results-renderer,#below,ytm-app-banner,.slim-video-information-content,ytm-engagement-panel-section-list-renderer{display:none!important;}' +
                    '#player-container-id,.player-container,.html5-video-player{position:fixed!important;inset:0!important;width:100vw!important;height:100vh!important;max-width:100vw!important;max-height:100vh!important;z-index:2147483647!important;background:#000!important;}' +
                    'video{width:100vw!important;height:100vh!important;object-fit:contain!important;}';
                (document.head || document.documentElement).appendChild(s);
            }
            var v = document.querySelector('video');
            if (v && v.paused) { v.play().catch(function(){}); }
        })();
        """.trimIndent()
    }
    val mobileProbeJs = remember {
        """
        (function() {
            var ps = (window.ytInitialPlayerResponse && window.ytInitialPlayerResponse.playabilityStatus) || null;
            if (ps) {
                var st = (ps.status || '').toUpperCase();
                var rs = (ps.reason || '').toLowerCase();
                if (st === 'LOGIN_REQUIRED' || rs.indexOf('not a bot') !== -1 || rs.indexOf('sign in to confirm') !== -1) {
                    return 'login';
                }
            }
            var v = document.querySelector('video');
            if (v && (v.videoWidth > 0 || v.readyState >= 2 || v.currentTime > 0)) {
                return 'playing';
            }
            var txt = ((document.body && document.body.innerText) || '').toLowerCase();
            if (txt.indexOf('not a bot') !== -1 || txt.indexOf('sign in to confirm') !== -1) {
                return 'login';
            }
            return 'loading';
        })();
        """.trimIndent()
    }
    val embedHtml = remember(safeId, appOrigin) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
            <meta name="referrer" content="strict-origin-when-cross-origin">
            <style>
                html,body,#player,iframe{margin:0;padding:0;width:100vw;height:100vh;background:#000;border:0;overflow:hidden;}
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script>
                window.__htState = '';
                var tag = document.createElement('script');
                tag.src = 'https://www.youtube.com/iframe_api';
                tag.onerror = function() { window.__htState = 'error:api'; };
                document.head.appendChild(tag);
                function onYouTubeIframeAPIReady() {
                    try {
                        new YT.Player('player', {
                            host: 'https://www.youtube-nocookie.com',
                            width: '100%',
                            height: '100%',
                            videoId: '$safeId',
                            playerVars: {
                                autoplay: 1,
                                playsinline: 1,
                                rel: 0,
                                modestbranding: 1,
                                iv_load_policy: 3,
                                cc_load_policy: ${if (CaptionSettings.show == CaptionSettings.Show.Always) 1 else 0},
                                fs: 1,
                                origin: '$appOrigin'
                            },
                            events: {
                                onReady: function(e) {
                                    if (!window.__htState) window.__htState = 'ready';
                                    try { e.target.playVideo(); } catch (_) {}
                                },
                                onStateChange: function(e) {
                                    if (e.data === 1 || e.data === 3) {
                                        window.__htState = 'playing';
                                    } else if (e.data === 2 && window.__htState !== 'playing') {
                                        window.__htState = 'ready';
                                    }
                                },
                                onError: function(e) {
                                    window.__htState = 'error:' + e.data;
                                }
                            }
                        });
                    } catch (err) {
                        window.__htState = 'error:init';
                    }
                }
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    LaunchedEffect(safeId) { onPauseExo() }
    val webView = remember(safeId, sessionRevision) {
        android.webkit.WebView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            val cookies = android.webkit.CookieManager.getInstance()
            cookies.setAcceptCookie(true)
            cookies.setAcceptThirdPartyCookies(this, true)
            if (signedIn) {
                val pairs = Account.cookiePairs()
                if (pairs.isNotEmpty()) {
                    pairs.forEach { (name, value) ->
                        val attr = "$name=$value; Domain=.youtube.com; Path=/; Secure"
                        cookies.setCookie("https://www.youtube.com", attr)
                        cookies.setCookie("https://m.youtube.com", attr)
                    }
                    cookies.flush()
                }
            }
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.userAgentString = android.webkit.WebSettings.getDefaultUserAgent(context).replace("; wv", "")
            webChromeClient = android.webkit.WebChromeClient()
            webViewClient = object : android.webkit.WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: android.webkit.WebView?,
                    request: android.webkit.WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return true
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme != "https" && scheme != "http") return true
                    val host = uri.host?.lowercase().orEmpty()
                    return !(host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") ||
                        host.endsWith("youtu.be") || host.endsWith("googlevideo.com") ||
                        host.endsWith("google.com") || host.endsWith("gstatic.com") ||
                        host.endsWith("googleapis.com") || host.endsWith("ytimg.com") ||
                        host == context.packageName.lowercase())
                }
            }
        }
    }

    LaunchedEffect(webView, stage) {
        when (stage) {
            WebFallbackState.TryingEmbed -> {
                webView.loadDataWithBaseURL(appOrigin, embedHtml, "text/html", "utf-8", null)
                var readyAt = 0L
                val startedAt = android.os.SystemClock.elapsedRealtime()
                while (stage == WebFallbackState.TryingEmbed) {
                    delay(350)
                    val raw = kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                        webView.evaluateJavascript("window.__htState || ''") { res ->
                            if (cont.isActive) cont.resumeWith(Result.success(res?.trim('"').orEmpty()))
                        }
                    }
                    when {
                        raw == "playing" -> {
                            stage = WebFallbackState.Playing
                            return@LaunchedEffect
                        }
                        raw.startsWith("error:") -> {
                            stage = WebFallbackState.TryingMobile
                            return@LaunchedEffect
                        }
                        raw == "ready" -> {
                            if (readyAt == 0L) readyAt = android.os.SystemClock.elapsedRealtime()
                            if (android.os.SystemClock.elapsedRealtime() - readyAt >= 2_200L) {
                                stage = WebFallbackState.Playing
                                return@LaunchedEffect
                            }
                        }
                    }
                    if (android.os.SystemClock.elapsedRealtime() - startedAt >= 6_500L) {
                        stage = WebFallbackState.TryingMobile
                        return@LaunchedEffect
                    }
                }
            }
            WebFallbackState.TryingMobile -> {
                if (!mobileLoaded) {
                    mobileLoaded = true
                    webView.loadUrl("https://m.youtube.com/watch?v=$safeId")
                }
                val startedAt = android.os.SystemClock.elapsedRealtime()
                while (stage == WebFallbackState.TryingMobile) {
                    delay(400)
                    val raw = kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                        webView.evaluateJavascript(mobileProbeJs) { res ->
                            if (cont.isActive) cont.resumeWith(Result.success(res?.trim('"').orEmpty()))
                        }
                    }
                    when (raw) {
                        "playing" -> {
                            webView.evaluateJavascript(pinPlayerJs, null)
                            stage = WebFallbackState.Playing
                            return@LaunchedEffect
                        }
                        "login" -> {
                            stage = WebFallbackState.NeedsLogin
                            onNeedsLogin()
                            return@LaunchedEffect
                        }
                    }
                    if (android.os.SystemClock.elapsedRealtime() - startedAt >= 8_000L) {
                        if (signedIn) {
                            webView.evaluateJavascript(pinPlayerJs, null)
                            stage = WebFallbackState.Playing
                        } else {
                            stage = WebFallbackState.NeedsLogin
                            onNeedsLogin()
                        }
                        return@LaunchedEffect
                    }
                }
            }
            WebFallbackState.Playing, WebFallbackState.NeedsLogin -> Unit
        }
    }

    androidx.compose.runtime.DisposableEffect(webView) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.onPause()
                webView.destroy()
            }
        }
    }
    Box(modifier.background(Color.Black)) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize().background(Color.Black),
        )
        if (stage == WebFallbackState.TryingEmbed || stage == WebFallbackState.TryingMobile) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Thumbnail(thumbnailUrl, Modifier.fillMaxSize(), radius = 0)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
                GoogleExpressiveLoadingIndicator(
                    size = 42.dp,
                    contained = false,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

private const val SeekBurstWindowMs = 600L

@Composable
private fun SeekBurstPill(side: Int, seconds: Int, taps: Int, active: Boolean, fullscreen: Boolean) {
    val reduced = rememberReducedMotion()
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(if (reduced) 0 else if (active) 140 else 200, easing = Motion.Emphasized),
        label = "seekPillAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (active || reduced) 1f else 0.4f,
        animationSpec = if (active) spring(dampingRatio = 0.5f, stiffness = 500f) else tween(200, easing = Motion.Emphasized),
        label = "seekPillScale",
    )
    val squishX = remember { Animatable(1f) }
    val squishY = remember { Animatable(1f) }
    val dash = remember { Animatable(0f) }
    val sparks = remember { Animatable(1f) }
    LaunchedEffect(taps) {
        if (taps == 0 || reduced) return@LaunchedEffect
        launch { squishX.animateTo(1f, keyframes { durationMillis = 440; 1.14f at 120; 0.96f at 270 }) }
        launch { squishY.animateTo(1f, keyframes { durationMillis = 440; 0.88f at 120; 1.04f at 270 }) }
        launch { dash.animateTo(0f, keyframes { durationMillis = 380; 1f at 115 }) }
        launch { sparks.snapTo(0f); sparks.animateTo(1f, tween(520, easing = Motion.Emphasized)) }
    }
    val sparkColor = MaterialTheme.colorScheme.primary
    val font = if (fullscreen) 20.sp else 16.sp
    Row(
        Modifier
            .layout { measurable, constraints ->
                val pill = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val centerX = constraints.maxWidth * (if (side < 0) 0.22f else 0.78f)
                    pill.place((centerX - pill.width / 2f).roundToInt(), (constraints.maxHeight - pill.height) / 2)
                }
            }
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale * squishX.value
                scaleY = scale * squishY.value
            }
            .drawBehind {
                val t = sparks.value
                if (t >= 1f) return@drawBehind

                val reach = size.width / 2f + 16.dp.toPx()
                for (i in 0 until 8) {
                    val a = (i / 8f + 1f / 16f) * 2f * PI.toFloat()
                    val from = Offset(cos(a) * size.width * 0.36f, sin(a) * 12.dp.toPx())
                    val to = Offset(cos(a) * reach, sin(a) * reach * 0.62f)
                    drawCircle(
                        (if (i % 2 == 0) sparkColor else Color.White).copy(alpha = 1f - t),
                        radius = 3.5.dp.toPx() * (1f - 0.65f * t),
                        center = center + from + (to - from) * t,
                    )
                }
            }
            .height(if (fullscreen) 48.dp else 40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .padding(start = if (fullscreen) 14.dp else 11.dp, end = if (fullscreen) 18.dp else 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (side < 0) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(if (fullscreen) 28.dp else 22.dp)
                .graphicsLayer { translationX = side * 6.dp.toPx() * dash.value },
        )
        Spacer(Modifier.width(8.dp))
        Text(if (side < 0) "−" else "+", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = font)
        RollingText("$seconds", Color.White, up = true, fontSize = font)
    }
}

private fun fillScale(w: Float, h: Float, aspect: Float): Float {
    if (w <= 0f || h <= 0f || aspect <= 0f) return 1f
    val stage = w / h
    return max(stage / aspect, aspect / stage)
}

internal fun fullscreenScale(zoom: Float, fillX: Float, fillY: Float): Size {
    val cover = max(fillX, fillY)
    if (zoom <= 1f) {
        val s = 1f + (cover - 1f) * zoom.coerceIn(0f, 1f)
        return Size(s, s)
    }
    val t = (zoom - 1f).coerceIn(0f, 1f)
    return Size(cover + (fillX - cover) * t, cover + (fillY - cover) * t)
}

private const val ZoomDecide = 0.04f

private const val ZoomStretch = 0.06f

private const val ZoomFlingMax = 8f

private fun stretched(raw: Float, fill: Float): Float {
    fun give(over: Float) = ZoomStretch * (1f - exp(-over / (2f * ZoomStretch)))
    return when {
        raw > fill -> fill * (1f + give(raw / fill - 1f))
        raw < 1f -> 1f - give(1f - raw)
        else -> raw
    }
}

@Composable
private fun FastHoldPill(
    shown: Boolean,
    locked: Boolean,
    speed: Float,
    fullscreen: Boolean,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val c = MaterialTheme.colorScheme
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(if (reduced) 0 else if (shown) 140 else 200, easing = Motion.Emphasized),
        label = "holdPillAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (shown || reduced) 1f else 0.6f,
        animationSpec = if (shown) spring(dampingRatio = 0.5f, stiffness = 500f) else tween(200, easing = Motion.Emphasized),
        label = "holdPillScale",
    )
    if (alpha <= 0f) return
    val dash = remember { Animatable(0f) }
    LaunchedEffect(shown, reduced) {
        if (!shown || reduced) { dash.snapTo(0f); return@LaunchedEffect }
        while (true) dash.animateTo(0f, keyframes { durationMillis = 700; 1f at 220 })
    }
    val font = if (fullscreen) 18.sp else 15.sp
    val label = "${PlaybackSpeed.label(speed)}×"
    val pillBg = if (locked) c.primary.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.56f)
    val contentColor = if (locked) c.onPrimary else Color.White
    Row(
        modifier
            .graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }
            .height(if (fullscreen) 44.dp else 38.dp)
            .clip(CircleShape)
            .background(pillBg)
            .then(if (locked) Modifier.pressable(pressedScale = 0.95f, onClick = onUnlock) else Modifier)
            .padding(horizontal = if (fullscreen) 16.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (locked) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (fullscreen) 18.dp else 16.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(label, color = contentColor, fontWeight = FontWeight.ExtraBold, fontSize = font)
        Spacer(Modifier.width(5.dp))
        Icon(
            Icons.Rounded.FastForward,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(if (fullscreen) 22.dp else 19.dp)
                .graphicsLayer { translationX = 3.dp.toPx() * dash.value },
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (locked) "· Tap to unlock" else "· ↓ Lock",
            color = contentColor.copy(alpha = if (locked) 0.92f else 0.80f),
            fontWeight = FontWeight.SemiBold,
            fontSize = if (fullscreen) 13.sp else 11.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
fun MorphPlayButton(
    playing: Boolean,
    buffering: Boolean,
    size: Dp,
    container: Color,
    content: Color,
    enabled: Boolean = true,
    backdrop: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val reduced = rememberReducedMotion()
    val radius by animateDpAsState(
        targetValue = if (playing) size * 0.33f else size / 2,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "playShape",
    )
    Box(
        modifier = Modifier
            .size(size)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(RoundedCornerShape(radius))
            .then(backdrop)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        if (buffering) {
            GoogleExpressiveLoadingIndicator(size = size * 0.48f, contained = false, color = content)
        } else {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(if (playing) R.string.video_pause else R.string.video_play),
                tint = content,
                modifier = Modifier.size(size * 0.46f),
            )
        }
    }
}

@Composable
private fun Scrubber(
    segments: List<SponsorBlock.Segment>,
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onPreview: (Long) -> Unit,
    onSeek: (Long) -> Unit,
    track: Color = Color.White.copy(alpha = 0.3f),
    buffered: Color = Color.White.copy(alpha = 0.5f),
    played: Color = Color.White,
    trackHeight: Dp = 4.dp,
    knob: Dp = 7.dp,
    knobDragging: Dp = 9.dp,
    chapters: List<Long> = emptyList(),
    moments: List<Long> = emptyList(),
    momentColor: Color = Color.White,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val duration = durationMs.coerceAtLeast(1L)
    val playedFraction = dragFraction ?: (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val bufferedFraction = (bufferedMs.toFloat() / duration).coerceIn(0f, 1f)
    val knobRadius by animateDpAsState(if (dragFraction != null) knobDragging else knob, label = "knob")
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)

            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .pointerInput(enabled, durationMs) {
                if (!enabled || durationMs <= 0) return@pointerInput
                detectTapGestures { offset -> onSeek((offset.x / size.width * durationMs).toLong()) }
            }
            .pointerInput(enabled, durationMs) {
                if (!enabled || durationMs <= 0) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        onPreview((dragFraction!! * durationMs).toLong())
                    },
                    onDragEnd = {
                        dragFraction?.let { onSeek((it * durationMs).toLong()) }
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null },
                ) { change, _ ->
                    change.consume()
                    dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    onPreview((dragFraction!! * durationMs).toLong())
                }
            },
    ) {
        val trackH = trackHeight.toPx()
        val y = size.height / 2f - trackH / 2f
        val r = CornerRadius(trackH / 2f)
        drawRoundRect(track, Offset(0f, y), Size(size.width, trackH), r)
        drawRoundRect(buffered, Offset(0f, y), Size(size.width * bufferedFraction, trackH), r)
        drawRoundRect(played, Offset(0f, y), Size(size.width * playedFraction, trackH), r)

        segments.forEach { seg ->
            val x0 = size.width * (seg.startMs.toFloat() / duration).coerceIn(0f, 1f)
            val x1 = size.width * (seg.endMs.toFloat() / duration).coerceIn(0f, 1f)
            if (x1 > x0) drawRect(seg.category.color, Offset(x0, y), Size(x1 - x0, trackH))
        }

        moments.forEach { ms ->
            val x = size.width * (ms.toFloat() / duration)
            if (x in 0f..size.width) drawCircle(momentColor, radius = 3.dp.toPx(), center = Offset(x, y - 5.dp.toPx()))
        }
        val gap = EdgeChapterGap.toPx()
        chapters.forEach { start ->
            val x = size.width * (start.toFloat() / duration)
            if (x > 0f && x < size.width) drawRect(Color.Black, Offset(x - gap / 2f, y), Size(gap, trackH), blendMode = BlendMode.Clear)
        }
        drawCircle(played, radius = knobRadius.toPx(), center = Offset(size.width * playedFraction, size.height / 2f))
    }
}
