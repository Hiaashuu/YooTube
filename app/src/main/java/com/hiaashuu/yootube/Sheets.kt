package com.hiaashuu.yootube

import android.content.Intent
import android.net.Uri

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.zIndex
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Toc
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import android.view.inputmethod.InputMethodManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoOptionsSheet(
    video: VideoItem, player: PlayerState, onDismiss: () -> Unit,

    remove: Pair<String, () -> Unit>? = null,

    onAddToTrail: ((VideoItem) -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.surfaceContainerLow,
    ) {
        val watchedLabel = stringResource(if (WatchedStore.watched(video.id)) R.string.ui_mark_unwatched else R.string.ui_mark_watched)
        val actions = buildList<Triple<ImageVector, String, () -> Unit>> {
            if (!video.upcoming) {
                add(Triple(Icons.Rounded.PlaylistPlay, stringResource(R.string.ui_play_next)) { player.playNext(video); onDismiss() })
                add(Triple(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.ui_add_to_queue)) { player.addToQueue(video); onDismiss() })
            }
            if (Account.signedIn && !GuestMode.active) {
                add(Triple(Icons.Rounded.WatchLater, stringResource(R.string.ui_save_to_watch_later)) { player.saveToWatchLater(video); onDismiss() })
            }
            if (!GuestMode.active) add(Triple(Icons.Rounded.LibraryAdd, stringResource(R.string.ui_save_to_playlist)) { onDismiss(); player.openPlaylists(video) })
            if (!GuestMode.active && onAddToTrail != null) add(Triple(Icons.Rounded.Toc, stringResource(R.string.trail_add_action)) { onAddToTrail(video) })
            if (!video.live && !video.upcoming) {
                add(Triple(Icons.Rounded.Download, stringResource(if (Downloads.isReady(video.id)) R.string.dl_action_done else R.string.dl_action)) {
                    onDismiss(); player.downloadTarget = video
                })
            }
            add(Triple(if (WatchedStore.watched(video.id)) Icons.Rounded.VisibilityOff else Icons.Rounded.CheckCircle, watchedLabel) {
                if (WatchedStore.watched(video.id)) {
                    WatchedStore.unmark(video.id)
                    ResumeStore.save(video.id, 0, 1)
                } else {
                    WatchedStore.mark(video.id)
                    ResumeStore.save(video.id, Long.MAX_VALUE, Long.MAX_VALUE)
                }
                player.actionMessage = watchedLabel
                onDismiss()
            })
            remove?.let { (label, action) -> add(Triple(Icons.Rounded.Delete, label) { onDismiss(); action() }) }
            add(Triple(Icons.Rounded.Share, stringResource(R.string.ui_share)) {
                shareLink(context, "https://youtu.be/${video.id}", video.title)
                onDismiss()
            })
            add(Triple(Icons.Rounded.OpenInNew, stringResource(R.string.video_open_in_youtube)) {
                onDismiss()
                context.openOrSay(Intent(Intent.ACTION_VIEW, Uri.parse(YouTube.watchUrl(video.id)))) { player.actionMessage = it }
            })
            if (video.channelId() != null && FeedFilters.mutedChannels.none { it.id == video.channelId() }) {
                add(Triple(Icons.Rounded.Block, stringResource(R.string.feed_mute_channel)) {
                    onDismiss()
                    FeedFilters.muteChannelOf(video)?.let { ref ->
                        val message = str(R.string.feed_muted, ref.name.ifBlank { video.channel })
                        player.actionMessage = message
                        player.actionUndo = message to { FeedFilters.unmute(ref) }
                    }
                })
            }
            val channelId = video.channelId()
            if (channelId != null && FeedFilters.snoozedChannel(channelId) == null) {
                add(Triple(Icons.Rounded.Schedule, stringResource(R.string.feed_snooze)) {
                    onDismiss()
                    FeedFilters.snoozeChannel(ChannelRef(channelId, video.channel, video.avatar))?.let { ref ->
                        val message = str(R.string.feed_snoozed, ref.name.ifBlank { video.channel })
                        player.actionMessage = message
                        player.actionUndo = message to { FeedFilters.unsnooze(ref) }
                    }
                })
            }
            add(Triple(Icons.Rounded.DoNotDisturbOn, stringResource(R.string.ui_not_interested)) { player.notInterested(video); onDismiss() })
            add(Triple(Icons.Rounded.RemoveCircleOutline, stringResource(R.string.ui_dont_recommend_channel)) { player.dontRecommendChannel(video); onDismiss() })
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Thumbnail(video.thumbnail, Modifier.width(112.dp).aspectRatio(16f / 9f), radius = 16)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        video.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        video.channel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                actions.forEachIndexed { idx, (icon, label, onClick) ->
                    OptionRow(
                        icon = icon,
                        label = label,
                        position = cardPositionOf(idx, actions.size),
                        onClick = onClick,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveToPlaylistSheet(player: PlayerState, video: VideoItem, maxHeight: Dp) {
    val c = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = player::closePlaylists,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,

        scrimColor = Color.Transparent,
    ) {

        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val listHeight = (maxHeight - SheetHandleHeight - nav).coerceAtLeast(240.dp)
        Box(Modifier.height(listHeight)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                stringResource(R.string.ui_save_to_playlist),
                fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(
                video.title, color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 10.dp),
            )
            val choices = player.playlistChoices
            val error = player.playlistError
            when {
                error != null -> Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error, color = c.onSurfaceVariant, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    PillButton(stringResource(R.string.ui_try_again), { player.openPlaylists(video) })
                }
                choices == null -> Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    GoogleExpressiveLoadingIndicator(size = 38.dp, contained = true)
                }
                else -> {
                    choices.forEach { choice ->
                        PlaylistChoiceRow(choice) { player.setInPlaylist(video, choice, add = choice.contains != true) }
                    }
                    NewPlaylistRow { title, privacy -> player.createPlaylist(video, title, privacy) }
                }
            }
        }

        SheetMessage(player.actionMessage, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp))
        }
    }
}

@Composable
private fun SheetMessage(message: String?, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()

    val last = remember { arrayOfNulls<String>(1) }
    if (message != null) last[0] = message
    val t by animateFloatAsState(
        if (message != null) 1f else 0f,
        if (reduced) snap() else if (message != null) spring(dampingRatio = 0.7f, stiffness = 520f) else tween(180, easing = Motion.Exit),
        label = "sheetMessage",
    )
    val text = last[0] ?: return
    if (t == 0f && message == null) return
    Box(
        modifier
            .graphicsLayer {
                alpha = t.coerceIn(0f, 1f)
                translationY = (1f - t) * 24.dp.toPx()
                val sc = 0.9f + 0.1f * t
                scaleX = sc; scaleY = sc
            }
            .clip(CircleShape)
            .background(c.inverseSurface)
            .padding(horizontal = 18.dp, vertical = 11.dp),
    ) { Text(text, color = c.inverseOnSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
}

private val SheetHandleHeight = 48.dp

@Composable
private fun PlaylistChoiceRow(choice: PlaylistChoice, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val on = choice.contains == true
    Row(
        Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onClick = onClick).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {

        FlourishIcon(
            if (choice.id == "WL") Icons.Rounded.WatchLater else Icons.Rounded.PlaylistPlay, null,
            active = on, kind = Flourish.Drop, tint = c.onSurface, size = 24.dp, sparkColor = c.primary,
        )
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(choice.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            privacyLabel(choice.privacy)?.let { Text(stringResource(it), color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
        }
        Spacer(Modifier.width(12.dp))

        val reduced = rememberReducedMotion()
        val fill by androidx.compose.animation.animateColorAsState(
            if (on) c.primary else c.surfaceContainerHighest, if (reduced) snap() else tween(200), label = "choiceFill",
        )
        val check by animateFloatAsState(
            if (on) 1f else 0f,
            if (reduced) snap() else if (on) spring(dampingRatio = 0.45f, stiffness = 650f) else tween(140, easing = Motion.Exit),
            label = "choiceCheck",
        )
        Box(
            Modifier.size(26.dp).squishOn(on).clip(CircleShape).background(fill),
            contentAlignment = Alignment.Center,
        ) {
            if (check > 0f) Icon(
                Icons.Rounded.Check, if (on) stringResource(R.string.ui_saved) else null, tint = c.onPrimary,
                modifier = Modifier.size(18.dp).graphicsLayer {
                    scaleX = check; scaleY = check
                    alpha = check.coerceIn(0f, 1f)
                    rotationZ = (1f - check) * -30f
                },
            )
        }
    }
}

@StringRes
private fun privacyLabel(privacy: String?): Int? = when (privacy) {
    "PRIVATE" -> R.string.ui_privacy_private
    "UNLISTED" -> R.string.ui_privacy_unlisted
    "PUBLIC" -> R.string.ui_privacy_public
    else -> null
}

@Composable
private fun NewPlaylistRow(onCreate: (title: String, privacy: String) -> Unit) {
    val c = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    if (!open) {
        OptionRow(Icons.Rounded.Add, stringResource(R.string.ui_new_playlist)) { open = true }
        return
    }
    var title by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf("PRIVATE") }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    fun create() {
        val name = title.trim()
        if (name.isEmpty()) return

        focus.clearFocus(force = true)
        keyboard?.hide()
        view.postDelayed({ view.context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(view.windowToken, 0) }, 120)
        onCreate(name, privacy)
        open = false
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(c.surfaceContainerHigh).padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (title.isEmpty()) Text(stringResource(R.string.ui_playlist_name), color = c.onSurfaceVariant, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            BasicTextField(
                value = title,
                onValueChange = { title = it.take(150) },
                singleLine = true,
                textStyle = OwnDirectionText.merge(TextStyle(color = c.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
                keyboardActions = KeyboardActions(onDone = { create() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onPreviewKeyEvent { e ->
                    if (e.key == Key.Enter || e.key == Key.NumPadEnter) {
                        if (e.type == KeyEventType.KeyDown) create()
                        true
                    } else false
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (Account.signedIn) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PRIVATE", "UNLISTED", "PUBLIC").forEach { key ->
                        val on = privacy == key
                        Box(
                            Modifier
                                .pressable { privacy = key }
                                .clip(RoundedCornerShape(if (on) 18.dp else 10.dp))
                                .background(if (on) c.secondaryContainer else c.surfaceContainerHighest)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) { Text(stringResource(privacyLabel(key)!!), color = if (on) c.onSecondaryContainer else c.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    }
                }
                Spacer(Modifier.width(8.dp))
            } else Spacer(Modifier.weight(1f))
            val ready = title.isNotBlank()
            Box(
                Modifier
                    .pressable(enabled = ready, onClick = ::create)
                    .clip(CircleShape)
                    .background(c.primary)
                    .graphicsLayer { alpha = if (ready) 1f else 0.4f }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) { Text(stringResource(R.string.ui_create), color = c.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
        }
    }
}

@Composable
private fun OptionRow(
    icon: ImageVector,
    label: String,
    position: CardPosition = CardPosition.Single,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    GroupedCard(
        position = position,
        containerColor = c.surfaceContainerHigh,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularIconWell(
                icon = icon,
                size = 40.dp,
                iconSize = 20.dp,
                containerColor = if (destructive) c.errorContainer else c.primaryContainer,
                contentColor = if (destructive) c.onErrorContainer else c.onPrimaryContainer,
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (destructive) c.error else c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun QueueCard(player: PlayerState, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val queue = player.queue

    var shown by remember { mutableStateOf(queue.firstOrNull()?.let { it to queue.size }) }
    LaunchedEffect(queue) { if (queue.isNotEmpty()) shown = queue.first() to queue.size }
    val leaving = queue.isEmpty()
    val (next, count) = queue.firstOrNull()?.let { it to queue.size } ?: shown ?: return
    val slide = remember { Animatable(0f) }
    val size = remember { Animatable(1f, visibilityThreshold = 0.0005f) }
    LaunchedEffect(leaving) {
        if (!leaving) { slide.snapTo(0f); size.snapTo(1f); return@LaunchedEffect }
        slide.animateTo(1f, tween(SlideAwayMs, easing = Motion.Exit))
        size.animateTo(0f, QueueCloseSpec)
        if (player.queue.isEmpty()) shown = null
    }
    SlideAway(slide = { slide.value }, size = { size.value }) {
        Row(
            Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .pressable(enabled = !leaving, pressedScale = 0.98f, onClick = onOpen)
                .clip(RoundedCornerShape(24.dp))
                .background(c.secondaryContainer)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Thumbnail(next.thumbnail, Modifier.width(88.dp).aspectRatio(16f / 9f), radius = 12)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    plural(R.plurals.ui_queue_count, count.toLong(), count),
                    color = c.onSecondaryContainer, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                )
                Text(next.title, color = c.onSecondaryContainer, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))

            Row(
                Modifier
                    .pressable(enabled = !leaving) { player.clearQueue() }
                    .clip(CircleShape)
                    .background(c.secondary)
                    .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.ClearAll, null, tint = c.onSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.ui_clear), color = c.onSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(player: PlayerState, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val tv = LocalWindowLayout.current.tv
    val reduced = rememberReducedMotion()
    val listState = rememberLazyListState()

    var leavingRows by remember { mutableStateOf<List<VideoItem>?>(null) }

    val sweep = remember { Animatable(0f) }
    val rows = leavingRows ?: player.queue

    var nextKey by remember { mutableIntStateOf(1) }
    val rowKeys = remember { mutableStateListOf<Pair<Int, String>>() }
    if (rowKeys.size != rows.size || rowKeys.indices.any { rowKeys[it].second != rows[it].id }) {
        val pool = HashMap<String, ArrayDeque<Int>>()
        rowKeys.forEach { (k, id) -> pool.getOrPut(id) { ArrayDeque() }.addLast(k) }
        val rebuilt = rows.map { v -> (pool[v.id]?.removeFirstOrNull() ?: nextKey++) to v.id }
        rowKeys.clear()
        rowKeys.addAll(rebuilt)
    }
    fun indexOf(key: Int) = rowKeys.indexOfFirst { it.first == key }

    fun remove(key: Int) {
        val at = indexOf(key)
        if (at < 0) return
        rowKeys.removeAt(at)
        player.removeFromQueue(at)
    }
    val reorder = remember(listState) { QueueReorder(listState) }
    reorder.move = { from, to ->
        if (from in rowKeys.indices && to in rowKeys.indices) {
            rowKeys.add(to, rowKeys.removeAt(from))
            player.moveInQueue(from, to)
        }
    }
    val canReorder = !tv && leavingRows == null && rows.size > 1

    val edge = with(androidx.compose.ui.platform.LocalDensity.current) { QueueEdgeZone.toPx() to QueueEdgeSpeed.toPx() }
    LaunchedEffect(reorder.key != null) {
        while (reorder.key != null) {
            androidx.compose.runtime.withFrameNanos { }
            val speed = reorder.edgeScroll(edge.first, edge.second)
            if (speed != 0f) {
                listState.scrollBy(speed)
                if (reorder.reslot()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    val emptied = remember { Animatable(if (player.queue.isEmpty()) 1f else 0f, visibilityThreshold = 0.0005f) }
    LaunchedEffect(player.queue.isEmpty()) {
        if (leavingRows == null) emptied.animateTo(if (player.queue.isEmpty()) 1f else 0f, QueueCloseSpec)
    }
    val clearAlpha by animateFloatAsState(if (leavingRows == null && player.queue.isNotEmpty()) 1f else 0f, label = "clearAlpha")
    val totalSec = remember(player.queue) { queueTotalDurationSec(player.queue) }
    val runtime = compactDurationFromMs(totalSec * 1000L)?.let { formatCompactDuration(it) }
    val summary = if (player.queue.isNotEmpty()) {
        listOfNotNull(
            plural(R.plurals.ui_queue_videos_count, player.queue.size.toLong(), player.queue.size),
            runtime,
        ).joinDots()
    } else null

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceContainerLow) {
        Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ui_queue), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                if (summary != null) {
                    Text(summary, color = c.onSurfaceVariant, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                }
            }
            Text(
                stringResource(R.string.ui_clear), color = c.primary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                modifier = Modifier
                    .graphicsLayer { alpha = clearAlpha }
                    .pressable(enabled = leavingRows == null && player.queue.isNotEmpty()) {
                        val visible = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                        leavingRows = player.queue
                        player.clearQueue()
                        scope.launch {
                            val total = SlideAwayMs + SlideAwayStaggerMs * (visible - 1)
                            sweep.snapTo(0f)
                            sweep.animateTo(total.toFloat(), tween(total, easing = LinearEasing))
                            emptied.animateTo(1f, QueueCloseSpec)
                            leavingRows = null
                            sweep.snapTo(0f)
                        }
                    }
                    .padding(8.dp),
            )
        }
        Layout(
            content = {
                LazyColumn(
                    Modifier
                        .fillMaxHeight(0.7f)
                        .queueReorder(reorder, enabled = canReorder, handleZone = QueueRowInset + 4.dp + QueueHandleSize, onFeel = { view.performHapticFeedback(it) }),
                    state = listState,
                ) {
                    itemsIndexed(rows, key = { i, _ -> rowKeys.getOrNull(i)?.first ?: -i - 1 }) { index, video ->
                        val rowKey = rowKeys.getOrNull(index)?.first ?: (-index - 1)
                        val dragging = reorder.key == rowKey
                        val settling = reorder.settlingKey == rowKey
                        val lift by animateFloatAsState(
                            if (dragging) 1f else 0f,
                            if (reduced) snap() else spring(dampingRatio = 0.8f, stiffness = 550f),
                            label = "queueLift",
                        )

                        val order = (index - listState.firstVisibleItemIndex).coerceAtLeast(0)
                        val liftBg = c.surfaceContainerHighest
                        SlideAway(slide = { Motion.Exit.transform(((sweep.value - SlideAwayStaggerMs * order) / SlideAwayMs).coerceIn(0f, 1f)) }) {
                            Box(
                                Modifier

                                    .then(if (dragging || settling) Modifier.zIndex(2f) else Modifier.animateItem())
                                    .fillMaxWidth()
                                    .padding(horizontal = QueueRowInset, vertical = 1.dp)
                                    .graphicsLayer {
                                        translationY = when {
                                            dragging -> reorder.offset
                                            settling -> reorder.settle.value
                                            else -> 0f
                                        }
                                        val s = 1f + 0.025f * lift
                                        scaleX = s
                                        scaleY = s
                                        shadowElevation = 12.dp.toPx() * lift
                                        shape = RoundedCornerShape(18.dp)
                                        clip = lift > 0.01f
                                        ambientShadowColor = Color.Black
                                        spotShadowColor = Color.Black
                                    }
                                    .drawBehind {
                                        if (lift > 0.01f) drawRoundRect(liftBg, cornerRadius = CornerRadius(18.dp.toPx()), alpha = lift)
                                    },
                            ) {

                                SwipeVideo(
                                    video,
                                    inset = VideoRowInset,
                                    corner = VideoRowCorner,
                                    queue = false,
                                    onSwipeLeft = if (leavingRows == null && !dragging) { { remove(rowKey) } } else null,
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (canReorder) {

                                            Box(Modifier.padding(start = 4.dp).size(QueueHandleSize), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.DragHandle,
                                                    contentDescription = stringResource(R.string.ui_reorder_queue),
                                                    tint = if (dragging) c.primary else c.onSurfaceVariant.copy(alpha = 0.65f),
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Box(Modifier.weight(1f)) {
                                            VideoRow(video, longPressMenu = false, onClick = {
                                                val idx = indexOf(rowKey).takeIf { it >= 0 } ?: index
                                                player.playFromQueue(idx)
                                                onDismiss()
                                            }) {
                                                Box(
                                                    Modifier.size(38.dp).pressable { remove(rowKey) },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Rounded.Close, stringResource(R.string.ui_remove_from_queue), tint = c.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    stringResource(R.string.ui_queue_empty),
                    color = c.onSurfaceVariant, fontSize = 14.sp,
                    modifier = Modifier.graphicsLayer { alpha = emptied.value }.padding(horizontal = 20.dp, vertical = 24.dp),
                )
            },
        ) { measurables, constraints ->
            val list = measurables[0].measure(constraints)
            val empty = measurables[1].measure(constraints.copy(minHeight = 0))
            val t = emptied.value
            val height = (list.height + (empty.height - list.height) * t).roundToInt()
            layout(constraints.maxWidth, height.coerceAtLeast(0)) {
                if (t < 1f) list.placeRelative(0, 0)
                empty.placeRelative(0, 0)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun formatCompactDuration(parts: CompactDuration): String = when {
    parts.underOneMinute -> stringResource(R.string.ui_duration_under_min)
    parts.hours > 0 && parts.minutes > 0 -> stringResource(R.string.ui_duration_hr_min, parts.hours, parts.minutes)
    parts.hours > 0 -> stringResource(R.string.ui_duration_hr, parts.hours)
    else -> stringResource(R.string.ui_duration_min, parts.minutes)
}

private val QueueRowInset = 12.dp

private val QueueHandleSize = 40.dp

private val QueueEdgeZone = 56.dp
private val QueueEdgeSpeed = 14.dp

@androidx.compose.runtime.Stable
internal class QueueReorder(private val list: androidx.compose.foundation.lazy.LazyListState) {

    var key by mutableStateOf<Any?>(null)
        private set

    var move: (from: Int, to: Int) -> Unit = { _, _ -> }

    private var startTop = 0
    private var travel by mutableFloatStateOf(0f)

    private var pendingIndex: Int? = null

    var settlingKey by mutableStateOf<Any?>(null)
        private set
    val settle = Animatable(0f)

    private fun held() = key?.let { k -> list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == k } }

    val offset: Float get() = held()?.let { startTop + travel - it.offset } ?: 0f

    fun pickUp(y: Float): Boolean {
        val row = list.layoutInfo.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size } ?: return false
        key = row.key
        startTop = row.offset
        travel = 0f
        pendingIndex = null
        return true
    }

    fun dragBy(dy: Float): Boolean {
        travel += dy
        return reslot()
    }

    fun reslot(): Boolean {
        val row = held() ?: return false
        pendingIndex?.let { if (row.index != it) return false else pendingIndex = null }
        val middle = row.offset + offset + row.size / 2f
        val target = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key != key && middle >= it.offset && middle < it.offset + it.size }
            ?: return false

        if (row.index == list.firstVisibleItemIndex || target.index == list.firstVisibleItemIndex) {
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
        move(row.index, target.index)
        pendingIndex = target.index
        return true
    }

    fun edgeScroll(zone: Float, maxSpeed: Float): Float {
        val row = held() ?: return 0f
        val top = row.offset + offset
        val bottom = top + row.size
        val info = list.layoutInfo
        return when {
            travel > 0f && bottom > info.viewportEndOffset - zone ->
                maxSpeed * ((bottom - (info.viewportEndOffset - zone)) / zone).coerceIn(0f, 1f)
            travel < 0f && top < info.viewportStartOffset + zone ->
                -maxSpeed * (((info.viewportStartOffset + zone) - top) / zone).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    suspend fun drop(reduced: Boolean) {
        val k = key ?: return
        val from = offset
        key = null
        travel = 0f
        pendingIndex = null
        settlingKey = k
        settle.snapTo(from)
        if (!reduced) settle.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.5f))
        if (settlingKey == k) settlingKey = null
    }
}

internal fun Modifier.queueReorder(reorder: QueueReorder, enabled: Boolean, handleZone: Dp, onFeel: (Int) -> Unit): Modifier =
    if (!enabled) this else composed {
        val scope = rememberCoroutineScope()
        val reduced = rememberReducedMotion()
        val feel by androidx.compose.runtime.rememberUpdatedState(onFeel)
        pointerInput(reorder, reduced) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val picked = if (down.position.x <= handleZone.toPx()) {
                    reorder.pickUp(down.position.y)
                } else {
                    val held = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                    reorder.pickUp(held.position.y)
                }
                if (!picked) return@awaitEachGesture
                feel(HapticFeedbackConstants.LONG_PRESS)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val dy = change.positionChangeIgnoreConsumed().y

                        change.consume()
                        if (!change.pressed) break
                        if (dy != 0f && reorder.dragBy(dy)) feel(HapticFeedbackConstants.CLOCK_TICK)
                    }
                } finally {
                    scope.launch { reorder.drop(reduced) }
                }
            }
        }
    }

private const val SlideAwayMs = 300
private const val SlideAwayStaggerMs = 40
private val QueueCloseSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.0005f)

@Composable
private fun SlideAway(slide: () -> Float, size: () -> Float = { 1f }, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val placeable = measurables.single().measure(constraints)
        layout(placeable.width, (placeable.height * size()).roundToInt()) {

            placeable.placeRelativeWithLayer(0, 0) { translationX = slide() * (placeable.width + 24.dp.toPx()) }
        }
    }
}
