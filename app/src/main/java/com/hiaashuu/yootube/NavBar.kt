package com.hiaashuu.yootube

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

internal val NavHeight = 64.dp
internal val NavWidth = 360.dp

private val DockGap = 4.dp
private val DockTileInsetX = 2.dp
private val DockTileInsetY = 2.dp
private val DockTileCorner = 16.dp
private val DockRailMarkWidth = 3.dp
private val DockRailMarkHeight = 18.dp
private val DockRestElevation = 0.dp
private val DockLabelSize = 10.sp
private val DockLabelLeading = 12.sp

internal val PlaySlotWidth = 102.dp
internal val SeekSlotWidth = 51.dp
internal val BarPadding = 6.dp

internal val PlayerBarPadding = 5.dp
internal val PlayerBarGap = 5.dp
internal val CompactBarWidth = PlayerBarPadding * 2 + SideSlotWidth * 2 + SeekSlotWidth * 2 + PlaySlotWidth + PlayerBarGap * 4

internal val PlayerRowHeight = 67.dp
internal val PlayerProgressRoom = 8.dp
internal val PlayerTopRoom = PlayerProgressRoom
internal val PlayerBarHeight = PlayerTopRoom + PlayerRowHeight + PlayerProgressRoom
internal val PlayerBarLift = 36.dp

internal val PlayerBarRaise = PlayerBarLift + PlayerBarHeight - NavHeight
private val PlayerIconSize = 26.dp

private const val TabsExitStart = 0.02f
private const val TabsExitEnd = 0.28f
private const val PillTravelStart = 0.06f
private const val PillTravelEnd = 0.66f
private const val PlayEnterStart = 0.22f
private const val SeekEnterStart = 0.28f
private const val KeyEnterStart = 0.36f
private const val ControlEnterSpan = 0.4f
private const val NarrowStart = 0.1f
private const val NarrowEnd = 0.75f
private const val GrowStart = 0.2f
private const val GrowEnd = 0.85f

private const val LiftStart = 0.22f
private const val LiftEnd = 0.92f
private const val LiftOvershoot = 1.1f

private const val BarBurstWindowMs = 700L

internal fun dockLabel(full: String, short: String?, fullWidthPx: Float, maxWidthPx: Float): String =
    if (short.isNullOrBlank() || maxWidthPx <= 0f || fullWidthPx <= maxWidthPx) full else short

internal fun dockRestRadius(dockPx: Float, playerPx: Float, morph: Float): Float =
    lerpF(dockPx, playerPx, morph.coerceIn(0f, 1f))

@Composable
internal fun NavPill(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    player: PlayerState,
    morph: PlayerMorph,
    controlsActive: Boolean,
    bar: PlayerBarState,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    shorts: () -> Float = { 0f },
    compact: Float = 0f,
    tabsEnabled: Boolean = true,
    fade: () -> Float = { 1f },
) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    val reduced = rememberReducedMotion()
    SideEffect { bar.reduced = reduced }
    val density = LocalDensity.current
    var tabsWidth by remember { mutableIntStateOf(0) }
    val labelMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

    val maxBarWidth = with(density) { (LocalConfiguration.current.screenWidthDp.dp - 32.dp).toPx() }
    val pip = LocalPictureInPicture.current
    val scope = rememberCoroutineScope()

    val progress = { if (PlayerControls.inBar) morph.progress.value else 0f }
    val gate = { barGate(progress()) }
    val onPick: (BarTool) -> Unit = { tool -> pickTool(tool, bar, player, pip, onFullscreen) }
    val tools = barTools(player, pip)
    val hasChapters = !player.details?.chapters.isNullOrEmpty()
    val chapterRows = rememberChapterRowHeights(player)
    SideEffect { bar.tools = tools; bar.hasChapters = hasChapters; bar.chapterRows = chapterRows }
    val sheets = rememberStoryboardSheets(player)

    val rowScale = with(density) { (maxBarWidth / CompactBarWidth.toPx()).coerceAtMost(1f) }
    val anchors = remember { BarAnchors() }
    val burst = remember { BarBurst() }
    val played = rememberPlayedFraction(player)
    val playInteraction = remember { MutableInteractionSource() }
    val playPressed by playInteraction.collectIsPressedAsState()
    val playScale = animateFloatAsState(if (playPressed && !reduced) 0.94f else 1f, spring(dampingRatio = 0.6f, stiffness = 1400f), label = "playPress")

    LaunchedEffect(player.current?.id) {
        var initialized = false
        var previous: String? = null
        snapshotFlow { player.chapterAt(player.positionMs) }.collect { chapter ->
            if (!initialized) {
                initialized = true
                previous = chapter
            } else if (chapter != previous) {
                val trigger = shouldTriggerChapterTicker(
                    previous = previous,
                    current = chapter,
                    positionMs = player.positionMs,
                    isPlaying = player.isPlaying,
                    barAvailable = controlsActive && !bar.isOpen && !bar.scrubShown && player.durationMs > 0L,
                )
                previous = chapter
                if (trigger) bar.pulseTicker()
            }
        }
    }

    val shown = remember(ShortsSetting.enabled, GuestMode.active) {
        Tab.entries.filter { (it != Tab.Shorts || ShortsSetting.enabled) && (it != Tab.Subscriptions || !GuestMode.active) }
    }
    val markerAt = remember(ShortsSetting.enabled) { Animatable(shown.indexOf(selected).coerceAtLeast(0).toFloat()) }
    LaunchedEffect(selected, shown) {
        val to = shown.indexOf(selected).coerceAtLeast(0).toFloat()
        if (reduced) markerAt.snapTo(to)
        else markerAt.animateTo(to, tween(Motion.DockTravelMs, easing = Motion.Emphasized))
    }

    Box(modifier.widthIn(max = NavWidth).height(NavHeight).fillMaxWidth().onPlaced { anchors.outer = it }) {
        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val full = constraints.maxWidth
                    val compactMaxW = (full * 0.78f).coerceAtLeast(240.dp.toPx())
                    val dockW = lerpF(full.toFloat(), compactMaxW, compact)
                    val dockH = lerpF(constraints.maxHeight.toFloat(), 50.dp.toPx(), compact)
                    val compactBar = CompactBarWidth.toPx().coerceAtMost(maxBarWidth)
                    val p = progress()
                    val t = FastOutSlowInEasing.transform(ramp(p, NarrowStart, NarrowEnd))
                    val restW = lerpF(dockW, compactBar, t)
                    val g = FastOutSlowInEasing.transform(ramp(p, GrowStart, GrowEnd))
                    val restH = lerpF(dockH, PlayerBarHeight.toPx(), g)
                    val size = playerBarSize(bar, player, restW, restH, maxBarWidth, barGate(p))
                    val w = size.width.roundToInt()
                    val h = size.height.roundToInt()
                    anchors.fullWidth = dockW.roundToInt()
                    val placeable = measurable.measure(Constraints.fixed(w, h))

                    val below = playerBarBelow(bar, barGate(p)).roundToInt()
                    layout(full, constraints.maxHeight) { placeable.place((full - w) / 2, constraints.maxHeight - h + below) }
                }
                .graphicsLayer {
                    val p = progress()
                    translationY = -PlayerBarLift.toPx() * backOut(ramp(p, LiftStart, LiftEnd), LiftOvershoot) -
                        playerBarScrubLift(bar, barGate(p))
                    shape = playerBarShape(bar, size, barGate(p), progress = p)
                    clip = true
                    alpha = fade()
                    val restShadow = 8.dp.toPx() * (1f - shortsBarFade(shorts()))
                    shadowElevation = lerpF(restShadow, playerBarElevation(bar, barGate(p)), ramp(p, LiftStart, LiftEnd)) *
                        (1f - shortsBarFade(shorts()))
                    ambientShadowColor = Color.Black
                    spotShadowColor = Color.Black
                }
                .drawBehind {
                    val p = progress()
                    val restColor = c.surfaceContainerHigh.copy(alpha = 0.96f)
                    val base = lerp(restColor, c.surfaceVariant, ramp(p, 0.12f, 0.72f))
                    drawRect(base, alpha = 1f - shortsBarFade(shorts()))
                }
                .playerBarGestures(bar, player, enabled = controlsActive, view = view, gate = gate, onPick = onPick),
        ) {
          CompositionLocalProvider(LocalContentColor provides c.onSurfaceVariant) {
            Box(
                Modifier

                    .layout { measurable, constraints ->
                        val below = playerBarBelow(bar, gate()).roundToInt()
                        val h = (constraints.maxHeight - below).coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, h))
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                    }
                    .onPlaced { anchors.bar = it }

                    .drawBehind {
                        val p = progress()
                        if (p > 0f) {
                            val rect = anchors.pillRect(selected, p, playScale.value) ?: return@drawBehind

                            val playShown = 1f - ramp(bar.scrub.value, 0f, 0.3f)
                            if (playShown <= 0f) return@drawBehind

                            drawRoundRect(c.primary, rect.topLeft, rect.size, CornerRadius(rect.height / 2f), alpha = playShown)
                        }
                    },
            ) {

                Row(
                    Modifier
                        .fillMaxSize()
                        .layout { measurable, constraints ->
                            val full = anchors.fullWidth.coerceAtLeast(constraints.maxWidth)
                            val tabs = measurable.measure(Constraints.fixed(full, constraints.maxHeight))
                            layout(constraints.maxWidth, constraints.maxHeight) { tabs.place((constraints.maxWidth - full) / 2, 0) }
                        }

                        .graphicsLayer {
                            val exit = ramp(progress(), TabsExitStart, TabsExitEnd)
                            alpha = 1f - exit
                            translationY = 8.dp.toPx() * exit
                        }
                        .padding(BarPadding)
                        .onSizeChanged { tabsWidth = it.width },
                    horizontalArrangement = Arrangement.spacedBy(DockGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {

                    val labelStyle = LocalTextStyle.current.merge(
                        TextStyle(fontWeight = FontWeight.Medium, fontSize = DockLabelSize, lineHeight = DockLabelLeading),
                    )
                    val slotPx = if (shown.isEmpty()) 0f else
                        (tabsWidth - with(density) { DockGap.toPx() } * (shown.size - 1)) / shown.size
                    val labelRoom = slotPx - with(density) { 4.dp.toPx() }
                    val labelAlpha = (1f - compact * 1.8f).coerceIn(0f, 1f)
                    shown.forEachIndexed { i, t ->
                        val active = t == selected
                        val ink = if (active) c.onPrimaryContainer else c.onSurfaceVariant

                        val fullPx = if (tabsWidth <= 0) 0f else
                            labelMeasurer.measure(t.label, labelStyle.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, softWrap = false).size.width.toFloat()
                        val label = dockLabel(t.label, t.shortLabelRes?.let { str(it) }, fullPx, labelRoom)
                        CompositionLocalProvider(LocalContentColor provides ink) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .onPlaced { anchors.tabs[t.ordinal] = it }
                                    .clip(CircleShape)
                                    .then(if (active) Modifier.background(c.primaryContainer) else Modifier)
                                    .graphicsLayer {
                                        val sp = shorts()
                                        val d = shortsTabDrop(sp, i)
                                        alpha = if (i == 0) 1f - shortsHomeFade(sp) else 1f - d
                                        translationY = 16.dp.toPx() * d
                                        scaleX = 1f - 0.15f * d
                                        scaleY = scaleX
                                    }
                                    .then(
                                        if (controlsActive || !tabsEnabled) Modifier
                                        else Modifier
                                            .pressable(pressedScale = 0.9f, focusedScale = 1.04f, focusCorner = 24.dp) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                                onSelect(t)
                                            }
                                            .semantics {
                                                role = Role.Tab
                                                this.selected = active
                                                contentDescription = t.label
                                            },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        if (active) t.selectedIcon else t.icon,
                                        contentDescription = null,
                                        tint = ink,
                                        modifier = Modifier.size(lerpF(21f, 22f, compact).dp),
                                    )
                                    if (labelAlpha > 0.02f) {
                                        Spacer(Modifier.height((1f - compact).coerceAtLeast(0f).dp))
                                        Text(
                                            label,
                                            style = labelStyle.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                            color = ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 2.dp)
                                                .graphicsLayer { alpha = labelAlpha },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val scrubFade = Modifier.graphicsLayer { alpha = 1f - ramp(bar.scrub.value, 0f, 0.45f) }
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)

                        .padding(bottom = PlayerProgressRoom)
                        .requiredWidth(CompactBarWidth)
                        .heightIn(max = PlayerRowHeight)
                        .fillMaxHeight()
                        .graphicsLayer { scaleX = rowScale; scaleY = rowScale; transformOrigin = TransformOrigin(0.5f, 1f) }
                        .padding(PlayerBarPadding),
                    horizontalArrangement = Arrangement.spacedBy(PlayerBarGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BarAudioOnly(player, enabled = controlsActive, modifier = Modifier.barEnter(progress, KeyEnterStart).then(scrubFade))
                    SeekButton(-1, player, progress, anchors, burst, controlsActive, onSeek = { if (player.durationMs > 0L && !player.isLive) bar.pulseTicker() }, modifier = Modifier.width(SeekSlotWidth).then(scrubFade))
                    PlaySlot(player, progress, anchors, playInteraction, playScale, controlsActive, Modifier.width(PlaySlotWidth))
                    SeekButton(1, player, progress, anchors, burst, controlsActive, onSeek = { if (player.durationMs > 0L && !player.isLive) bar.pulseTicker() }, modifier = Modifier.width(SeekSlotWidth).then(scrubFade))
                    BarKey(bar, enabled = controlsActive, modifier = Modifier.barEnter(progress, KeyEnterStart).then(scrubFade))
                }
                BarPullGrabber(bar, gate, Modifier.align(Alignment.TopCenter))
                if (bar.tickerShown) BarTicker(bar, player, gate, Modifier.align(Alignment.TopCenter))
                BarProgress(bar, player, played, gate)
                if (bar.cardShown) BarCard(bar, player, gate, onPick)
                if (bar.panelShown) BarPanelContent(bar, player, gate, scope, sheets)
            }
          }
        }
        BurstBubble(burst, anchors, bar)

        if (player.isLive) {
            val shown = !player.atLiveEdge && controlsActive && !bar.isOpen && !bar.scrubShown && !burst.active && player.sheet == null
            val a by animateFloatAsState(if (shown) 1f else 0f, tween(if (reduced) 0 else 200), label = "goLive")
            if (a > 0f) GoLivePill(
                player,
                Modifier
                    .layout { measurable, _ ->
                        val pill = measurable.measure(Constraints())
                        layout(0, 0) {
                            val r = anchors.rect(anchors.bar, within = anchors.outer)
                            val x = (r?.center?.x ?: 0f) - pill.width / 2f
                            pill.place(x.roundToInt(), ((r?.top ?: 0f) - pill.height - 12.dp.toPx()).roundToInt())
                        }
                    }
                    .graphicsLayer { alpha = a * gate(); translationY = (1f - a) * 10.dp.toPx() }
                    .shadow(12.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.18f)),
            )
        }

        ScrubOverlay(bar, player, sheets, gate) { anchors.rect(anchors.bar, within = anchors.outer) }
    }
}

private class BarAnchors {

    var outer: LayoutCoordinates? = null
    var bar: LayoutCoordinates? = null

    var fullWidth = 0
    val tabs = arrayOfNulls<LayoutCoordinates>(Tab.entries.size)

    val controls = arrayOfNulls<LayoutCoordinates>(3)
    var playIcon: LayoutCoordinates? = null

    fun rect(child: LayoutCoordinates?, within: LayoutCoordinates? = bar): Rect? {
        val b = within ?: return null
        val c = child ?: return null
        if (!b.isAttached || !c.isAttached) return null
        return b.localBoundingBoxOf(c, clipBounds = false)
    }

    fun pillRect(selected: Tab, p: Float, pressScale: Float): Rect? {
        val from = rect(tabs[selected.ordinal]) ?: return null
        val to = rect(controls[1]) ?: return null
        val t = FastOutSlowInEasing.transform(ramp(p, PillTravelStart, PillTravelEnd))
        val r = lerpRect(from, to, t)
        val stretch = sin(PI * t).toFloat()
        val w = r.width * (1f + 0.14f * stretch) * pressScale
        val h = r.height * (1f - 0.08f * stretch) * pressScale
        return Rect(Offset(r.center.x - w / 2f, r.center.y - h / 2f), Size(w, h))
    }
}

@Composable
private fun rememberPlayedFraction(player: PlayerState): Animatable<Float, *> {
    val fraction = remember { Animatable(0f) }
    val reduced = rememberReducedMotion()
    LaunchedEffect(player) {
        snapshotFlow {

            if (player.seekSpanMs <= 0) 0f else (player.shownPositionMs.toFloat() / player.seekSpanMs).coerceIn(0f, 1f)
        }.collect { target ->
            if (reduced || abs(target - fraction.value) < 0.01f) fraction.snapTo(target)
            else launch { fraction.animateTo(target, spring(dampingRatio = 0.8f, stiffness = 380f)) }
        }
    }
    return fraction
}

private fun Modifier.barEnter(progress: () -> Float, start: Float) = graphicsLayer {
    val p = progress()
    val e = Motion.Pop.transform(ramp(p, start, start + ControlEnterSpan))
    alpha = ramp(p, start, start + 0.18f)
    translationY = 16.dp.toPx() * (1f - e)
    scaleX = 0.6f + 0.4f * e
    scaleY = scaleX
}

@Composable
private fun PlaySlot(
    player: PlayerState,
    progress: () -> Float,
    anchors: BarAnchors,
    interaction: MutableInteractionSource,
    pressScale: androidx.compose.runtime.State<Float>,
    enabled: Boolean,
    modifier: Modifier,
) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    val playing = player.isPlaying
    val painter = rememberVectorPainter(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow)
    val label = stringResource(if (playing) R.string.bar_pause else R.string.bar_play)
    Box(
        modifier
            .fillMaxHeight()
            .onPlaced { anchors.controls[1] = it }
            .then(
                if (!enabled) Modifier else Modifier.clickable(interactionSource = interaction, indication = null) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    player.togglePlay()
                },
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(PlayerIconSize)
                .onPlaced { anchors.playIcon = it }
                .barEnter(progress, PlayEnterStart)
                .graphicsLayer { scaleX *= pressScale.value; scaleY *= pressScale.value }
                .squishOn(playing)
                .drawBehind { with(painter) { draw(size, colorFilter = ColorFilter.tint(c.onPrimary)) } },
        )
    }
}

@Composable
private fun SeekButton(
    side: Int,
    player: PlayerState,
    progress: () -> Float,
    anchors: BarAnchors,
    burst: BarBurst,
    enabled: Boolean,
    onSeek: () -> Unit,
    modifier: Modifier,
) {
    val c = MaterialTheme.colorScheme
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reduced = rememberReducedMotion()
    val spin = remember { Animatable(0f) }

    val dim = side > 0 && player.isLive && player.atLiveEdge
    val dimAlpha by animateFloatAsState(if (dim) 0.32f else 1f, tween(200), label = "seekDim")
    Box(
        modifier
            .fillMaxHeight()
            .onPlaced { anchors.controls[if (side < 0) 0 else 2] = it }
            .barEnter(progress, SeekEnterStart)
            .pressable(enabled = enabled && !dim) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                burst.tap(side, player.seekBy(side * SeekStep.ms))
                onSeek()

                if (!reduced) scope.launch { spin.animateTo(0f, keyframes { durationMillis = 420; side * 50f at 150 }) }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            seekIcon(forward = side > 0),
            contentDescription = seekLabel(side),
            tint = c.onSurface,
            modifier = Modifier.size(PlayerIconSize).graphicsLayer { rotationZ = spin.value; alpha = dimAlpha },
        )
    }
}

@Stable
private class BarBurst {
    var side by mutableIntStateOf(0)
    var seconds by mutableIntStateOf(0)
    var taps by mutableIntStateOf(0)
    var active by mutableStateOf(false)

    fun tap(tappedSide: Int, movedMs: Long) {
        if (!active || side != tappedSide) { side = tappedSide; seconds = 0 }
        seconds += ((abs(movedMs) + 500) / 1000).toInt()
        taps++
        active = true
    }
}

@Composable
private fun BurstBubble(burst: BarBurst, anchors: BarAnchors, bar: PlayerBarState) {
    val c = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()
    LaunchedEffect(burst.taps) {
        if (burst.taps == 0) return@LaunchedEffect
        delay(BarBurstWindowMs)
        burst.active = false
    }
    if (burst.side == 0) return
    val alpha by animateFloatAsState(
        if (burst.active) 1f else 0f,
        tween(if (reduced) 0 else if (burst.active) 140 else 220, easing = Motion.Emphasized), label = "burstAlpha",
    )
    val scale by animateFloatAsState(
        if (burst.active || reduced) 1f else 0.85f,
        if (burst.active) spring(dampingRatio = 0.5f, stiffness = 500f) else tween(220, easing = Motion.Emphasized), label = "burstScale",
    )
    val squish = remember { Animatable(1f) }
    LaunchedEffect(burst.taps) {
        if (burst.taps <= 1 || reduced) return@LaunchedEffect
        squish.animateTo(1f, keyframes { durationMillis = 420; 1.12f at 120; 0.97f at 270 })
    }
    val side = burst.side
    Row(
        Modifier
            .layout { measurable, _ ->

                val bubble = measurable.measure(Constraints())
                layout(0, 0) {
                    val button = anchors.rect(anchors.controls[if (side < 0) 0 else 2], within = anchors.outer)
                    val x = (button?.center?.x ?: 0f) - bubble.width / 2f
                    val top = (button?.top ?: 0f) - PlayerBarPadding.toPx() - TickerHeight.toPx() * bar.ticker.value
                    bubble.place(x.roundToInt(), (top - bubble.height - 10.dp.toPx()).roundToInt())
                }
            }
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale * squish.value
                scaleY = scale * (2f - squish.value)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
            }
            .shadow(12.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.18f))
            .background(c.surfaceContainerHighest, CircleShape)
            .height(38.dp)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (side < 0) "−" else "+", color = c.primary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Spacer(Modifier.width(2.dp))
        RollingText("${burst.seconds}", c.onSurface, up = true, fontSize = 16.sp)
    }
}

private fun backOut(t: Float, tension: Float): Float {
    if (t <= 0f) return 0f
    if (t >= 1f) return 1f
    val u = t - 1f
    return 1f + u * u * ((tension + 1f) * u + tension)
}

private fun barGate(progress: Float) = ramp(progress, 0.85f, 1f)
