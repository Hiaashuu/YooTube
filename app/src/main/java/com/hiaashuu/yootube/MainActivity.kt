package com.hiaashuu.yootube

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import java.lang.ref.WeakReference
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppLanguage.refresh()

        current?.get()?.takeIf { it !== this && !it.isFinishing }?.finishAndRemoveTask()
        current = WeakReference(this)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        NewVideos.takeVideo(intent)?.let { NewVideos.opening = it }
        LiveControls.takeOpen(intent)
        WidgetUpdater.takePlay(intent)
        takeDownloadsIntent(intent)
        takeShortcut(intent)

        if (savedInstanceState == null) IncomingLinks.take(intent)
        setContent { MyTubeTheme { MyTubeApp() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        NewVideos.takeVideo(intent)?.let { NewVideos.opening = it }
        LiveControls.takeOpen(intent)
        WidgetUpdater.takePlay(intent)
        takeDownloadsIntent(intent)
        takeShortcut(intent)
        IncomingLinks.take(intent)
    }

    private fun takeShortcut(intent: Intent?) {
        val which = intent?.getStringExtra(ShortcutExtra) ?: return
        intent.removeExtra(ShortcutExtra)
        AppShortcuts.pending = which
    }

    private fun takeDownloadsIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(DownloadWorker.EXTRA_OPEN_DOWNLOADS, false) == true) {
            intent.removeExtra(DownloadWorker.EXTRA_OPEN_DOWNLOADS)
            OpenDownloads.requested = true
        }
        if (intent?.getBooleanExtra(WidgetUpdater.EXTRA_OPEN_SEARCH, false) == true) {
            intent.removeExtra(WidgetUpdater.EXTRA_OPEN_SEARCH)
            OpenDownloads.search = true
        }
    }

    override fun onStart() {
        super.onStart()
        AppUpdate.checkIfDue()
    }

    override fun onResume() {
        super.onResume()
        AppUpdate.onWindowResumed(this)
    }

    override fun onStop() {
        super.onStop()

        if (!isChangingConfigurations) AppUpdate.installIfDue(this)
    }

    override fun onDestroy() {
        if (current?.get() === this) current = null
        super.onDestroy()
    }

    companion object {
        private var current: WeakReference<MainActivity>? = null

        fun openTaskId(): Int? = current?.get()?.takeUnless { it.isFinishing || it.isDestroyed }?.taskId
    }
}

enum class Tab(
    @StringRes val labelRes: Int, val icon: ImageVector, val selectedIcon: ImageVector,

    @StringRes val shortLabelRes: Int? = null,
) {
    Home(R.string.app_tab_home, Icons.Outlined.Home, Icons.Rounded.Home),
    Subscriptions(R.string.app_tab_subscriptions, Icons.Outlined.Subscriptions, Icons.Rounded.Subscriptions, R.string.app_tab_subscriptions_short),
    Shorts(R.string.app_tab_shorts, Icons.Outlined.SlowMotionVideo, Icons.Rounded.SlowMotionVideo),
    Search(R.string.app_tab_search, Icons.Rounded.Search, Icons.Rounded.Search),
    Library(R.string.app_tab_library, Icons.Outlined.VideoLibrary, Icons.Rounded.VideoLibrary);

    val label: String get() = str(labelRes)
}

private val MiniWidth = 368.dp
private val MiniGap = 8.dp

@Composable
fun MyTubeApp() {
    val c = MaterialTheme.colorScheme
    val player = rememberPlayerState()
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    val lib = remember { LibraryData(scope, appContext) }
    val search = remember { SearchState(scope) { lib.channels } }

    DisposableEffect(lib, search) {
        val onCountryChange: (String?) -> Unit = { _ ->
            lib.onCountryChanged()
            search.onCountryChanged()
            player.onCountryChanged()
        }
        CountryPreference.addListener(onCountryChange)
        onDispose { CountryPreference.removeListener(onCountryChange) }
    }
    LaunchedEffect(Account.ready, Account.signedIn) { if (Account.ready && Account.signedIn) lib.warmUp() }

    LaunchedEffect(Account.revision) {
        if (Account.revision > 0) {
            player.refreshAccountState()
            if (Account.ready && Account.signedIn && !GuestMode.active) {
                lib.onSignedIn()
            } else {
                lib.reset()
            }
        }
    }

    LaunchedEffect(Account.contentRevision) {
        if (Account.ready && Account.signedIn && Account.contentRevision > 0) lib.loadPlaylists(force = true)
    }
    var signingIn by remember { mutableStateOf(false) }

    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var openPlaylist by remember { mutableStateOf<PlaylistRef?>(null) }
    var openHistory by rememberSaveable { mutableStateOf(false) }
    var openNotifications by rememberSaveable { mutableStateOf(false) }

    var openDownloads by rememberSaveable { mutableStateOf(false) }

    var settingsStart by remember { mutableStateOf<SettingsPage?>(null) }
    var openChannel by rememberSaveable { mutableStateOf<String?>(null) }

    var channelState by remember { mutableStateOf(openChannel?.let { ChannelState(it, scope) }) }
    val playlistFeed = remember(openPlaylist?.id, Account.contentRevision) { openPlaylist?.let { lib.playlistFeed(it.id) } }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    LaunchedEffect(GuestMode.active) { if (GuestMode.active && tab == Tab.Subscriptions) tab = Tab.Home }

    val shorts = (LocalContext.current.applicationContext as MyTubeApplication).shorts

    val host = LocalContext.current as Activity

    val windowLayout = rememberWindowLayout(host)
    val wide = windowLayout.wide

    val tv = windowLayout.tv
    DisposableEffect(shorts) { onDispose { if (!host.isChangingConfigurations) shorts.leave() } }
    var shortsFrom by rememberSaveable { mutableStateOf(Tab.Home) }

    var shortsBackTo by rememberSaveable { mutableStateOf<String?>(null) }
    var shortsListOnTab by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            FocusMode.tick()
            kotlinx.coroutines.delay(30_000)
        }
    }

    var playlistOverChannel by remember { mutableStateOf(false) }

    fun openShorts(list: ShortsList) {
        shortsBackTo = openChannel
        shortsListOnTab = tab == Tab.Shorts
        openChannel = null
        shorts.openList(list)
        if (tab != Tab.Shorts) { shortsFrom = tab; tab = Tab.Shorts }
    }

    LaunchedEffect(NewVideos.opening) {
        val video = NewVideos.opening ?: return@LaunchedEffect
        NewVideos.opening = null
        settingsOpen = false
        if (video.short) openShorts(ShortsList(listOf(video), 0))
        else {
            if (tab == Tab.Shorts) tab = shortsFrom
            player.open(video)
        }
    }

    LaunchedEffect(LiveControls.openPlayer, player.current) {
        if (!LiveControls.openPlayer) return@LaunchedEffect
        val video = player.current ?: return@LaunchedEffect
        LiveControls.openPlayer = false
        settingsOpen = false
        if (tab == Tab.Shorts) tab = shortsFrom
        player.open(video)

        if (WidgetUpdater.playOnOpen) { WidgetUpdater.playOnOpen = false; if (!player.isPlaying) player.togglePlay() }
    }
    LaunchedEffect(OpenDownloads.search) {
        if (!OpenDownloads.search) return@LaunchedEffect
        OpenDownloads.search = false
        settingsOpen = false
        player.expanded = false
        openPlaylist = null; openHistory = false; openDownloads = false; openChannel = null
        tab = Tab.Search
        search.focusField++
    }

    fun showDownloads() {
        settingsOpen = false
        settingsStart = null
        player.expanded = false
        openPlaylist = null; openHistory = false; openChannel = null
        if (tab == Tab.Shorts) tab = shortsFrom
        openDownloads = true
    }
    LaunchedEffect(OpenDownloads.requested) {
        if (!OpenDownloads.requested) return@LaunchedEffect
        OpenDownloads.requested = false
        showDownloads()
    }

    LaunchedEffect(AppShortcuts.pending) {
        val which = AppShortcuts.pending ?: return@LaunchedEffect
        AppShortcuts.pending = null
        when (which) {
            "search" -> OpenDownloads.search = true
            "downloads" -> showDownloads()
            "shorts" -> {
                settingsOpen = false
                player.expanded = false
                if (tab != Tab.Shorts) { shortsFrom = tab; tab = Tab.Shorts }
            }
        }
    }

    val scrollToTop = remember { mutableStateMapOf<Tab, Int>() }

    val homeList = rememberLazyListState()
    val subsList = rememberLazyListState()
    val reduced = rememberReducedMotion()
    val morph = remember { PlayerMorph(scope) { expanded -> player.expanded = expanded } }

    var savedExpanded by rememberSaveable { mutableStateOf(false) }
    var reopening by remember { mutableStateOf(savedExpanded) }
    LaunchedEffect(player.controller) {
        if (player.controller == null || !reopening) return@LaunchedEffect
        if (player.current != null) { morph.progress.snapTo(1f); player.expanded = true }
        reopening = false
    }
    LaunchedEffect(player.expanded) { if (!reopening) savedExpanded = player.expanded }

    val rootView = LocalView.current
    DisposableEffect(player.isPlaying, shorts.playing) {
        rootView.keepScreenOn = player.isPlaying || shorts.playing
        onDispose { rootView.keepScreenOn = false }
    }

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(player.expanded) {
        if (player.expanded) { focusManager.clearFocus(force = true); keyboard?.hide() }
    }

    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {

                androidx.lifecycle.Lifecycle.Event.ON_STOP -> if (!host.isChangingConfigurations) {

                    if (!BackgroundPlay.on && !AudioOnly.enabled && !host.isInPictureInPictureMode) player.pause()
                    player.setBackground(true); shorts.setForeground(false); LiveControls.setOnScreen(false)

                    WidgetUpdater.appOnScreen = false; WidgetUpdater.update(host)
                }
                androidx.lifecycle.Lifecycle.Event.ON_START -> { player.setBackground(false); shorts.setForeground(true); LiveControls.setOnScreen(true); WidgetUpdater.appOnScreen = true }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val stackBottom = navBottom.coerceAtLeast(8.dp) +
        if (WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding() > 0.dp) 10.dp else 0.dp
    var optionsFor by remember { mutableStateOf<VideoItem?>(null) }

    var optionsPlaylist by remember { mutableStateOf<PlaylistRef?>(null) }

    var trailPickerFor by remember { mutableStateOf<VideoItem?>(null) }

    val hasMini = player.current != null && tab != Tab.Shorts

    val contentPadding = if (wide) PaddingValues(bottom = stackBottom + (if (hasMini) MiniHeight + MiniGap else 0.dp) + 16.dp)
    else PaddingValues(
        bottom = stackBottom + NavHeight + (if (hasMini) MiniHeight + MiniGap else 0.dp) + 16.dp,
    )

    val railStart = WindowInsets.safeDrawing.only(WindowInsetsSides.Start).asPaddingValues().calculateStartPadding(LayoutDirection.Ltr)
    val showRail = wide && tab != Tab.Shorts
    val pagesStart = if (showRail) RailWidth + railStart else 0.dp

    val activity = LocalContext.current as Activity
    val orientation = rememberOrientationController(activity as ComponentActivity)
    val playerOpen = player.current != null && player.expanded

    val config = LocalConfiguration.current
    val windowLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val landscape = remember(windowLandscape, config.screenWidthDp, config.screenHeightDp, config.densityDpi, orientation.multiWindow) {
        if (!orientation.multiWindow && activity.onSquareScreen()) activity.turnedSideways() else windowLandscape
    }
    val pip = remember(activity) { PipController(activity) }

    orientation.Bind(playerOpen && !AudioOnly.enabled && !player.audioOnlyDownload && !pip.isInPictureInPictureMode, landscape)

    pip.Bind(onClosed = { player.pause() })
    pip.BindActions(
        onRewind = { player.seekBy(-10_000L) },
        onTogglePlay = { player.togglePlay() },
        onForward = { player.seekBy(10_000L) },
    )

    pip.Sync(
        wanted = AutoPip.on && player.isPlaying && player.current != null && player.expanded &&
            !AudioOnly.enabled && !player.audioOnlyDownload && !pip.isInPictureInPictureMode,
        videoAspect = player.videoAspect,
        playing = player.isPlaying,
        actionsEnabled = player.current != null,
    )

    val fullscreenBeforePip = remember { mutableStateOf(false) }

    val tabletop = windowLayout.tabletopY != null && playerOpen && !pip.isInPictureInPictureMode
    val showFullscreen = !tabletop && !tv && if (pip.isInPictureInPictureMode) fullscreenBeforePip.value else orientation.showsFullscreen(playerOpen && !player.audioOnlyDownload, landscape)
    SideEffect { if (!pip.isInPictureInPictureMode) fullscreenBeforePip.value = showFullscreen }
    LaunchedEffect(showFullscreen) { player.fullscreen = showFullscreen }
    SystemBarsHidden(showFullscreen || tabletop || (tv && playerOpen) || pip.isInPictureInPictureMode)

    fun toggleFullscreen() = if (showFullscreen) orientation.exitFullscreen() else orientation.enterFullscreen(vertical = player.videoAspect < 1f)

    fun showChannel(url: String) {

        player.expanded = false
        if (channelState?.url != url) channelState = ChannelState(url, scope)
        playlistOverChannel = false
        openChannel = url
    }

    LaunchedEffect(IncomingLinks.pending) {
        val url = IncomingLinks.pending ?: return@LaunchedEffect
        IncomingLinks.pending = null
        settingsOpen = false
        val playlistId = linkPlaylistId(url)
        if (playlistId != null) {
            player.expanded = false
            if (tab == Tab.Shorts) tab = shortsFrom
            openHistory = false
            openChannel = null
            playlistOverChannel = false
            openPlaylist = PlaylistRef(playlistId, str(R.string.app_link_playlist), null, null)
            return@LaunchedEffect
        }
        when (val target = linkTarget(url, player.current?.id)) {
            is LinkTarget.Seek -> { player.seekTo(target.ms); player.current?.let { player.open(it) } }
            is LinkTarget.Video -> {
                if (tab == Tab.Shorts) tab = shortsFrom
                player.open(
                    VideoItem(
                        id = target.id, title = "", channel = "", channelUrl = null,
                        thumbnail = "https://i.ytimg.com/vi/${target.id}/hqdefault.jpg", avatar = null,
                        durationSec = 0, views = -1, uploaded = null,
                    ),
                    startAtMs = linkStartMs(url),
                )
            }
            is LinkTarget.Channel -> { if (tab == Tab.Shorts) tab = shortsFrom; showChannel(target.url) }
            is LinkTarget.Search -> {
                player.expanded = false
                search.submit(target.query)
                openHistory = false; openDownloads = false; openPlaylist = null; openChannel = null; tab = Tab.Search
            }

            is LinkTarget.Web -> player.actionMessage = str(R.string.app_link_unsupported)
        }
    }

    fun leaveShorts() {
        val back = shortsBackTo
        shortsBackTo = null
        when {
            back == null -> tab = shortsFrom

            !shortsListOnTab -> { tab = shortsFrom; showChannel(back) }

            else -> { showChannel(back); shorts.cover(true); shorts.closeList() }
        }
    }

    val shortFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val shortsBarFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    var tvPlayerWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(tv && playerOpen) {
        if (tv && playerOpen) tvPlayerWasOpen = true

        else if (tvPlayerWasOpen) { tvPlayerWasOpen = false; TvFocusMemory.opener?.focusWhenReady() }
    }
    BackHandler(enabled = player.expanded) { player.expanded = false }
    BackHandler(enabled = !player.expanded && tab != Tab.Home && openPlaylist == null && !openHistory && !openNotifications && !openDownloads) { if (tab == Tab.Shorts) leaveShorts() else tab = Tab.Home }
    BackHandler(enabled = !player.expanded && openHistory) { openHistory = false }
    BackHandler(enabled = !player.expanded && openNotifications) { openNotifications = false }
    BackHandler(enabled = !player.expanded && openDownloads && openPlaylist == null) { openDownloads = false }
    BackHandler(enabled = !player.expanded && openPlaylist != null) { openPlaylist = null }
    BackHandler(enabled = signingIn) { signingIn = false }
    BackHandler(enabled = !player.expanded && openChannel != null && !(playlistOverChannel && openPlaylist != null)) { openChannel = null }
    BackHandler(enabled = tab == Tab.Shorts && shorts.commentsOpen) { shorts.commentsOpen = false }

    BackHandler(enabled = showFullscreen) { orientation.exitFullscreen() }

    val playerBar = remember { PlayerBarState(scope) }
    BackHandler(enabled = playerBar.isOpen && playerOpen && !showFullscreen) { playerBar.closeAll() }
    LaunchedEffect(playerOpen, showFullscreen, player.sheet) {
        if (!playerOpen || showFullscreen || player.sheet != null) playerBar.closeAll()
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current

    val settingsAway by animateFloatAsState(if (settingsOpen) 1f else 0f, if (reduced) snap() else MoodiiSpatial(), label = "settingsAway")

    var navHidden by remember { mutableStateOf(false) }
    val navAutoHide = remember(density) {
        NavAutoHide(with(density) { 24.dp.toPx() }, with(density) { 12.dp.toPx() })
    }
    val navHiddenAmount by animateFloatAsState(
        if (navHidden) 1f else 0f,
        if (reduced) snap() else tween(220, easing = Motion.Emphasized),
        label = "navAutoHide",
    )
    val navAutoHideScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && consumed.y != 0f) {
                    val hidden = navAutoHide.onScroll(consumed.y)
                    if (hidden != navHidden) navHidden = hidden
                }
                return Offset.Zero
            }
        }
    }
    fun revealNav() {
        navAutoHide.reset()
        navHidden = false
    }
    LaunchedEffect(tab, openPlaylist, openChannel, openHistory, openDownloads, settingsOpen, playerOpen, showFullscreen, scrollToTop[tab]) {
        revealNav()
    }

    val shortsMorph = remember { androidx.compose.animation.core.Animatable(if (tab == Tab.Shorts) 1f else 0f) }
    var resumeMain by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(tab) {
        if (tab == Tab.Shorts) {
            resumeMain = resumeMain || player.isPlaying
            player.controller?.pause()
            player.setVideoAside(true)
            shorts.enter()
        } else if (shorts.active) {
            shortsBackTo = null
            shorts.leave()
            player.setVideoAside(false)
            if (resumeMain) player.controller?.play()
            resumeMain = false
        }
    }

    LaunchedEffect(ShortsSetting.enabled) { if (!ShortsSetting.enabled && tab == Tab.Shorts) tab = shortsFrom }
    LaunchedEffect(tab == Tab.Shorts) {
        if (tab == Tab.Shorts) shortsMorph.animateTo(1f, if (reduced) snap() else tween(ShortsEnterMs, easing = androidx.compose.animation.core.LinearEasing))
        else shortsMorph.animateTo(0f, if (reduced) snap() else tween(ShortsExitMs, easing = ShortsExitEasing))
    }
    val shortsShown by remember { derivedStateOf { shortsMorph.value > 0f } }
    SideEffect {
        StatusBarOverVideo.shorts = tab == Tab.Shorts && openChannel == null
        shorts.onMessage = { player.actionMessage = it }
        shorts.onSignIn = { signingIn = true }
        shorts.mainBusy = { player.isBuffering }
    }

    LaunchedEffect(player.expanded, player.current?.id) {
        when {
            player.current == null -> morph.progress.snapTo(0f)

            tv -> morph.progress.snapTo(if (player.expanded) 1f else 0f)
            else -> morph.animateTo(player.expanded, reduced)
        }
    }
    val showPlayer by remember {

        derivedStateOf { player.current != null && (player.expanded || morph.dragging || morph.progress.isRunning || morph.progress.value > 0f) }
    }

    fun selectTab(selected: Tab) {
        when {
            selected == tab && playlistOverChannel && openPlaylist != null -> openPlaylist = null
            selected == tab && openChannel != null -> openChannel = null
            selected == tab && openPlaylist != null -> openPlaylist = null
            selected == tab && openHistory -> openHistory = false
            selected == tab && openNotifications -> openNotifications = false
            selected == tab && openDownloads -> openDownloads = false
            selected == tab -> scrollToTop[selected] = (scrollToTop[selected] ?: 0) + 1
            else -> {
                if (selected == Tab.Shorts) shortsFrom = tab
                openPlaylist = null; openHistory = false; openNotifications = false; openDownloads = false; openChannel = null; tab = selected
                if (selected == Tab.Search) search.focusField++
            }
        }
    }

    SideEffect { shorts.cover(tab == Tab.Shorts && openChannel != null) }
    BackHandler(enabled = tab == Tab.Shorts && shorts.channelMenu) { shorts.channelMenu = false }

    BoxWithConstraints(Modifier.fillMaxSize().themedPageBackground(c, c.surface, isDarkTheme())) {

        val endInset = WindowInsets.safeDrawing.only(WindowInsetsSides.End).asPaddingValues().calculateEndPadding(LayoutDirection.Ltr)
        val playerLayout = when {
            !wide -> PlayerLayout.Phone
            windowLayout.foldX != null -> PlayerLayout.Book(with(density) { windowLayout.foldX.toDp() })
            else -> PlayerLayout.Tablet(moreWidth = ((maxWidth - RailWidth - railStart) * 0.38f).coerceIn(300.dp, 460.dp))
        }

        val playerStart = if (playerLayout is PlayerLayout.Tablet) RailWidth + railStart else 0.dp

        val stageWidth = when (playerLayout) {
            is PlayerLayout.Tablet -> maxWidth - playerStart - playerLayout.moreWidth
            else -> maxWidth
        }
        val stageFloor = maxOf(StageMinAspect, stageWidth / (maxHeight * StageMaxHeightShare))
        SideEffect { player.stageFloor = stageFloor }

        val stageAspect = player.stageAspect
        val geometry = remember(constraints.maxWidth, constraints.maxHeight, stackBottom, statusTop, density, stageAspect, wide, playerStart, stageWidth, endInset) {
            with(density) {

                val left = playerStart.toPx()
                val w = constraints.maxWidth.toFloat() - left
                val h = constraints.maxHeight.toFloat()

                val miniBottom = if (wide) h - stackBottom.toPx() else h - (stackBottom + NavHeight + MiniGap).toPx()
                val miniW = minOf(w - 32.dp.toPx(), MiniWidth.toPx())
                val miniLeft = if (wide) w - (16.dp + endInset).toPx() - miniW else (w - miniW) / 2f
                val miniCard = Rect(miniLeft, miniBottom - MiniHeight.toPx(), miniLeft + miniW, miniBottom)
                val thumb = Rect(
                    Offset(miniCard.left + MiniThumbStart.toPx(), miniCard.top + (MiniHeight - MiniThumbHeight).toPx() / 2f),
                    Size(MiniThumbWidth.toPx(), MiniThumbHeight.toPx()),
                )
                val side = StageSideGap.toPx()
                val stageTop = (statusTop + StageTopGap).toPx()
                val sw = stageWidth.toPx()
                val stage = Rect(side, stageTop, sw - side, stageTop + (sw - 2 * side) / stageAspect)
                MorphGeometry(
                    screen = Size(w, h),
                    miniCard = miniCard,
                    miniThumb = thumb,
                    stage = stage,
                    miniRadius = MiniRadius.toPx(),
                    thumbRadius = MiniThumbRadius.toPx(),
                    stageRadius = StageRadius.toPx(),
                )
            }
        }
        SideEffect { morph.geometry = geometry }

        val sharedSurface = remember(player) {
            androidx.compose.runtime.movableContentOf { m: Modifier -> VideoSurface(player.controller, m) }
        }
        val queueAdd = remember(player) { { v: VideoItem -> player.addToQueue(v) } }
        val queueIndex = remember(player.queue) {
            buildMap { player.queue.forEachIndexed { i, v -> putIfAbsent(v.id, i + 1) } }
        }
        CompositionLocalProvider(

            LocalVideoSurface provides if (pip.isInPictureInPictureMode) NoVideoSurface else sharedSurface,
            LocalPictureInPicture provides pip,
            LocalVideoMenu provides { optionsPlaylist = null; optionsFor = it },
            LocalSignInOpener provides { player.expanded = false; signingIn = true },

            LocalMessage provides { player.actionMessage = it },

            LocalQueueAdd provides if (tv) null else queueAdd,
            LocalQueueIndex provides queueIndex,
            LocalCurrentVideo provides player.current?.id,
            LocalDownloadsOpener provides { showDownloads() },
            LocalChannelOpener provides { url -> showChannel(url) },
            LocalSearchOpener provides { q ->
                player.expanded = false
                settingsOpen = false
                search.submit(q)
                openPlaylist = null; openHistory = false; openDownloads = false; openChannel = null; tab = Tab.Search
            },
            LocalWindowLayout provides windowLayout,
        ) {

        CompositionLocalProvider(LocalLinkOpener provides rememberLinkOpener(player)) {
        Box(
            Modifier
                .padding(start = pagesStart)

                .then(if (!wide && tab != Tab.Shorts) Modifier.nestedScroll(navAutoHideScroll) else Modifier),
        ) {

        val openSettings = { settingsStart = null; settingsOpen = true }
        val openAccount = {
            if (Account.signedIn && !GuestMode.active) {
                settingsStart = SettingsPage.Account
                settingsOpen = true
            } else {
                signingIn = true
            }
        }
        when (tab) {
                Tab.Home -> HomeScreen(
                    lib, contentPadding, onOpen = player::open,
                    onQueue = { list -> list.forEach(player::addToQueue) },
                    onSearch = { tab = Tab.Search; search.focusField++ },
                    onSignIn = { signingIn = true }, onAccount = openAccount,
                    onSettings = openSettings,
                    onNotifications = { openNotifications = true },
                    onEditFilters = { settingsStart = SettingsPage.YourFeed; settingsOpen = true },
                    scrollToTop = scrollToTop[Tab.Home] ?: 0,
                    state = homeList,
                    shortsCard = if (wide && ShortsSetting.enabled && shorts.items.isNotEmpty()) {
                        { m -> ShortsHomeCard(shorts, onOpen = { selectTab(Tab.Shorts) }, modifier = m) }
                    } else null,
                    onOpenShorts = ::openShorts,
                )
                Tab.Subscriptions -> SubscriptionsScreen(
                    lib, contentPadding, onOpen = player::open,
                    onSignIn = { signingIn = true }, onAccount = openAccount,
                    onSettings = openSettings,
                    onEditFilters = { settingsStart = SettingsPage.YourFeed; settingsOpen = true },
                    scrollToTop = scrollToTop[Tab.Subscriptions] ?: 0,
                    state = subsList,
                    onOpenShorts = ::openShorts,
                )
                Tab.Shorts -> ShortsScreen(
                    shorts, { shortsMorph.value }, overlayBottom = stackBottom + GlassHeight + 16.dp,
                    shortFocus = shortFocus, barFocus = if (tv) shortsBarFocus else null,
                )
                Tab.Search -> SearchScreen(
                    search, contentPadding, onOpen = player::open,
                    onOpenPlaylist = { openHistory = false; playlistOverChannel = false; openPlaylist = it },
                    scrollToTop = scrollToTop[Tab.Search] ?: 0,
                    onSettings = openSettings,
                    channels = lib.channels,
                    onOpenAt = { v, ms -> player.open(v, startAtMs = ms) },
                )
                Tab.Library -> LibraryScreen(
                    lib, contentPadding, onOpen = player::open, onOpenPlaylist = { openHistory = false; openPlaylist = it },
                    onSignIn = { signingIn = true }, onAccount = openAccount,
                    onSettings = openSettings,
                    onOpenHistory = { openHistory = true },
                    onOpenDownloads = { openDownloads = true },
                    scrollToTop = scrollToTop[Tab.Library] ?: 0,
                    onOpenAt = { v, ms -> player.open(v, startAtMs = ms) },
                )
        }

        AnimatedVisibility(
            visible = openHistory,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            Box(Modifier.tvPage(toRail = true)) {
                HistoryScreen(lib.history, contentPadding, onBack = { openHistory = false }, onOpen = player::open)
            }
        }

        AnimatedVisibility(
            visible = openNotifications,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            Box(Modifier.tvPage(toRail = true)) {
                NotificationsScreen(
                    lib.notifications, contentPadding, onBack = { openNotifications = false },
                    onOpen = { v ->
                        if (v.id.length == 11) {
                            if (v.short) {
                                openNotifications = false
                                openShorts(ShortsList(listOf(v), 0))
                                if (v.openComments) shorts.openComments()
                            } else {
                                player.open(v)
                                if (v.openComments) player.sheet = PlayerSheet.Comments
                            }
                        }
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = openDownloads,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            Box(Modifier.tvPage(toRail = true)) {
                DownloadsScreen(
                    contentPadding, onBack = { openDownloads = false }, onOpen = player::open,
                    onSettings = { settingsStart = SettingsPage.Downloads; settingsOpen = true }, player = player,
                )
            }
        }

        AnimatedVisibility(
            visible = openPlaylist != null,
            modifier = Modifier.zIndex(if (playlistOverChannel) 1f else 0f),
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {

            val shown = remember { LastPlaylist() }
            if (openPlaylist != null && playlistFeed != null) { shown.playlist = openPlaylist; shown.feed = playlistFeed }
            val pl = shown.playlist
            val feed = shown.feed
            if (pl != null && feed != null) Box(Modifier.tvPage(toRail = true)) {

                val editable = LocalPlaylists.isLocal(pl.id) ||
                    (Account.signedIn && (pl.id == "WL" || lib.playlists.any { it.id == pl.id }))
                PlaylistScreen(
                    pl, feed, contentPadding, onBack = { openPlaylist = null }, onOpen = player::open,
                    onPlayAll = { shuffle, f ->
                        val token = player.playAll(f.videos.filterNot(Dismissed::hides), shuffle)

                        f.loadAll { added -> player.appendPlayAll(token, added.filterNot(Dismissed::hides), shuffle) }
                    },
                    onDownloadAll = { videos, height ->
                        val list = videos.filterNot(Dismissed::hides)
                        Downloads.requestAll(list, height)
                        player.actionMessage = str(R.string.ui_download_all_note, wholeCount(list.size))
                    },
                    onRemove = if (editable) { v -> removeFromPlaylist(scope, feed, pl, v, player) } else null,
                    onOptions = if (editable) { v -> optionsPlaylist = pl; optionsFor = v } else null,
                    onDelete = if (LocalPlaylists.isLocal(pl.id)) { { LocalPlaylists.delete(pl.id); openPlaylist = null } } else null,
                )
            }
        }

        AnimatedVisibility(
            visible = openChannel != null,
            enter = if (reduced) fadeIn(snap()) else slideInHorizontally(tween(340, easing = Motion.Emphasized)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(snap()) else slideOutHorizontally(tween(300, easing = Motion.Emphasized)) { it } + fadeOut(tween(220)),
        ) {
            channelState?.let { ch -> Box(Modifier.tvPage(toRail = true)) {
                ChannelScreen(
                    ch, contentPadding, onBack = { openChannel = null },

                    onOpen = { v -> if (tab == Tab.Shorts) tab = shortsFrom; player.open(v) },
                    onOpenShorts = ::openShorts,
                    onOpenPlaylist = { playlistOverChannel = true; openPlaylist = it },
                    onMessage = { player.actionMessage = it },
                )
            } }
        }

        }

        if (showRail) {
            NavRail(
                selected = tab,
                tabs = Tab.entries.filter { (it != Tab.Shorts || ShortsSetting.enabled) && (it != Tab.Subscriptions || !GuestMode.active) },
                onSelect = { t -> if (player.expanded) player.expanded = false; selectTab(t) },
                modifier = Modifier.graphicsLayer { alpha = 1f - settingsAway },
            )
        }

        val pageColor = c.surface
        val vignette = remember(pageColor) { vignetteBrush(pageColor, opaqueAtTop = false) }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(navBottom + 24.dp)

                .graphicsLayer { alpha = 1f - shortsMorph.value }
                .drawBehind { drawRect(vignette) },
        )

        BottomGestureGuard(Modifier.align(Alignment.BottomCenter))

        if (hasMini) {

            val dismiss = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(player.current?.id) { dismiss.snapTo(0f) }
            val dismissDistance = with(density) { 56.dp.toPx() }
            MiniPlayer(
                player,
                onExpand = { player.expanded = true },
                showVideo = !showPlayer && !showFullscreen,
                modifier = Modifier

                    .align(if (wide) Alignment.BottomEnd else Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp + if (wide) endInset else 0.dp, bottom = if (wide) stackBottom else stackBottom + NavHeight + MiniGap)
                    .widthIn(max = MiniWidth)

                    .graphicsLayer {
                        val away = maxOf(settingsAway, navHiddenAmount)
                        translationY = dismiss.value + away * (MiniHeight + MiniGap + NavHeight + stackBottom + 24.dp).toPx()

                        alpha = (if (showPlayer) 0f else 1f) * (1f - (dismiss.value / (dismissDistance * 1.6f)).coerceIn(0f, 1f)) * (1f - away)
                    }
                    .draggable(
                        state = rememberDraggableState { delta ->

                            if (!morph.dragging && morph.progress.value <= 0f && (delta > 0f || dismiss.value > 0f)) {
                                scope.launch { dismiss.snapTo((dismiss.value + delta).coerceAtLeast(0f)) }
                            } else {
                                morph.dragBy(delta)
                            }
                        },
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            if (morph.dragging) {
                                morph.settle(velocity, reduced)
                            } else if (dismiss.value > 0f) {
                                if (dismiss.value > dismissDistance || velocity > 800f) {
                                    scope.launch {
                                        if (!reduced) dismiss.animateTo(dismissDistance * 2.2f, tween(200, easing = Motion.Emphasized))
                                        player.close()
                                    }
                                } else {
                                    scope.launch { dismiss.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 600f)) }
                                }
                            }
                        },
                    ),
            )
        }

        if (showPlayer && !showFullscreen && !tabletop && !tv) {
            Box(Modifier.padding(start = playerStart)) {
                PlayerScreen(
                    player, morph,
                    onOpen = player::open,
                    onCollapse = { player.expanded = false },
                    onFullscreen = { toggleFullscreen() },

                    bottomClearance = if (PlayerControls.inBar) stackBottom + NavHeight + PlayerBarRaise + 16.dp else stackBottom + 16.dp,
                    layout = playerLayout,
                    statusBleed = playerStart,
                    barBusy = playerBar.isOpen || playerBar.scrubShown,
                )
            }
        }

        val barAside by animateFloatAsState(
            if (player.sheet.isPanel && playerOpen) 1f else 0f,
            if (reduced) snap() else tween(280, easing = Motion.Emphasized), label = "barAside",
        )

        val navAway = { maxOf(settingsAway, navHiddenAmount, if (PlayerControls.inBar) barAside else maxOf(barAside, ramp(morph.progress.value, 0f, 0.5f))) }

        if (playerBar.isOpen && playerOpen) {
            Box(
                Modifier.fillMaxSize().pointerInput(playerBar) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        playerBar.closeAll()
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                },
            )
        }

        if (!tabletop && !tv && (!wide || (PlayerControls.inBar && showPlayer && !showFullscreen))) Box(Modifier.fillMaxSize()) {

            if (!wide) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(NavHeight + stackBottom)
                        .graphicsLayer {
                            val resting = 1f - ramp(morph.progress.value, 0f, 0.25f)
                            val shown = (1f - shortsMorph.value) * (1f - navAway()) * resting
                            alpha = shown
                            translationY = navAway() * (NavHeight + stackBottom + 24.dp).toPx()
                        }
                        .background(c.surface),
                ) {
                    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(0.5.dp).background(c.outlineVariant))
                }
            }
            NavPill(
                selected = tab,
                onSelect = ::selectTab,
                player = player,
                morph = morph,
                controlsActive = PlayerControls.inBar && player.current != null && (player.expanded || morph.dragging),
                bar = playerBar,
                onFullscreen = { toggleFullscreen() },
                shorts = { shortsMorph.value },
                tabsEnabled = !shortsShown && !wide,

                fade = { (1f - navAway()) * if (wide) ramp(morph.progress.value, 0.55f, 0.95f) else 1f },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = stackBottom)
                    .graphicsLayer {

                        translationY = navAway() * (NavHeight + PlayerBarRaise + stackBottom + 24.dp).toPx()
                    },
            )
        }

        val shortsSide = shortsMargin(windowLayout, maxWidth, maxHeight)
        Box(Modifier.align(Alignment.BottomStart).padding(start = shortsSide?.first ?: 0.dp).width(shortsSide?.second ?: maxWidth).fillMaxHeight()) {
            if (shortsShown) {
                val shortsAside by animateFloatAsState(
                    if (shorts.commentsOpen || openChannel != null) 1f else 0f,
                    if (reduced) snap() else tween(280, easing = Motion.Emphasized), label = "shortsAside",
                )
                ShortsBar(
                    shorts,
                    progress = { shortsMorph.value },
                    onBack = ::leaveShorts,
                    focus = if (tv) shortsBarFocus else null,
                    shortFocus = if (tv) shortFocus else null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = stackBottom)
                        .widthIn(max = NavWidth)
                        .fillMaxWidth()
                        .height(NavHeight)
                        .graphicsLayer {
                            translationY = shortsAside * (NavHeight + stackBottom + 24.dp).toPx()
                            alpha = 1f - shortsAside
                        },
                )
            }

            if (shortsShown) ShortsChannelMenu(shorts, bottom = stackBottom + GlassHeight + 10.dp, onChannel = ::showChannel)
        }

        if (showFullscreen) FullscreenPlayer(player, onExit = { orientation.exitFullscreen() })
        if (tv && playerOpen) TvPlayer(player, onClose = { player.expanded = false }, onOpen = player::open, onChannel = ::showChannel)
        windowLayout.tabletopY?.takeIf { tabletop }?.let { fold ->
            with(density) { TabletopPlayer(player, foldTop = fold.start.toDp(), foldBottom = fold.endInclusive.toDp()) }
        }

        AnimatedVisibility(
            visible = settingsOpen,
            enter = if (reduced) fadeIn(snap()) else
                scaleIn(MoodiiSpatial(), initialScale = 0.94f) + slideInVertically(MoodiiSpatial()) { it / 12 } + fadeIn(tween(220)),
            exit = if (reduced) fadeOut(snap()) else
                scaleOut(MoodiiSpatial(), targetScale = 0.96f) + slideOutVertically(MoodiiSpatial()) { it / 16 } + fadeOut(tween(160)),
        ) {
            Box(Modifier.tvPage()) { SettingsScreen(
                player,
                active = settingsOpen,
                onClose = { settingsOpen = false; settingsStart = null },
                onSignIn = { signingIn = true },
                startPage = settingsStart,
                onOpenDownloads = { showDownloads() },
                onSignedOut = { lib.reset(); player.refreshAccountState() },
                channels = lib.channels,

                wide = wide,
            ) }
        }
        if (signingIn) Box(Modifier.tvPage()) {
            SignInScreen(
                onDone = {
                    signingIn = false
                    player.refreshAccountState()
                    if (player.error != null && player.botCheck) player.retry(expand = player.expanded)
                },
                onCancel = { signingIn = false },
            )
        }

        if (AccountSwitcher.open) AccountSwitcherSheet(
            onDismiss = { AccountSwitcher.open = false },
            onAdd = { AccountSwitcher.open = false; signingIn = true },
        )

        when (player.sheet) {
            PlayerSheet.Quality -> QualitySheet(player, onDismiss = { player.sheet = null })
            PlayerSheet.Speed -> SpeedSheet(player, onDismiss = { player.sheet = null })
            PlayerSheet.Audio -> AudioSheet(player, onDismiss = { player.sheet = null })
            PlayerSheet.Comments, PlayerSheet.Transcript, PlayerSheet.Chat -> Unit
            PlayerSheet.Captions -> CaptionsSheet(player, onDismiss = { player.sheet = null }, onTranscript = { player.sheet = PlayerSheet.Transcript })
            PlayerSheet.Queue -> QueueSheet(player, onDismiss = { player.sheet = null })
            null -> Unit
        }
        optionsFor?.let { video ->
            val from = optionsPlaylist
            val feed = playlistFeed
            val remove: Pair<String, () -> Unit>? = if (from != null && feed != null && openPlaylist?.id == from.id) {
                val label = if (from.id == "WL") str(R.string.ui_remove_from_watch_later) else str(R.string.ui_remove_from_playlist, from.title)
                label to { removeFromPlaylist(scope, feed, from, video, player) }
            } else null
            VideoOptionsSheet(
                video, player,
                onDismiss = { optionsFor = null; optionsPlaylist = null },
                remove = remove,
                onAddToTrail = if (GuestMode.active) null else { v ->
                    optionsFor = null
                    optionsPlaylist = null
                    trailPickerFor = v
                },
            )
        }
        trailPickerFor?.let { video ->
            TrailPickerSheet(
                video,
                onMessage = { player.actionMessage = it },
                onDismiss = { trailPickerFor = null },
            )
        }

        player.playlistTarget?.let { video -> SaveToPlaylistSheet(player, video, maxHeight = maxHeight - panelRestTop(player)) }
        player.downloadTarget?.let { video -> DownloadSheet(video, player, onDismiss = { player.downloadTarget = null }) }

        if (!showPlayer) {
            QueueMessage(player, Modifier.align(Alignment.BottomCenter).padding(bottom = stackBottom + NavHeight + (if (hasMini) MiniHeight + MiniGap else 0.dp) + 12.dp))
        }

        if (pip.isInPictureInPictureMode) {
            Box(
                Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false).consume()
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                },
            ) {
                Box(Modifier.fillMaxSize().aspectFit(player.videoAspect)) {

                    if (player.audioOnlyDownload) Thumbnail(player.current?.let(Downloads::withLocalThumb)?.thumbnail, Modifier.fillMaxSize(), radius = 0)
                    else sharedSurface(Modifier.fillMaxSize())
                }
            }
        }
        }
        }
    }
}

@Composable
private fun QueueMessage(player: PlayerState, modifier: Modifier) {
    val message = player.actionMessage ?: return
    val undo = player.actionUndo?.takeIf { it.first == message }?.second
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(if (undo != null) UndoWindowMs else 2_000)
        if (player.actionMessage == message) player.actionMessage = null
        if (player.actionUndo?.first == message) player.actionUndo = null
    }
    val c = MaterialTheme.colorScheme
    Row(
        modifier.clip(RoundedCornerShape(50)).background(c.inverseSurface)
            .padding(start = 18.dp, end = if (undo != null) 6.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, color = c.inverseOnSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(vertical = 11.dp))
        if (undo != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                str(R.string.video_undo), color = c.inversePrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).pressable {
                    undo()
                    player.actionUndo = null
                    player.actionMessage = null
                }.padding(horizontal = 12.dp, vertical = 11.dp),
            )
        }
    }
}

private fun <T> MoodiiSpatial() = spring<T>(dampingRatio = 0.86f, stiffness = 650f)

private class LastPlaylist {
    var playlist: PlaylistRef? = null
    var feed: FeedState? = null
}

private object AppShortcuts {
    var pending by mutableStateOf<String?>(null)
}

private const val ShortcutExtra = "shortcut"
