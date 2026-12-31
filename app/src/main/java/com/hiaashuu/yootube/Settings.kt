package com.hiaashuu.yootube

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.Normalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.rounded.BugReport
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

enum class SettingsPage(@StringRes val titleRes: Int, val icon: ImageVector) {
    Playback(R.string.settings_playback, Icons.Rounded.PlayCircle),
    Downloads(R.string.settings_downloads, Icons.Rounded.Download),
    Captions(R.string.settings_captions_dubbing, Icons.Rounded.ClosedCaption),
    SponsorBlock(R.string.settings_sponsorblock, Icons.Rounded.FastForward),
    Shorts(R.string.ui_shorts, Icons.Rounded.SlowMotionVideo),
    Focus(R.string.settings_focus, Icons.Rounded.FilterCenterFocus),
    YourFeed(R.string.settings_your_feed, Icons.Rounded.Tune),
    Appearance(R.string.ui_appearance, Icons.Rounded.Palette),
    Language(R.string.language_title, Icons.Rounded.Translate),
    Notifications(R.string.settings_notifications, Icons.Rounded.Notifications),
    About(R.string.settings_about, Icons.Rounded.Info),
    Account(R.string.settings_account, Icons.Rounded.Person),
}

enum class SettingsGroup(@StringRes val titleRes: Int, val icon: ImageVector) {
    AccountPrivacy(R.string.settings_group_account_privacy, Icons.Rounded.Person),
    Playback(R.string.settings_group_playback, Icons.Rounded.PlayCircle),
    DiscoveryCountry(R.string.settings_group_discovery_country, Icons.Rounded.Public),
    Shorts(R.string.settings_group_shorts, Icons.Rounded.SlowMotionVideo),
    AppearanceLanguage(R.string.settings_group_appearance_language, Icons.Rounded.Palette),
    DownloadsStorage(R.string.settings_group_downloads_storage, Icons.Rounded.Download),
    Notifications(R.string.settings_group_notifications, Icons.Rounded.Notifications),
    Accessibility(R.string.settings_group_accessibility, Icons.Rounded.ClosedCaption),
    DiagnosticsAbout(R.string.settings_group_diagnostics_about, Icons.Rounded.Info);

    val pages: List<SettingsPage> get() = when (this) {
        AccountPrivacy -> listOf(SettingsPage.Account)
        Playback -> listOf(SettingsPage.Playback, SettingsPage.SponsorBlock)
        DiscoveryCountry -> listOf(SettingsPage.YourFeed, SettingsPage.Focus)
        Shorts -> listOf(SettingsPage.Shorts)
        AppearanceLanguage -> listOf(SettingsPage.Appearance, SettingsPage.Language)
        DownloadsStorage -> listOf(SettingsPage.Downloads)
        Notifications -> listOf(SettingsPage.Notifications)
        Accessibility -> listOf(SettingsPage.Captions)
        DiagnosticsAbout -> listOf(SettingsPage.About)
    }
}

internal fun settingsGroupOf(page: SettingsPage): SettingsGroup =
    SettingsGroup.entries.first { page in it.pages }

private val SettingsCardCorner = 16.dp
private val BarHeight = 64.dp
private val OuterCorner = 21.dp
private val InnerCorner = 7.dp
private val JoinGap = 3.dp

private const val SourceUrl = "https://github.com/Hiaashuu/YooTube"
private const val DonateUrl = ""

@Composable
fun SettingsScreen(
    player: PlayerState,
    active: Boolean,
    onClose: () -> Unit,
    onSignIn: () -> Unit,
    onSignedOut: () -> Unit,
    wide: Boolean = false,

    startPage: SettingsPage? = null,

    onOpenDownloads: () -> Unit = {},

    channels: List<ChannelRef> = emptyList(),
) {
    val c = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()
    var page by rememberSaveable { mutableStateOf(startPage) }
    var group by rememberSaveable { mutableStateOf<SettingsGroup?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    var target by remember { mutableStateOf<String?>(null) }

    var findSeq by remember { mutableIntStateOf(0) }
    val indexScroll = rememberScrollState()
    val searchFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val panelShift = with(LocalDensity.current) { 24.dp.roundToPx() }

    var wasActive by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(active, startPage) {
        if (active && (!wasActive || startPage != null)) {
            page = startPage
            group = null
            query = ""
            target = null
        }
        wasActive = active
    }

    fun openPage(to: SettingsPage, key: String?, fromGroup: Boolean = false) {
        target = key
        page = to
        if (!fromGroup) group = null
        if (key != null) findSeq++
    }

    fun openGroup(to: SettingsGroup) {
        target = null
        query = ""
        focusManager.clearFocus(force = true)
        if (to.pages.size == 1) {
            page = to.pages.single()
            group = null
        } else {
            group = to
            page = null
        }
    }

    fun pickHit(hit: Hit) {
        focusManager.clearFocus(force = true)
        val hitPage = hit.page
        if (hitPage != null) {
            openPage(hitPage, hit.key)
        } else {
            val g = hit.group ?: return
            if (hit.key != null) {
                group = g
                page = null
                target = hit.key
                findSeq++
            } else {
                openGroup(g)
            }
        }
    }

    val close = { focusManager.clearFocus(force = true); onClose() }

    BackHandler(enabled = active) {
        when {
            !wide && page != null && page != startPage -> { page = null; target = null }
            !wide && group != null -> { group = null; target = null }
            query.isNotEmpty() -> query = ""
            else -> close()
        }
    }

    @Composable
    fun Front(selected: SettingsGroup?) = FrontPane(
        player = player,
        query = query,
        onQuery = { query = it },
        scroll = indexScroll,
        searchFocus = searchFocus,
        selected = selected,
        onOpenGroup = ::openGroup,
        onPick = ::pickHit,
        onClose = close,
    )

    @Composable
    fun Category(shown: SettingsPage, inPanel: Boolean, onBack: () -> Unit, onContinue: () -> Unit = onBack) {
        val scroll = rememberScrollState()
        val find = remember(shown) { Find(target, reduced) }
        find.key = target
        SettingsPageFrame(
            title = stringResource(shown.titleRes),
            summary = summaryOf(shown),
            scroll = scroll,
            find = find,
            findSeq = findSeq,
            inPanel = inPanel,
            onBack = onBack,
        ) {
            CompositionLocalProvider(LocalFind provides find) {
                when (shown) {
                    SettingsPage.Playback -> PlaybackPage(player)
                    SettingsPage.Downloads -> DownloadsPage(onOpenDownloads)
                    SettingsPage.Captions -> CaptionsPage(player)
                    SettingsPage.SponsorBlock -> SponsorBlockPage()
                    SettingsPage.Shorts -> ShortsPage()
                    SettingsPage.Focus -> FocusPage()
                    SettingsPage.YourFeed -> YourFeedPage(channels)
                    SettingsPage.Appearance -> AppearancePage()
                    SettingsPage.Language -> LanguagePage()
                    SettingsPage.Notifications -> NotificationsPage(player)
                    SettingsPage.About -> AboutPage(player)
                    SettingsPage.Account -> AccountPage(onSignIn, onSignedOut, onContinue)
                }
            }
        }
    }

    @Composable
    fun Group(shown: SettingsGroup, inPanel: Boolean, onBack: () -> Unit) {
        val scroll = rememberScrollState()
        val find = remember(shown) { Find(target, reduced) }
        find.key = target
        SettingsPageFrame(
            title = stringResource(shown.titleRes),
            summary = groupSummary(shown),
            scroll = scroll,
            find = find,
            findSeq = findSeq,
            inPanel = inPanel,
            onBack = onBack,
        ) {
            CompositionLocalProvider(LocalFind provides find) {
                if (shown == SettingsGroup.DiscoveryCountry) {
                    GroupLabel(stringResource(R.string.settings_section_country))
                    CountrySettingCard()
                    Spacer(Modifier.height(14.dp))
                    GroupLabel("Audience Targeting Guide")
                    AudienceTargetingGuideCard()
                    Spacer(Modifier.height(8.dp))
                    GroupLabel(stringResource(R.string.settings_discovery_controls))
                } else {
                    Spacer(Modifier.height(8.dp))
                }
                CategoryTiles(shown.pages, null, onOpen = { openPage(it, null, fromGroup = true) })
            }
        }
    }

    if (wide) {
        val selectedGroup = page?.let(::settingsGroupOf) ?: group ?: SettingsGroup.Playback
        val detailPage = page
        val detailGroup = selectedGroup
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(c.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            val listWidth = (maxWidth * 0.42f).coerceIn(300.dp, 380.dp)
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(listWidth).fillMaxHeight()) { Front(selected = selectedGroup) }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = statusTop + 8.dp, end = 12.dp)
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surfaceContainerLow),
                ) {
                    AnimatedContent(
                        targetState = detailPage to detailGroup,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            if (reduced) fadeIn(snap()) togetherWith fadeOut(snap())
                            else (fadeIn(tween(180)) + slideInVertically(tween(220)) { panelShift / 2 }) togetherWith fadeOut(tween(120))
                        },
                        label = "settingsPanel",
                    ) { (shownPage, shownGroup) ->
                        if (shownPage != null) {
                            Category(shownPage, inPanel = true, onBack = { page = null; target = null }, onContinue = close)
                        } else {
                            Group(shownGroup, inPanel = true) { group = null; target = null }
                        }
                    }
                }
            }
        }
        return
    }

    AnimatedContent(
        targetState = page to group,
        modifier = Modifier.fillMaxSize().background(c.surface),
        transitionSpec = {
            val forward = targetState.first != null || targetState.second != null
            if (reduced) fadeIn(snap()) togetherWith fadeOut(snap())
            else (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { if (forward) it / 12 else -it / 12 }) togetherWith
                fadeOut(tween(140))
        },
        label = "settingsPage",
    ) { (shownPage, shownGroup) ->
        when {
            shownPage != null -> Category(shownPage, inPanel = false, onBack = { if (shownPage == startPage) close() else { page = null; target = null } }, onContinue = close)
            shownGroup != null -> Group(shownGroup, inPanel = false) { group = null; target = null }
            else -> Front(selected = null)
        }
    }
}

@Composable
private fun FrontPane(
    player: PlayerState,
    query: String,
    onQuery: (String) -> Unit,
    scroll: ScrollState,
    searchFocus: FocusRequester,
    selected: SettingsGroup?,
    onOpenGroup: (SettingsGroup) -> Unit,
    onPick: (Hit) -> Unit,
    onClose: () -> Unit,
) {
    SettingsPageFrame(
        title = stringResource(R.string.settings_title),
        subtitle = "PREFERENCES",
        summary = null,
        scroll = scroll,
        find = null,
        onBack = onClose,
        onSearch = null,
        trailingActions = { ThemeTogglePill() },
    ) {
        SearchField(query, onQuery, searchFocus)
        if (query.isBlank()) FrontPage(player, selected, onOpenGroup) else Results(query, onPick)
    }
}

@Composable
private fun ThemeTogglePill() {
    val c = MaterialTheme.colorScheme
    val settings = LocalAppThemeSettings.current
    val modes = listOf(
        ThemeMode.AUTO to Icons.Rounded.BrightnessAuto,
        ThemeMode.LIGHT to Icons.Rounded.LightMode,
        ThemeMode.DARK to Icons.Rounded.DarkMode,
    )
    androidx.compose.material3.Surface(
        shape = CircleShape,
        color = c.surfaceContainerHigh,
        border = if (settings.cardBorders) BorderStroke(1.dp, c.outlineVariant.copy(alpha = 0.65f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            modes.forEach { (mode, icon) ->
                val active = settings.themeMode == mode
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (active) c.primary else Color.Transparent)
                        .clickable { settings.chooseThemeMode(mode) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.label,
                        tint = if (active) c.onPrimary else c.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private val SettingsEase = CubicBezierEasing(0.2f, 0.85f, 0.22f, 1f)

@Composable
private fun SettingsPageFrame(
    title: String,
    summary: String?,
    scroll: ScrollState,
    find: Find?,
    onBack: () -> Unit,
    findSeq: Int = 0,
    subtitle: String? = null,
    inPanel: Boolean = false,
    onSearch: (suspend () -> Unit)? = null,
    trailingActions: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val dark = isDarkTheme()
    val density = LocalDensity.current
    val statusTop = if (inPanel) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val surface = if (inPanel) c.surfaceContainerLow else c.surface
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val headerBarHeight = 68.dp
    if (find != null) {
        find.scroll = scroll
        find.topPx = with(density) { (statusTop + headerBarHeight + 12.dp).toPx() }
        LaunchedEffect(find, findSeq) { find.reach() }
    }
    val pageBg = if (inPanel) Modifier.background(surface) else Modifier.themedPageBackground(c, surface, dark)
    Box(Modifier.fillMaxSize().then(pageBg)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .verticalScroll(scroll)
                .onGloballyPositioned { find?.content = it }
                .padding(horizontal = if (inPanel) 20.dp else 16.dp),
        ) {
            Spacer(Modifier.height(statusTop + headerBarHeight))
            if (summary != null) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 8.dp),
                )
            }
            content()
            Spacer(Modifier.height(36.dp))
        }

        val scrolled = scroll.value > 0
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (scrolled) surface.copy(alpha = 0.96f) else Color.Transparent),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = statusTop)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularActionIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.ui_back),
                    onClick = onBack,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = c.onSurface,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(),
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val searchAction = onSearch
                    if (searchAction != null) {
                        CircularActionIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.settings_search),
                            onClick = { scope.launch { searchAction() } },
                        )
                    }
                    trailingActions?.invoke()
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, focus: FocusRequester) {
    val c = MaterialTheme.colorScheme
    val settings = LocalAppThemeSettings.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current

    fun done() {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        view.postDelayed({ view.context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(view.windowToken, 0) }, 120)
    }
    Row(
        Modifier
            .padding(top = 6.dp)
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .background(c.surfaceContainerHigh)
            .then(if (settings.cardBorders) Modifier.border(1.dp, c.outlineVariant.copy(alpha = 0.65f), CircleShape) else Modifier)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    stringResource(R.string.settings_search),
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = LocalTextStyle.current.merge(MaterialTheme.typography.bodyLarge.copy(color = c.onSurface)),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { done() }, onDone = { done() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        if (query.isNotEmpty()) {
            CircularActionIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.ui_clear_search),
                onClick = { onQuery("") },
                size = 34.dp,
                iconSize = 18.dp,
                containerColor = c.surfaceContainerHighest,
                contentColor = c.onSurfaceVariant,
            )
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun FrontPage(player: PlayerState, selected: SettingsGroup?, onOpenGroup: (SettingsGroup) -> Unit) {
    val c = MaterialTheme.colorScheme
    AccountCard { onOpenGroup(SettingsGroup.AccountPrivacy) }
    QuickToggles(player)
    Text(
        text = "PREFERENCE CATEGORIES",
        style = MaterialTheme.typography.labelMedium,
        color = c.primary,
        modifier = Modifier.padding(start = 12.dp, top = 22.dp, bottom = 8.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val groups = SettingsGroup.entries
        groups.forEachIndexed { index, group ->
            val isSelected = group == selected
            SettingsGroupRow(
                position = cardPositionOf(index, groups.size),
                icon = group.icon,
                title = stringResource(group.titleRes),
                subtitle = groupSummary(group),
                containerColor = if (isSelected) c.primaryContainer else c.surfaceContainerHigh,
                borderColor = if (isSelected) c.primary else null,
                onClick = { onOpenGroup(group) },
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    // Hero About Card (Part 8.1)
    GroupedCard(
        position = CardPosition.Single,
        containerColor = c.primaryContainer.copy(alpha = 0.42f),
        onClick = { onOpenGroup(SettingsGroup.DiagnosticsAbout) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GoogleExpressiveLoadingIndicator(size = 48.dp, contained = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "YooTube",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = c.onSurface,
                    )
                    RoundedBadgeTag(text = "v${BuildConfig.VERSION_NAME.substringBefore("-")}")
                }
                Text(
                    text = "MATERIAL 3 EXPRESSIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.primary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(c.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Private, expressive YouTube client with dynamic Material You theming, local playlists, and background playback.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
        )
    }
}

@Composable
private fun CountrySettingCard() {
    var pickCountry by remember { mutableStateOf(false) }
    Joined(1) { _, shape ->
        LinkSetting(
            "feed_country", shape, Icons.Rounded.Public,
            stringResource(R.string.country_setting_title), countrySummary(),
        ) { pickCountry = true }
    }
    Note(stringResource(R.string.country_setting_note))
    if (pickCountry) CountrySheet(
        selectedCode = CountryPreference.code,
        onPick = { code ->
            CountryPreference.set(code)
            pickCountry = false
        },
        onDismiss = { pickCountry = false },
    )
}

@Composable
private fun AudienceTargetingGuideCard() {
    val c = MaterialTheme.colorScheme
    var targetCode by rememberSaveable { mutableStateOf<String?>(null) }
    var targetLanguage by rememberSaveable { mutableStateOf("English") }
    var pickTargetCountry by remember { mutableStateOf(false) }
    val languages = remember {
        listOf("English", "Hindi", "Urdu", "Arabic", "Spanish", "French", "Portuguese", "Russian", "Indonesian", "Turkish", "Vietnamese", "Japanese", "Korean", "German")
    }
    val resolvedCountry = targetCode?.let { CountryPreference.displayName(it, AppLanguage.locale) } ?: "Global"
    val postingWindow = remember(targetCode) {
        when (targetCode?.uppercase()) {
            "IN", "PK", "BD", "LK" -> "6:00 PM – 10:00 PM local time (IST/PKT/BST)"
            "US", "CA" -> "3:00 PM – 8:00 PM local time (ET/PT)"
            "GB", "DE", "FR", "ES", "IT", "NL" -> "4:00 PM – 9:00 PM local time (GMT/CET)"
            "AE", "SA", "EG" -> "6:00 PM – 11:00 PM local time (GST/AST/EET)"
            "JP", "KR" -> "6:00 PM – 10:00 PM local time (JST/KST)"
            "BR", "MX" -> "5:00 PM – 10:00 PM local time"
            else -> "5:00 PM – 9:00 PM in your audience's primary time zone"
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(SettingsCardCorner))
            .background(c.surfaceContainerLow)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.surfaceContainer)
                .pressable { pickTargetCountry = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Public, null, tint = c.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Target country", color = c.onSurfaceVariant, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                Text(resolvedCountry, color = c.onSurface, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            languages.forEach { lang ->
                val selectedLang = lang == targetLanguage
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selectedLang) c.onSurface else c.surfaceContainerHigh)
                        .pressable { targetLanguage = lang }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        lang,
                        color = if (selectedLang) c.surface else c.onSurface,
                        fontSize = 12.sp,
                        fontWeight = if (selectedLang) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tips for $resolvedCountry ($targetLanguage)", color = c.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text("• Title & hook: Write the main hook naturally in $targetLanguage and place the primary search phrase in the first 50 characters.", color = c.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp)
            Text("• Description: Summarize key topics in $targetLanguage using terms viewers in $resolvedCountry actually search for.", color = c.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp)
            Text("• Captions & audio: Upload accurate $targetLanguage subtitles and set video language in YouTube Studio.", color = c.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp)
            Text("• Publishing window: $postingWindow.", color = c.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
        Text(
            "Note: Changing the browsing country above only customizes your discovery feed inside YooTube. It does not change your Google account country or guarantee where YouTube distributes your videos.",
            color = c.onSurfaceVariant.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
        )
    }

    if (pickTargetCountry) CountrySheet(
        selectedCode = targetCode,
        onPick = { code ->
            targetCode = code
            pickTargetCountry = false
        },
        onDismiss = { pickTargetCountry = false },
    )
}

@Composable
private fun GroupRow(
    icon: ImageVector,
    title: String,
    line: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .semantics { role = Role.Button; selected = isSelected }
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(SettingsCardCorner))
            .background(if (isSelected) c.primaryContainer else c.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconSquare(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (isSelected) c.onPrimaryContainer else c.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!line.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    line,
                    color = if (isSelected) c.onPrimaryContainer.copy(alpha = 0.8f) else c.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            Icons.Rounded.ChevronRight,
            null,
            tint = if (isSelected) c.onPrimaryContainer.copy(alpha = 0.75f) else c.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DonateCard(player: PlayerState) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressable(pressedScale = 0.985f) {
                context.openOrSay(Intent(Intent.ACTION_VIEW, Uri.parse(DonateUrl))) { player.actionMessage = it }
            }
            .clip(RoundedCornerShape(OuterCorner))
            .background(c.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CookieShape).background(c.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Favorite, null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.settings_donate_title),
                color = c.onPrimaryContainer, fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.settings_donate_line),
                color = c.onPrimaryContainer.copy(alpha = 0.78f), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Rounded.ChevronRight, null, tint = c.onPrimaryContainer.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ContactCard(player: PlayerState) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressable(pressedScale = 0.985f) {
                context.openOrSay(
                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DeveloperEmail")).putExtra(Intent.EXTRA_SUBJECT, "YooTube"),
                ) { player.actionMessage = it }
            }
            .clip(RoundedCornerShape(OuterCorner))
            .background(c.tertiaryContainer)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CookieShape).background(c.tertiary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Email, null, tint = c.onTertiary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.settings_contact_title),
                color = c.onTertiaryContainer, fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.settings_contact_line),
                color = c.onTertiaryContainer.copy(alpha = 0.78f), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Rounded.Send, null, tint = c.onTertiaryContainer.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun AccountCard(onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val profile = Account.profile
    GroupedCard(
        position = CardPosition.Single,
        modifier = Modifier.padding(top = 14.dp),
        containerColor = c.primaryContainer.copy(alpha = 0.55f),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (profile != null) {
                ChannelAvatar(profile.avatar, profile.name, size = 54)
            } else {
                CircularIconWell(
                    icon = Icons.Rounded.Person,
                    size = 54.dp,
                    iconSize = 26.dp,
                    containerColor = c.primary,
                    contentColor = c.onPrimary,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    profile?.name ?: stringResource(R.string.ui_sign_in),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (profile != null) {
                        profile.handle ?: stringResource(R.string.settings_full_sync)
                    } else {
                        stringResource(R.string.ui_account_pitch_title)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(c.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ChevronRight, null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun QuickToggles(player: PlayerState) {
    val context = LocalContext.current
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QuickToggle(Icons.Rounded.Headphones, stringResource(R.string.bar_audio_only), AudioOnly.enabled, Modifier.weight(1f)) {
                player.setAudioOnly(!AudioOnly.enabled)
            }
            QuickToggle(Icons.Rounded.FastForward, stringResource(R.string.settings_sponsorblock), SponsorBlock.enabled, Modifier.weight(1f)) {
                SponsorBlock.updateEnabled(!SponsorBlock.enabled)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QuickToggle(Icons.Rounded.SlowMotionVideo, stringResource(R.string.ui_shorts), ShortsSetting.enabled, Modifier.weight(1f)) {
                ShortsSetting.set(context, !ShortsSetting.enabled)
            }
            QuickToggle(Icons.Rounded.Speed, stringResource(R.string.settings_speed_keep), PlaybackSpeed.remember, Modifier.weight(1f)) {
                player.toggleRememberSpeed()
            }
        }
    }
}

@Composable
private fun QuickToggle(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val settings = LocalAppThemeSettings.current
    val corner = if (settings.oneUiScale) 28.dp else 24.dp
    val shape = RoundedCornerShape(corner)
    val background by animateColorAsState(if (on) c.primaryContainer else c.surfaceContainerHigh, tween(220), label = "quickBg")
    val content by animateColorAsState(if (on) c.onPrimaryContainer else c.onSurface, tween(220), label = "quickFg")
    Row(
        modifier
            .clip(shape)
            .pressable(pressedScale = 0.96f, onClick = onClick)
            .then(if (settings.cardBorders) Modifier.border(1.dp, c.outlineVariant.copy(alpha = 0.65f), shape) else Modifier)
            .drawBehind { drawRect(background) }
            .heightIn(min = 66.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularIconWell(
            icon = icon,
            size = 38.dp,
            iconSize = 19.dp,
            containerColor = if (on) c.primary else c.surfaceContainerHighest,
            contentColor = if (on) c.onPrimary else c.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = content, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(if (on) R.string.settings_on else R.string.settings_off),
                color = if (on) c.onPrimaryContainer.copy(alpha = 0.78f) else c.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 9.dp),
    )
}

@Composable
private fun Joined(count: Int, item: @Composable (index: Int, shape: Shape) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (i in 0 until count) item(i, joinedShape(i, count))
    }
}

@Composable
private fun joinedShape(index: Int, count: Int): Shape =
    rememberGroupedCardShape(cardPositionOf(index, count))

@Composable
private fun CategoryTiles(pages: List<SettingsPage>, selected: SettingsPage?, onOpen: (SettingsPage) -> Unit) {
    Joined(pages.size) { i, shape ->
        val page = pages[i]
        Tile(page.icon, stringResource(page.titleRes), summaryOf(page), shape, selected = page == selected) { onOpen(page) }
    }
}

@Composable
private fun Tile(
    icon: ImageVector,
    title: AnnotatedString,
    line: AnnotatedString?,
    shape: Shape,
    crumb: String? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val settings = LocalAppThemeSettings.current
    val lit by animateFloatAsState(if (selected) 1f else 0f, tween(260), label = "tileLit")
    val background = lerp(c.surfaceContainerHigh, c.primaryContainer, lit)
    val content = lerp(LocalContentColor.current, c.onPrimaryContainer, lit)
    val muted = lerp(c.onSurfaceVariant, c.onPrimaryContainer.copy(alpha = 0.8f), lit)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .then(
                when {
                    selected -> Modifier.border(1.5.dp, c.primary, shape)
                    settings.cardBorders -> Modifier.border(1.dp, c.outlineVariant.copy(alpha = 0.65f), shape)
                    else -> Modifier
                },
            )
            .drawBehind { drawRect(background) }
            .heightIn(min = 74.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconSquare(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (crumb != null) {
                Text(crumb, color = c.primary, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
            }
            Text(title, color = content, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (line != null) {
                Spacer(Modifier.height(3.dp))
                Text(line, color = muted, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(c.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.ChevronRight, null, tint = muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Tile(icon: ImageVector, title: String, line: String?, shape: Shape, selected: Boolean = false, onClick: () -> Unit) =
    Tile(icon, AnnotatedString(title), line?.let(::AnnotatedString), shape, null, selected, onClick)

@Composable
private fun IconSquare(icon: ImageVector) {
    CircularIconWell(
        icon = icon,
        size = 42.dp,
        iconSize = 20.dp,
    )
}

internal fun android.content.Context.openOrSay(intent: Intent, onMessage: (String) -> Unit) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: android.content.ActivityNotFoundException) {
        onMessage(str(R.string.settings_no_app))
    }
}

@Composable
private fun summaryOf(page: SettingsPage): String = when (page) {
    SettingsPage.Playback -> listOfNotNull(

        if (LocalWindowLayout.current.tv) null
        else stringResource(if (PlayerControls.inBar) R.string.ui_player_controls_pill else R.string.ui_player_controls_on_video),
        if (PlaybackSpeed.remember) stringResource(R.string.settings_speed_kept_summary, PlaybackSpeed.label(PlaybackSpeed.saved))
        else stringResource(R.string.settings_speed_per_video),
        if (SeekStep.seconds != 10) stringResource(R.string.settings_seek_step_summary, SeekStep.seconds.toString()) else null,
        if (FullscreenAspectSetting.mode != FullscreenAspect.Fit && !LocalWindowLayout.current.tv) {
            stringResource(fullscreenAspectLabelRes(FullscreenAspectSetting.mode))
        } else null,
        if (AudioOnly.enabled) stringResource(R.string.bar_audio_only) else null,
    ).joinDots()
    SettingsPage.Downloads -> listOfNotNull(
        Downloads.usedBytes.takeIf { it > 0 }?.let { stringResource(R.string.dl_summary_used, bytesLabel(it)) } ?: stringResource(R.string.dl_summary_none),
        if (Downloads.autoQueue) stringResource(R.string.dl_summary_queue) else null,
    ).joinDots()
    SettingsPage.Captions -> listOfNotNull(
        captionShowLabel(CaptionSettings.show),
        stringResource(CaptionSettings.look.labelRes),
        if (AudioTrackPreference.mode == AudioTrackPreference.Mode.Custom) {
            AudioTrackPreference.preferredLanguage?.let { tag ->
                stringResource(R.string.settings_audio_language_title) + ": " + AudioTracks.displayLanguageName(tag)
            }
        } else null,
    ).joinDots()
    SettingsPage.SponsorBlock ->
        if (!SponsorBlock.enabled) stringResource(R.string.settings_off)
        else stringResource(
            R.string.settings_sb_summary,
            SponsorBlock.Category.entries.count { SponsorBlock.actionFor(it) == SponsorBlock.Action.Auto }.toString(),
            SponsorBlock.Category.entries.count { SponsorBlock.actionFor(it) == SponsorBlock.Action.Button }.toString(),
        )
    SettingsPage.Shorts -> stringResource(if (ShortsSetting.enabled) R.string.ui_shorts_on_line else R.string.settings_off)
    SettingsPage.YourFeed -> listOfNotNull(
        countrySummary(),
        if (FeedFilters.mutedChannels.isNotEmpty()) stringResource(R.string.settings_blocked_count, FeedFilters.mutedChannels.size.toString()) else null,
        if (FeedFilters.hideAi) stringResource(R.string.settings_ai_hidden) else null,
        if (FeedFilters.hideWatched) stringResource(R.string.feed_hide_watched) else null,
    ).joinDots().ifBlank { stringResource(R.string.settings_off) }
    SettingsPage.Focus -> when {
        FocusMode.on -> stringResource(R.string.settings_focus_summary_on)
        FocusMode.scheduled -> stringResource(R.string.settings_focus_summary_hours, FocusMode.label(FocusMode.startMinute), FocusMode.label(FocusMode.endMinute))
        else -> stringResource(R.string.settings_off)
    }
    SettingsPage.Appearance -> listOfNotNull(
        themeName(),
        modeLabel(ThemeSettings.mode),
        if (ThemeSettings.amoled && ThemeSettings.mode != "light") "AMOLED" else null,
        if (Ambient.on) stringResource(R.string.settings_ambient_title) else null,
        if (AppIcon.selected != AppIcon.Choice.Red) stringResource(AppIcon.selected.labelRes) else null,
    ).joinDots()
    SettingsPage.Language -> AppLanguage.choices.firstOrNull { it.tag == AppLanguage.pickedChoice }?.name ?: phoneLanguageLabel()
    SettingsPage.Notifications -> Bells.on.size.let { n ->
        if (n == 0) stringResource(R.string.settings_bells_none) else pluralStringResource(R.plurals.settings_bells_count, n, n.toString())
    }
    SettingsPage.About -> listOfNotNull(
        stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
        AppUpdate.available?.let { stringResource(R.string.settings_update_available, it.version) },
        if (CrashLog.unshared) stringResource(R.string.settings_crash_tile) else null,
    ).joinDots()
    SettingsPage.Account -> Account.profile?.let { p -> listOfNotNull(p.name, p.handle).joinDots() } ?: stringResource(R.string.ui_account_pitch_title)
}

@Composable
private fun groupSummary(group: SettingsGroup): String {
    if (group == SettingsGroup.DiscoveryCountry) return countrySummary()
    return group.pages.map { summaryOf(it) }.filter { it.isNotBlank() }.distinct().joinDots()
}

@Composable
private fun captionShowLabel(show: CaptionSettings.Show): String = when (show) {
    CaptionSettings.Show.Never -> stringResource(R.string.captions_show_never)
    CaptionSettings.Show.Always -> stringResource(R.string.captions_show_always)
    CaptionSettings.Show.Foreign -> stringResource(R.string.captions_show_foreign, CaptionNames.language(CaptionSettings.appLanguage))
}

@Composable
private fun themeName(): String {
    val settings = LocalAppThemeSettings.current
    if (settings.dynamicColor && settings.wallpaperAvailable) {
        return "${stringResource(R.string.ui_theme_wallpaper)} (${settings.dynamicPaletteStyle.label})"
    }
    return settings.paletteStyle.label
}

@Composable
private fun modeLabel(mode: String): String = when (mode) {
    "light" -> stringResource(R.string.ui_mode_light)
    "dark" -> stringResource(R.string.ui_mode_dark)
    else -> stringResource(R.string.ui_mode_system)
}

@Composable
private fun phoneLanguageLabel(): String {
    val phone = AppLanguage.phoneLocale
    val name = AppLanguage.choices.firstOrNull { java.util.Locale.forLanguageTag(it.tag).language == phone.language }?.name
        ?: phone.getDisplayLanguage(phone).replaceFirstChar { it.titlecase(phone) }
    return stringResource(R.string.language_phone_named, name)
}

@Composable
private fun updateStatus(): String = when {
    AppUpdate.available != null -> stringResource(R.string.settings_update_available, AppUpdate.available!!.version)
    AppUpdate.checking -> stringResource(R.string.settings_checking)
    AppUpdate.lastError != null -> "Check failed (${AppUpdate.lastError}) · Tap to retry"
    AppUpdate.latestVersion != null -> "${stringResource(R.string.settings_up_to_date)} (latest: v${AppUpdate.latestVersion})"
    AppUpdate.checkedOnce -> "${stringResource(R.string.settings_up_to_date)} · Tap to recheck"
    else -> "Tap to check GitHub releases"
}

private class Entry(
    val page: SettingsPage?,
    val key: String?,
    val title: String,
    val words: List<String>,
    val group: SettingsGroup? = null,
)

private class Hit(
    val page: SettingsPage?,
    val key: String?,
    val title: String,
    val line: String?,
    val group: SettingsGroup? = null,
)

private fun entries(): List<Entry> = buildList {
    SettingsPage.entries.forEach { add(Entry(it, null, str(it.titleRes), emptyList())) }
    SettingsGroup.entries.forEach { add(Entry(null, null, str(it.titleRes), emptyList(), it)) }
    val pb = SettingsPage.Playback
    add(Entry(pb, "controls", str(R.string.ui_player_controls), listOf(str(R.string.ui_player_controls_pill), str(R.string.ui_player_controls_on_video))))
    add(Entry(pb, "speed", str(R.string.settings_speed_remember_title), listOf(str(R.string.settings_speed_keep), str(R.string.bar_speed_remember))))
    add(Entry(pb, "seek", str(R.string.settings_seek_step_title), listOf(str(R.string.settings_seek_step_line)) + SeekStep.choices.map { str(R.string.settings_seconds_short, it.toString()) }))
    add(Entry(pb, "chapters", str(R.string.settings_chapters_open_title), listOf(str(R.string.settings_chapters_open_line), str(R.string.bar_chapters))))
    add(Entry(pb, "pip", str(R.string.settings_auto_pip_title), listOf(str(R.string.settings_auto_pip_line))))
    add(Entry(pb, "quality", str(R.string.settings_quality_title), listOf(str(R.string.settings_quality_line), str(R.string.player_quality_auto), "1080p", "720p", "480p")))
    add(Entry(pb, "music", str(R.string.settings_music_normal_title), listOf(str(R.string.settings_music_normal_line))))
    add(Entry(pb, "aspect", str(R.string.settings_aspect_title), listOf(str(R.string.settings_aspect_line), str(R.string.settings_aspect_fit), str(R.string.settings_aspect_zoom), str(R.string.settings_aspect_fill))))
    add(Entry(pb, "swipe_brightness", str(R.string.settings_swipe_brightness_title), listOf(str(R.string.settings_swipe_brightness_line), str(R.string.settings_swipe_words))))
    add(Entry(pb, "swipe_volume", str(R.string.settings_swipe_volume_title), listOf(str(R.string.settings_swipe_volume_line), str(R.string.settings_swipe_words))))
    add(Entry(pb, "pinch_zoom", str(R.string.settings_pinch_zoom_title), listOf(str(R.string.settings_pinch_zoom_line))))
    add(Entry(pb, "audio", str(R.string.bar_audio_only), listOf(str(R.string.settings_audio_only_line))))
    add(Entry(pb, "background", str(R.string.settings_background_play_title), listOf(str(R.string.settings_background_play_on), str(R.string.settings_background_play_off))))
    add(Entry(pb, "live", str(R.string.settings_live_title), listOf(str(R.string.settings_live_line), str(R.string.settings_live_words))))
    add(Entry(pb, "live_streams", str(R.string.live_setting), listOf(str(R.string.live_setting_on), str(R.string.live_setting_off), str(R.string.live_chat))))
    val dl = SettingsPage.Downloads
    add(Entry(dl, "dl_manage", str(R.string.dl_set_manage), listOf(str(R.string.dl_title))))
    add(Entry(dl, "dl_queue", str(R.string.dl_set_queue), listOf(str(R.string.dl_set_queue_line))))
    add(Entry(dl, "dl_wl", str(R.string.dl_set_wl, Downloads.WatchLaterCount.toString()), listOf(str(R.string.ui_watch_later))))
    add(Entry(dl, "dl_delete", str(R.string.dl_set_delete), listOf(str(R.string.dl_set_delete_line))))
    add(Entry(dl, "dl_network", str(R.string.dl_set_network), listOf(str(R.string.dl_wifi_only), str(R.string.dl_any_network), "Wi-Fi")))
    add(Entry(dl, "dl_space", str(R.string.dl_set_space), listOf(str(R.string.dl_set_space_line), "GB")))
    add(Entry(dl, "dl_quality", str(R.string.dl_set_quality), listOf("1080p", "720p", "480p", str(R.string.dl_audio_only))))
    val cc = SettingsPage.Captions
    add(Entry(cc, "show", str(R.string.captions_show), listOf(str(R.string.captions_show_never), str(R.string.captions_show_always))))
    add(Entry(cc, "look", str(R.string.captions_look), CaptionSettings.Look.entries.map { str(it.labelRes) }))
    add(Entry(cc, "size", str(R.string.captions_size), CaptionSettings.sizes.map { str(it.second) }))
    add(Entry(cc, "word_by_word", str(R.string.captions_word_by_word_title), listOf(str(R.string.captions_word_by_word_line))))
    add(Entry(cc, "kept", str(R.string.captions_kept_languages), emptyList()))
    add(Entry(cc, "audio_track", str(R.string.settings_audio_track_title), listOfNotNull(str(R.string.settings_audio_track_original), str(R.string.settings_audio_track_custom), str(R.string.settings_audio_language_title), AudioTrackPreference.preferredLanguage?.let { AudioTracks.displayLanguageName(it) }, str(R.string.settings_audio_track_words))))
    add(Entry(cc, "audio_auto_dub", str(R.string.settings_audio_auto_dub_title), listOf(str(R.string.settings_audio_auto_dub_on), str(R.string.settings_audio_auto_dub_off), str(R.string.settings_audio_track_words))))
    val sb = SettingsPage.SponsorBlock
    add(Entry(sb, "sb", str(R.string.settings_sponsorblock), listOf(str(R.string.ui_sponsorblock_line))))
    SponsorBlock.Category.entries.forEach { add(Entry(sb, "sb_${it.key}", it.label, listOf(str(it.shortRes)))) }
    add(Entry(SettingsPage.Shorts, "shorts", str(R.string.ui_shorts), listOf(str(R.string.ui_shorts_on_line))))
    val fc = SettingsPage.Focus
    add(Entry(fc, "focus_now", str(R.string.settings_focus_now), listOf(str(R.string.settings_focus_now_line))))
    add(Entry(fc, "focus_schedule", str(R.string.settings_focus_schedule), listOf(str(R.string.settings_focus_schedule_line))))
    add(Entry(fc, "focus_from", str(R.string.settings_focus_from), listOf(FocusMode.label(FocusMode.startMinute))))
    add(Entry(fc, "focus_to", str(R.string.settings_focus_to), listOf(FocusMode.label(FocusMode.endMinute))))
    val yf = SettingsPage.YourFeed

    add(Entry(null, "feed_country", str(R.string.country_setting_title), listOf(
        str(R.string.country_automatic), str(R.string.country_automatic_line), str(R.string.country_setting_note),
        str(R.string.country_words), CountryPreference.code?.let { it + " " + CountryPreference.displayName(it, AppLanguage.locale) }.orEmpty(),
        str(R.string.settings_group_discovery_country), str(R.string.home_mode_explore),
    ), group = SettingsGroup.DiscoveryCountry))
    add(Entry(yf, "feed_audience", str(R.string.country_audience_title), listOf(
        str(R.string.country_audience_disclaimer), str(R.string.country_audience_tip_1), str(R.string.country_audience_tip_2),
        str(R.string.country_audience_tip_3), str(R.string.country_audience_tip_4),
    )))
    add(Entry(yf, "feed_watched", str(R.string.feed_hide_watched), listOf(str(R.string.feed_hide_watched_line))))
    add(Entry(yf, "feed_ai", str(R.string.settings_ai_title), listOf(str(R.string.settings_ai_line))))
    add(Entry(yf, "feed_blocked", str(R.string.feed_muted_channels), FeedFilters.mutedChannels.map { it.name }))
    val ap = SettingsPage.Appearance
    add(Entry(ap, "mode", str(R.string.settings_mode), listOf(str(R.string.ui_mode_system), str(R.string.ui_mode_light), str(R.string.ui_mode_dark))))
    add(Entry(ap, "amoled", str(R.string.settings_amoled_title), listOf(str(R.string.settings_amoled_line), "AMOLED", "OLED")))
    add(Entry(ap, "ambient", str(R.string.settings_ambient_title), listOf(str(R.string.settings_ambient_line))))
    add(Entry(ap, "theme", str(R.string.settings_theme), listOf(str(R.string.ui_theme_wallpaper)) + BRAND_THEMES.map { it.name }))
    add(Entry(ap, "icon", str(R.string.settings_icon_title), AppIcon.Choice.entries.map { str(it.labelRes) } + str(R.string.settings_icon_note)))
    add(Entry(SettingsPage.Language, "lang", str(R.string.language_title), AppLanguage.choices.map { it.name } + str(R.string.language_phone)))
    add(Entry(SettingsPage.About, "auto_update", str(R.string.settings_auto_update), listOf(str(R.string.settings_auto_update_line))))
    val nt = SettingsPage.Notifications
    add(Entry(nt, "system", str(R.string.settings_system_notifications), listOf(str(R.string.settings_system_notifications_line))))
    Bells.on.values.forEach { ch -> ch.name?.let { add(Entry(nt, "bell_${ch.id}", it, listOf(str(R.string.settings_bell_line)))) } }
    add(Entry(SettingsPage.Account, "account", str(if (Account.signedIn) R.string.ui_sign_out else R.string.ui_sign_in), listOfNotNull(Account.profile?.name, "Google")))
    val ab = SettingsPage.About
    add(Entry(ab, "version", str(R.string.settings_version, BuildConfig.VERSION_NAME), listOf(str(R.string.settings_checking))))
    add(Entry(ab, "crash", str(R.string.settings_crash_title), listOf(str(R.string.settings_crash_none), str(R.string.settings_crash_saved))))
    add(Entry(ab, "links", str(R.string.settings_open_links_title), listOf(str(R.string.settings_open_links_line))))
    add(Entry(ab, "source", str(R.string.settings_source), listOf(str(R.string.settings_source_line), "GitHub")))
}

private fun fold(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

private val PhoneOnlyRows = setOf("controls", "chapters", "pip", "zoom", "swipe_brightness", "swipe_volume", "live", "links")

private fun hits(query: String, tv: Boolean = false): List<Hit> {
    val q = fold(query.trim())
    if (q.isEmpty()) return emptyList()
    return entries().filterNot { tv && it.key in PhoneOnlyRows }.mapNotNull { e ->
        when {
            fold(e.title).contains(q) -> Hit(e.page, e.key, e.title, null, e.group)
            else -> e.words.firstOrNull { fold(it).contains(q) }?.let { Hit(e.page, e.key, e.title, it, e.group) }
        }
    }.let { found ->

        found.filterNot { hit -> hit.key == null && hit.group == null && found.any { it.key != null && it.page == hit.page && it.group == hit.group && it.title == hit.title } }
    }.take(24)
}

@Composable
private fun Results(query: String, onPick: (Hit) -> Unit) {
    val c = MaterialTheme.colorScheme
    val found = hits(query, tv = LocalWindowLayout.current.tv)
    if (found.isEmpty()) {
        Text(
            stringResource(R.string.settings_no_results, query.trim()),
            color = c.onSurfaceVariant, fontSize = 14.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 12.dp),
        )
        return
    }
    val mark = SpanStyle(background = c.primaryContainer, color = c.onPrimaryContainer)
    val settingsTitle = stringResource(R.string.settings_title)
    Spacer(Modifier.height(16.dp))
    Joined(found.size) { i, shape ->
        val hit = found[i]
        val targetPage = hit.page
        val targetGroup = hit.group
        val icon = targetPage?.icon ?: targetGroup?.icon ?: Icons.Rounded.Search
        val crumb = when {
            hit.key == null -> settingsTitle
            targetPage != null -> stringResource(targetPage.titleRes)
            targetGroup != null -> stringResource(targetGroup.titleRes)
            else -> settingsTitle
        }
        Tile(
            icon,
            marked(hit.title, query, mark),
            hit.line?.let { marked(it, query, mark) },
            shape,
            crumb = crumb,
        ) { onPick(hit) }
    }
}

private fun marked(text: String, query: String, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    append(text)
    val folded = fold(text)
    val q = fold(query.trim())
    if (q.isEmpty() || folded.length != text.length) return@buildAnnotatedString
    var from = 0
    while (true) {
        val at = folded.indexOf(q, from)
        if (at < 0) break
        addStyle(style, at, at + q.length)
        from = at + q.length
    }
}

private class Find(var key: String?, private val reduced: Boolean = false) {
    val rows = HashMap<String, LayoutCoordinates>()
    var content: LayoutCoordinates? = null
    var scroll: ScrollState? = null
    var topPx = 0f
    var lit by mutableStateOf<String?>(null)

    suspend fun reach() {
        val key = key ?: return

        lit = null

        if (!reduced) delay(380)
        val row = rows[key]?.takeIf { it.isAttached } ?: return
        val page = content?.takeIf { it.isAttached } ?: return
        val y = page.localPositionOf(row, Offset.Zero).y
        val target = (y - topPx).toInt().coerceAtLeast(0)
        if (reduced) scroll?.scrollTo(target) else scroll?.animateScrollTo(target, tween(420, easing = SettingsEase))
        lit = key
    }
}

private val LocalFind = staticCompositionLocalOf<Find?> { null }

@Composable
private fun SettingBox(key: String?, shape: Shape, modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    val settings = LocalAppThemeSettings.current
    val find = LocalFind.current
    val glow = remember { Animatable(0f) }
    if (key != null && find != null) {
        LaunchedEffect(find.lit) {
            if (find.lit == key) {
                glow.animateTo(1f, tween(260))
                glow.animateTo(0f, tween(900, delayMillis = 700))
            }
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .onGloballyPositioned { if (key != null) find?.rows?.put(key, it) }
            .clip(shape)
            .then(if (settings.cardBorders) Modifier.border(1.dp, c.outlineVariant.copy(alpha = 0.65f), shape) else Modifier)
            .drawBehind { drawRect(lerp(c.surfaceContainerHigh, c.primaryContainer, glow.value)) }
            .padding(horizontal = padding, vertical = 14.dp),
        content = content,
    )
}

@Composable
private fun SwitchSetting(
    key: String,
    shape: Shape,
    title: String,
    line: String,
    checked: Boolean,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val rtl = rememberRtlLanguage()
    val toggle = @Composable {
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            ExpressiveSwitch(checked = checked, onCheckedChange = onChange, enabled = enabled)
        }
    }
    SettingBox(key, shape, Modifier.pressable(enabled = enabled, pressedScale = 0.98f) { onChange(!checked) }) {
        Row(Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f }, verticalAlignment = Alignment.CenterVertically) {
            if (rtl) {
                toggle()
                Spacer(Modifier.width(14.dp))
            }
            if (icon != null) {
                IconSquare(icon)
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(line, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
            if (!rtl) {
                Spacer(Modifier.width(12.dp))
                toggle()
            }
        }
    }
}

@Composable
private fun <T> ChipsSetting(
    key: String,
    shape: Shape,
    title: String,
    line: String?,
    options: List<Pair<T, String>>,
    selected: T,
    icon: ImageVector? = null,
    onPick: (T) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    SettingBox(key, shape) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                IconSquare(icon)
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                if (line != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Chips(options, selected, onPick = onPick)
    }
}

@Composable
private fun <T> Chips(options: List<Pair<T, String>>, selected: T, enabled: Boolean = true, onPick: (T) -> Unit) {
    val c = MaterialTheme.colorScheme
    if (options.size in 2..4 && enabled) {
        ExpressiveSegmentedControl(
            options = options.map { it.first },
            selected = selected,
            onSelect = onPick,
            label = { v -> options.firstOrNull { it.first == v }?.second.orEmpty() },
        )
    } else {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, label) ->
                val on = value == selected
                Box(
                    Modifier
                        .clip(CircleShape)
                        .pressable(enabled = enabled) { onPick(value) }
                        .background(if (on) c.primaryContainer else c.surfaceContainerLowest.copy(alpha = 0.7f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        label,
                        color = if (on) c.onPrimaryContainer else c.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun LinkSetting(key: String, shape: Shape, icon: ImageVector, title: String, line: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    SettingBox(key, shape, Modifier.pressable(pressedScale = 0.98f, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconSquare(icon)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(line, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(c.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ChevronRight, null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp),
    )
}

@Composable
private fun PlaybackPage(player: PlayerState) {
    val pipSupported = LocalPictureInPicture.current?.supported != false

    val tv = LocalWindowLayout.current.tv
    val controls = when {
        tv -> listOf(1, 4)
        pipSupported -> listOf(0, 1, 2, 3, 4)
        else -> listOf(0, 1, 2, 4)
    }
    val picture = if (tv) listOf(0, 1, 3, 4, 5) else listOf(0, 1, 2, 3, 4, 5)
    Spacer(Modifier.height(14.dp))

    Joined(controls.size) { i, shape ->
        when (controls[i]) {
            0 -> ChipsSetting(
                "controls", shape,
                stringResource(R.string.ui_player_controls),
                stringResource(if (PlayerControls.inBar) R.string.ui_player_controls_in_bar_line else R.string.ui_player_controls_on_video_line),
                listOf(true to stringResource(R.string.ui_player_controls_pill), false to stringResource(R.string.ui_player_controls_on_video)),
                PlayerControls.inBar,
                icon = Icons.Rounded.Tune,
            ) { PlayerControls.set(it) }

            1 -> ChipsSetting(
                "seek", shape,
                stringResource(R.string.settings_seek_step_title),
                stringResource(R.string.settings_seek_step_line),
                SeekStep.choices.map { it to stringResource(R.string.settings_seconds_short, it.toString()) },
                SeekStep.seconds,
                icon = seekIcon(forward = true),
            ) { SeekStep.set(it) }
            2 -> SwitchSetting(
                "chapters", shape,
                stringResource(R.string.settings_chapters_open_title),
                stringResource(R.string.settings_chapters_open_line),
                ChaptersStayOpen.on,
                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            ) { ChaptersStayOpen.set(it) }
            3 -> SwitchSetting(
                "pip", shape,
                stringResource(R.string.settings_auto_pip_title),
                stringResource(R.string.settings_auto_pip_line),
                AutoPip.on,
                icon = Icons.Rounded.PictureInPictureAlt,
            ) { AutoPip.set(it) }
            else -> SwitchSetting(
                "auto_next", shape,
                "Auto-play next video",
                "Automatically play the next queued or related video when one finishes",
                AutoNextVideo.on,
                icon = Icons.Rounded.FastForward,
            ) { AutoNextVideo.set(it) }
        }
    }
    Spacer(Modifier.height(14.dp))

    Joined(picture.size) { i, shape ->
        when (picture[i]) {
            0 -> SwitchSetting(
                "speed", shape,
                stringResource(R.string.settings_speed_remember_title),
                if (PlaybackSpeed.remember) stringResource(R.string.settings_speed_remember_on, PlaybackSpeed.label(PlaybackSpeed.saved))
                else stringResource(R.string.settings_speed_remember_off),
                PlaybackSpeed.remember,
                icon = Icons.Rounded.Speed,
            ) { if (it != PlaybackSpeed.remember) player.toggleRememberSpeed() }
            1 -> SwitchSetting(
                "music", shape,
                stringResource(R.string.settings_music_normal_title),
                stringResource(R.string.settings_music_normal_line),
                PlaybackSpeed.musicAtNormal,
                icon = Icons.Rounded.MusicNote,
            ) { PlaybackSpeed.chooseMusicAtNormal(it) }
            5 -> ChipsSetting(
                "hold_speed", shape,
                "Hold & lock speed",
                "Tap and hold the video to speed up; slide down slightly while holding to lock hands-free.",
                PlaybackSpeed.holdChoices.map { it to "${PlaybackSpeed.label(it)}×" },
                selected = PlaybackSpeed.hold,
                icon = Icons.Rounded.Lock,
            ) { PlaybackSpeed.chooseHold(it) }
            2 -> ChipsSetting(
                "aspect", shape,
                stringResource(R.string.settings_aspect_title),
                stringResource(R.string.settings_aspect_line),
                FullscreenAspect.entries.map { it to stringResource(fullscreenAspectLabelRes(it)) },
                selected = player.fullscreenAspect,
                icon = Icons.Rounded.ZoomOutMap,
            ) { player.setFullscreenAspectSetting(it) }
            3 -> SwitchSetting(
                "audio", shape,
                stringResource(R.string.bar_audio_only),
                stringResource(R.string.settings_audio_only_line),
                AudioOnly.enabled,
                icon = Icons.Rounded.Headphones,
            ) { player.setAudioOnly(it) }

            else -> SwitchSetting(
                "background", shape,
                stringResource(R.string.settings_background_play_title),
                stringResource(if (BackgroundPlay.on) R.string.settings_background_play_on else R.string.settings_background_play_off),
                BackgroundPlay.on,
                icon = Icons.Rounded.PlayCircle,
            ) { BackgroundPlay.set(it) }
        }
    }

    Spacer(Modifier.height(14.dp))
    var quality by remember { mutableStateOf(QualityPreference.height) }
    Joined(1) { _, shape ->
        ChipsSetting(
            "quality", shape,
            stringResource(R.string.settings_quality_title),
            stringResource(R.string.settings_quality_line),
            listOf(0, 1080, 720, 480).map { it to if (it == 0) stringResource(R.string.player_quality_auto) else "${it}p" },
            quality ?: 0,
            icon = Icons.Rounded.HighQuality,
        ) { h ->
            val picked = h.takeIf { it > 0 }
            quality = picked
            if (player.current != null) player.setQuality(picked) else QualityPreference.set(picked)
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.adaptive_stream_hint),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 20.dp),
    )

    if (!tv) {
        Spacer(Modifier.height(14.dp))
        Joined(3) { i, shape ->
            when (i) {
                0 -> SwitchSetting(
                    "swipe_brightness", shape,
                    stringResource(R.string.settings_swipe_brightness_title),
                    stringResource(R.string.settings_swipe_brightness_line),
                    FullscreenSwipes.brightness,
                    icon = Icons.Rounded.BrightnessMedium,
                ) { FullscreenSwipes.turnBrightness(it) }
                1 -> SwitchSetting(
                    "swipe_volume", shape,
                    stringResource(R.string.settings_swipe_volume_title),
                    stringResource(R.string.settings_swipe_volume_line),
                    FullscreenSwipes.volume,
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                ) { FullscreenSwipes.turnVolume(it) }
                else -> SwitchSetting(
                    "pinch_zoom", shape,
                    stringResource(R.string.settings_pinch_zoom_title),
                    stringResource(R.string.settings_pinch_zoom_line),
                    FullscreenAspectSetting.pinchOn,
                    icon = Icons.Rounded.ZoomOutMap,
                ) { FullscreenAspectSetting.setPinch(it) }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Joined(1) { _, shape ->
        SwitchSetting(
            "live_streams", shape,
            stringResource(R.string.live_setting),
            stringResource(if (LiveSetting.show) R.string.live_setting_on else R.string.live_setting_off),
            LiveSetting.show,
            icon = Icons.Rounded.LiveTv,
        ) { LiveSetting.set(it) }
    }
    Spacer(Modifier.height(14.dp))

    if (!tv) LiveActivitySetting(player)
}

@Composable
private fun DownloadsPage(onManage: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val ready = Downloads.entries.values.count { it.ready }
    Spacer(Modifier.height(14.dp))
    Joined(2) { i, shape ->
        if (i == 0) SettingBox("dl_storage", shape) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconSquare(Icons.Rounded.Storage)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.dl_used, bytesLabel(Downloads.usedBytes), stringResource(R.string.dl_gb, Downloads.limitGb.toString())),
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    )
                    if (Downloads.full) {
                        Spacer(Modifier.height(3.dp))
                        Text(stringResource(R.string.dl_waiting_room), color = c.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val share by animateFloatAsState((Downloads.usedBytes.toFloat() / Downloads.limitBytes).coerceIn(0f, 1f), tween(240), label = "dlShare")
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(c.surfaceContainerHighest)) {
                Box(Modifier.fillMaxWidth(share).height(8.dp).clip(CircleShape).background(c.primary))
            }
        } else LinkSetting(
            "dl_manage", shape, Icons.Rounded.DownloadDone, stringResource(R.string.dl_set_manage),
            if (ready > 0) pluralStringResource(R.plurals.dl_count, ready, ready.toString()) else stringResource(R.string.dl_summary_none),
            onClick = onManage,
        )
    }
    GroupLabel(stringResource(R.string.dl_set_automatic))
    Joined(3) { i, shape ->
        when (i) {
            0 -> SwitchSetting(
                "dl_queue", shape, stringResource(R.string.dl_set_queue), stringResource(R.string.dl_set_queue_line),
                Downloads.autoQueue, icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            ) { Downloads.chooseAutoQueue(it) }
            1 -> SwitchSetting(
                "dl_wl", shape, stringResource(R.string.dl_set_wl, Downloads.WatchLaterCount.toString()),
                stringResource(if (Account.signedIn) R.string.dl_set_wl_line else R.string.dl_set_wl_signed_out),
                Downloads.autoWatchLater && Account.signedIn, icon = Icons.Rounded.WatchLater, enabled = Account.signedIn,
            ) { Downloads.chooseAutoWatchLater(it) }
            else -> SwitchSetting(
                "dl_delete", shape, stringResource(R.string.dl_set_delete), stringResource(R.string.dl_set_delete_line),
                Downloads.deleteWatched, icon = Icons.Rounded.AutoDelete,
            ) { Downloads.chooseDeleteWatched(it) }
        }
    }
    GroupLabel(stringResource(R.string.dl_set_limits))
    Joined(3) { i, shape ->
        when (i) {
            0 -> ChipsSetting(
                "dl_network", shape, stringResource(R.string.dl_set_network), null,
                listOf(true to stringResource(R.string.dl_wifi_only), false to stringResource(R.string.dl_any_network)),
                Downloads.wifiOnly, icon = Icons.Rounded.Wifi,
            ) { Downloads.chooseWifiOnly(it) }
            1 -> ChipsSetting(
                "dl_space", shape, stringResource(R.string.dl_set_space), stringResource(R.string.dl_set_space_line),
                Downloads.limitChoices.map { it to stringResource(R.string.dl_gb, it.toString()) },
                Downloads.limitGb, icon = Icons.Rounded.Storage,
            ) { Downloads.chooseLimitGb(it) }
            else -> ChipsSetting(
                "dl_quality", shape, stringResource(R.string.dl_set_quality), null,
                Downloads.heightChoices.map { it to if (it == 0) stringResource(R.string.dl_audio_only) else "${it}p" },
                Downloads.autoHeight, icon = Icons.Rounded.HighQuality,
            ) { Downloads.chooseAutoHeight(it) }
        }
    }
    Note(stringResource(R.string.dl_note))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DubLanguageSheet(selectedTag: String?, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val appLocale = AppLanguage.locale
    var query by remember { mutableStateOf("") }
    val all = remember(appLocale) {
        AudioTracks.selectableLanguages
            .map { tag ->
                val display = AudioTracks.displayLanguageName(tag, appLocale)
                val native = AudioTracks.nativeLanguageName(tag)
                Triple(tag, display, native.takeUnless { it.equals(display, ignoreCase = true) })
            }
            .sortedBy { it.second.lowercase(appLocale) }
    }
    val filtered = remember(all, query) {
        val q = fold(query.trim())
        if (q.isEmpty()) all
        else all.filter { (tag, display, native) ->
            fold(display).contains(q) || (native != null && fold(native).contains(q)) || fold(tag).contains(q)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {

        val keyboard = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        val view = LocalView.current

        fun done() {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            view.postDelayed({ view.context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(view.windowToken, 0) }, 120)
        }

        val statusTop = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cap = if (maxHeight == androidx.compose.ui.unit.Dp.Infinity) 560.dp
            else minOf(560.dp, maxHeight - statusTop - 16.dp).coerceAtLeast(160.dp)
        Column(Modifier.fillMaxWidth().heightIn(max = cap)) {
            Text(
                stringResource(R.string.settings_audio_language_title),
                fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
            )

            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(c.surfaceContainerHigh)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.settings_audio_language_search), color = c.onSurfaceVariant, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        cursorBrush = SolidColor(c.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { done() }, onDone = { done() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.size(30.dp).pressable { query = "" }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.ui_clear), tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            stringResource(R.string.settings_no_results, query.trim()),
                            color = c.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 20.dp),
                        )
                    }
                } else {
                    items(filtered, key = { it.first }) { (tag, display, native) ->
                        val selected = tag.equals(selectedTag, ignoreCase = true)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .pressable(pressedScale = 0.98f) { onPick(tag) }
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) c.primaryContainer else c.primaryContainer.copy(alpha = 0f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    display,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = if (selected) c.onPrimaryContainer else c.onSurface,
                                )
                                if (native != null) {
                                    Text(
                                        native,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) c.onPrimaryContainer.copy(alpha = 0.78f) else c.onSurfaceVariant,
                                    )
                                }
                            }
                            Icon(
                                if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                if (selected) stringResource(R.string.ui_selected) else null,
                                tint = if (selected) c.onPrimaryContainer else c.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            Spacer(Modifier.height(12.dp))
        }
        }
    }
}

@Composable
private fun LiveActivitySetting(player: PlayerState) {
    val context = LocalContext.current

    val supported = remember { LiveControls.supported(context) }
    var allowed by remember { mutableStateOf(LiveControls.canPromote(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = LiveControls.canPromote(context)
        onPauseOrDispose { }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = LiveControls.canPromote(context)
        if (!allowed) {
            player.actionMessage = str(R.string.settings_live_allow_line)
            LiveControls.openSettings(context)
        }
    }
    val blocked = supported && LiveControls.on && !allowed
    Joined(if (blocked) 2 else 1) { i, shape ->
        if (i == 0) {
            SwitchSetting(
                "live", shape,
                stringResource(R.string.settings_live_title),
                stringResource(
                    when {
                        !supported -> R.string.settings_live_needs
                        LiveControls.on && LiveControls.refusedBySystem -> R.string.settings_live_refused
                        else -> R.string.settings_live_line
                    },
                ),
                LiveControls.on && supported,
                icon = Icons.Rounded.Sensors,
                enabled = supported,
            ) { on ->
                LiveControls.set(on)
                if (on && !LiveControls.canPromote(context)) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        player.actionMessage = str(R.string.settings_live_allow_line)
                        LiveControls.openSettings(context)
                    }
                }
            }
        } else {
            LinkSetting(
                "live_allow", shape, Icons.Rounded.Notifications,
                stringResource(R.string.settings_live_allow_title),
                stringResource(R.string.settings_live_allow_line),
            ) { LiveControls.openSettings(context) }
        }
    }
}

@Composable
private fun CaptionsPage(player: PlayerState) {
    val c = MaterialTheme.colorScheme
    val kept = CaptionTranslator.downloaded.filter { it != "en" }.sortedBy { CaptionNames.language(it) }
    val rows = if (kept.isEmpty()) 5 else 6
    Spacer(Modifier.height(14.dp))
    Joined(rows) { i, shape ->
        when (i) {
            0 -> SettingBox("preview", shape, padding = 8.dp) { CaptionPreview() }
            1 -> ChipsSetting(
                "show", shape, stringResource(R.string.captions_show), null,
                CaptionSettings.Show.entries.map { it to captionShowLabel(it) },
                CaptionSettings.show,
            ) { CaptionSettings.chooseShow(it) }
            2 -> ChipsSetting(
                "look", shape, stringResource(R.string.captions_look), null,
                CaptionSettings.Look.entries.map { it to stringResource(it.labelRes) },
                CaptionSettings.look,
            ) { CaptionSettings.chooseLook(it) }
            3 -> ChipsSetting(
                "size", shape, stringResource(R.string.captions_size), null,
                CaptionSettings.sizes.map { it.first to stringResource(it.second) },
                CaptionSettings.size,
            ) { CaptionSettings.chooseSize(it) }

            4 -> SwitchSetting(
                "word_by_word", shape,
                stringResource(R.string.captions_word_by_word_title),
                stringResource(R.string.captions_word_by_word_line),
                CaptionSettings.wordByWord,
                icon = Icons.Rounded.Subtitles,
            ) { CaptionSettings.chooseWordByWord(it) }
            else -> SettingBox("kept", shape) {
                Text(stringResource(R.string.captions_kept_languages), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    kept.forEach { lang ->
                        Row(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(c.surfaceContainerHighest).padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(CaptionNames.language(lang), color = c.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                            Box(Modifier.size(34.dp).pressable { CaptionTranslator.delete(lang) }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.captions_remove_language, CaptionNames.language(lang)), tint = c.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))

    var pickingDubLanguage by remember { mutableStateOf(false) }
    val audioMode = AudioTrackPreference.mode
    val chosenDubTag = AudioTrackPreference.preferredLanguage
    val chosenDubName = chosenDubTag?.let { AudioTracks.displayLanguageName(it) }
    val showDubLanguageRow = audioMode == AudioTrackPreference.Mode.Custom
    Joined(if (showDubLanguageRow) 3 else 2) { i, shape ->
        when {
            i == 0 -> ChipsSetting(
                "audio_track", shape,
                stringResource(R.string.settings_audio_track_title),
                when (audioMode) {
                    AudioTrackPreference.Mode.Original -> stringResource(R.string.settings_audio_track_original_line)
                    AudioTrackPreference.Mode.Custom ->
                        if (chosenDubName != null) stringResource(R.string.settings_audio_track_custom_line, chosenDubName)
                        else stringResource(R.string.settings_audio_track_custom_unset_line)
                },
                listOf(
                    AudioTrackPreference.Mode.Original to stringResource(R.string.settings_audio_track_original),
                    AudioTrackPreference.Mode.Custom to stringResource(R.string.settings_audio_track_custom),
                ),
                audioMode,
                icon = Icons.Rounded.RecordVoiceOver,
            ) { picked ->
                if (picked == AudioTrackPreference.Mode.Custom && AudioTrackPreference.preferredLanguage == null) {
                    AudioTrackPreference.chooseMode(picked)
                    pickingDubLanguage = true
                } else {
                    AudioTrackPreference.chooseMode(picked)
                    player.refreshAudioTrackForSetting()
                }
            }
            showDubLanguageRow && i == 1 -> LinkSetting(
                "audio_language", shape, Icons.Rounded.Translate,
                stringResource(R.string.settings_audio_language_title),
                chosenDubName ?: stringResource(R.string.settings_audio_language_pick),
            ) { pickingDubLanguage = true }
            else -> {
                val originalOnly = audioMode == AudioTrackPreference.Mode.Original
                SwitchSetting(
                    "audio_auto_dub", shape,
                    stringResource(R.string.settings_audio_auto_dub_title),
                    stringResource(
                        when {
                            originalOnly -> R.string.settings_audio_auto_dub_original_line
                            AudioTrackPreference.allowAutoDub -> R.string.settings_audio_auto_dub_on
                            else -> R.string.settings_audio_auto_dub_off
                        },
                    ),
                    AudioTrackPreference.allowAutoDub,
                    icon = Icons.Rounded.Mic,
                    enabled = !originalOnly,
                ) {
                    AudioTrackPreference.chooseAllowAutoDub(it)
                    player.refreshAudioTrackForSetting()
                }
            }
        }
    }
    if (pickingDubLanguage) {
        DubLanguageSheet(
            selectedTag = chosenDubTag,
            onPick = { tag ->
                AudioTrackPreference.choosePreferredLanguage(tag)
                player.refreshAudioTrackForSetting()
                pickingDubLanguage = false
            },
            onDismiss = {
                pickingDubLanguage = false
                if (AudioTrackPreference.mode == AudioTrackPreference.Mode.Custom && AudioTrackPreference.preferredLanguage == null) {
                    AudioTrackPreference.chooseMode(AudioTrackPreference.Mode.Original)
                }
            },
        )
    }
}

@Composable
private fun SponsorBlockPage() {
    val c = MaterialTheme.colorScheme
    Spacer(Modifier.height(14.dp))
    Joined(1) { _, shape ->
        SwitchSetting(
            "sb", shape, stringResource(R.string.settings_sponsorblock), stringResource(R.string.ui_sponsorblock_line),
            SponsorBlock.enabled, icon = Icons.Rounded.FastForward,
        ) { SponsorBlock.updateEnabled(it) }
    }
    Spacer(Modifier.height(12.dp))
    val categories = SponsorBlock.Category.entries

    Box(Modifier.graphicsLayer { alpha = if (SponsorBlock.enabled) 1f else 0.4f }) {
        Joined(categories.size) { i, shape ->
            val category = categories[i]
            SettingBox("sb_${category.key}", shape) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(category.color))
                    Spacer(Modifier.width(10.dp))
                    Text(category.label, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                }
                Spacer(Modifier.height(10.dp))
                Chips(
                    SponsorBlock.Action.entries.map { it to stringResource(it.labelRes) },
                    SponsorBlock.actionFor(category),
                    enabled = SponsorBlock.enabled,
                ) { SponsorBlock.setAction(category, it) }
            }
        }
    }
    Note(stringResource(R.string.ui_sponsorblock_credit))
}

@Composable
private fun ShortsPage() {
    val context = LocalContext.current
    Spacer(Modifier.height(14.dp))
    Joined(1) { _, shape ->
        SwitchSetting(
            "shorts", shape, stringResource(R.string.ui_shorts),
            stringResource(if (ShortsSetting.enabled) R.string.ui_shorts_on_line else R.string.ui_shorts_off_line),
            ShortsSetting.enabled, icon = Icons.Rounded.SlowMotionVideo,
        ) { ShortsSetting.set(context, it) }
    }
}

@Composable
private fun YourFeedPage(channels: List<ChannelRef> = emptyList()) {
    val c = MaterialTheme.colorScheme
    var pickSpoilerChannels by remember { mutableStateOf(false) }
    Spacer(Modifier.height(14.dp))
    Joined(2) { i, shape ->
        when (i) {
            0 -> SwitchSetting(
                "feed_personalize", shape,
                "Personalize feed from my activity",
                "Uses your likes, subscriptions, saved playlists, and watch history on this phone to tailor Home, Shorts, and More videos (even signed out).",
                PersonalFeed.enabled, icon = Icons.Rounded.Favorite,
            ) { PersonalFeed.choose(it) }
            else -> SwitchSetting(
                "feed_safe", shape,
                "Safe feed (hide 18+)",
                "Automatically filters explicit 18+, adult, vulgar, and gambling videos from Home, Shorts, and suggestions.",
                SafeFeedFilter.enabled, icon = Icons.Rounded.PrivacyTip,
            ) { SafeFeedFilter.choose(it) }
        }
    }
    if (PersonalFeed.hasSignals()) {
        Spacer(Modifier.height(8.dp))
        val preview = remember(PersonalFeed.likedSignals, PersonalFeed.subscribedSignals, LocalPlaylists.lists, RecentVideos.items.size) {
            PersonalFeed.interestQueries(maxCount = 5)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(14.dp))
                .background(c.surfaceContainerLow).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Top feed interests", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.onSurface)
                Text(
                    if (preview.isEmpty()) "Learning from your recent activity" else preview.joinToString(" · "),
                    fontSize = 12.sp,
                    color = c.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
            Text(
                "Reset",
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                color = c.primary,
                modifier = Modifier.pressable { PersonalFeed.resetInterests() }.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Joined(5) { i, shape ->
        when (i) {
            0 -> SwitchSetting(
                "feed_watched", shape, stringResource(R.string.feed_hide_watched), stringResource(R.string.feed_hide_watched_line),
                FeedFilters.hideWatched, icon = Icons.Rounded.VisibilityOff,
            ) { FeedFilters.chooseHideWatched(it) }
            1 -> SwitchSetting(
                "feed_ai", shape, stringResource(R.string.settings_ai_title), stringResource(R.string.settings_ai_line),
                FeedFilters.hideAi, icon = Icons.Rounded.AutoAwesome,
            ) { FeedFilters.chooseHideAi(it) }
            2 -> ChipsSetting(
                "feed_min", shape, stringResource(R.string.feed_shorter_than), null,
                FeedFilters.minChoices.map { s ->
                    s to if (s == 0) stringResource(R.string.feed_off) else stringResource(R.string.feed_minutes, (s / 60).toString())
                },
                FeedFilters.minSeconds, icon = Icons.Rounded.Timer,
            ) { FeedFilters.chooseMinSeconds(it) }
            3 -> SwitchSetting(
                "feed_sub_shorts", shape, stringResource(R.string.feed_subscription_shorts), stringResource(R.string.feed_subscription_shorts_line),
                FeedFilters.subscriptionShorts, icon = Icons.Rounded.Subscriptions,
            ) { FeedFilters.chooseSubscriptionShorts(it) }
            else -> SwitchSetting(
                "feed_spoiler", shape, stringResource(R.string.spoiler_title), stringResource(R.string.spoiler_line),
                FeedFilters.antiSpoiler, icon = Icons.Rounded.PrivacyTip,
            ) { FeedFilters.chooseAntiSpoiler(it) }
        }
    }
    if (FeedFilters.antiSpoiler) {
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(14.dp))
                .background(c.surfaceContainerLow).pressable { pickSpoilerChannels = true }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.spoiler_choose), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (FeedFilters.spoilerChannels.isEmpty()) stringResource(R.string.spoiler_all)
                else stringResource(R.string.spoiler_count, FeedFilters.spoilerChannels.size.toString()),
                color = c.primary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
            )
        }
    }
    Spacer(Modifier.height(20.dp))
    Text(
        stringResource(R.string.feed_muted_words), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
    )
    MutedWords()
    Spacer(Modifier.height(20.dp))
    Text(
        stringResource(R.string.feed_muted_channels), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
    )
    val blocked = FeedFilters.mutedChannels
    if (blocked.isEmpty()) {
        Text(
            stringResource(R.string.feed_muted_channels_none), color = c.onSurfaceVariant, fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    } else {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(OuterCorner)).background(c.surfaceContainerLow),
        ) {
            blocked.forEach { ch ->
                Row(
                    Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChannelAvatar(ch.avatar, ch.name, size = 38)
                    Spacer(Modifier.width(12.dp))
                    Text(ch.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(
                        stringResource(R.string.feed_unmute, ch.name),
                        color = c.primary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                        modifier = Modifier.pressable { FeedFilters.unmute(ch) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
    Note(stringResource(R.string.settings_your_feed_note))
    GroupLabel(stringResource(R.string.country_audience_title))
    SettingBox("feed_audience", joinedShape(0, 1)) {
        Row(verticalAlignment = Alignment.Top) {
            IconSquare(Icons.Rounded.Info)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.country_audience_disclaimer),
                    color = c.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp,
                )
                Spacer(Modifier.height(10.dp))
                listOf(
                    R.string.country_audience_tip_1, R.string.country_audience_tip_2,
                    R.string.country_audience_tip_3, R.string.country_audience_tip_4,
                ).forEach { tip ->
                    Row(Modifier.padding(bottom = 8.dp)) {
                        Text(
                            "•", color = c.primary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        Text(
                            stringResource(tip), color = c.onSurface, fontSize = 13.5.sp, lineHeight = 19.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
    if (pickSpoilerChannels) SpoilerChannelsSheet(
        channels, FeedFilters.spoilerChannels,
        onChange = { ids ->
            val names = channels.filter { it.id in ids }.map { it.name }.toSet()
            FeedFilters.chooseSpoilerChannels(ids, names)
        },
        onDismiss = { pickSpoilerChannels = false },
    )
}

@Composable
private fun countrySummary(): String {
    val code = CountryPreference.code ?: return stringResource(R.string.country_automatic_summary)
    return stringResource(R.string.country_active, CountryPreference.displayName(code, AppLanguage.locale), code)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountrySheet(selectedCode: String?, onPick: (String?) -> Unit, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val locale = AppLanguage.locale
    var query by remember { mutableStateOf("") }
    val options = remember(locale) { CountryPreference.options(locale) }
    val englishNames = remember(locale) {
        CountryPreference.ISO_CODES.associateWith { CountryPreference.displayName(it, java.util.Locale.ENGLISH) }
    }
    val filtered = remember(options, englishNames, query) {
        val q = foldWords(query.trim())
        if (q.isEmpty()) options
        else options.filter { o ->
            foldWords(o.code).contains(q) || foldWords(o.name).contains(q) ||
                foldWords(englishNames[o.code].orEmpty()).contains(q)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceContainerLow,
    ) {
        val keyboard = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        val view = LocalView.current
        fun done() {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            view.postDelayed({ view.context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(view.windowToken, 0) }, 120)
        }
        val statusTop = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cap = if (maxHeight == androidx.compose.ui.unit.Dp.Infinity) 560.dp
                else minOf(560.dp, maxHeight - statusTop - 16.dp).coerceAtLeast(160.dp)
            Column(Modifier.fillMaxWidth().heightIn(max = cap)) {
                Text(
                    stringResource(R.string.country_pick_title),
                    fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                )
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainerHigh)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(stringResource(R.string.country_search), color = c.onSurfaceVariant, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(c.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { done() }, onDone = { done() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(Modifier.size(30.dp).pressable { query = "" }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.ui_clear), tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val q = query.trim()
                    if (q.isEmpty()) {
                        item(key = "automatic") {
                            val on = selectedCode == null
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .pressable(pressedScale = 0.98f) { onPick(null) }
                                    .semantics { role = Role.RadioButton; selected = on }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (on) c.primaryContainer else c.primaryContainer.copy(alpha = 0f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        stringResource(R.string.country_automatic),
                                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = if (on) c.onPrimaryContainer else c.onSurface,
                                    )
                                    Text(
                                        stringResource(R.string.country_automatic_line),
                                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                        color = if (on) c.onPrimaryContainer.copy(alpha = 0.78f) else c.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    if (on) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                    if (on) stringResource(R.string.ui_selected) else null,
                                    tint = if (on) c.onPrimaryContainer else c.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                stringResource(R.string.country_no_results, q),
                                color = c.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 20.dp),
                            )
                        }
                    } else {
                        items(filtered, key = { it.code }) { option ->
                            val on = option.code == selectedCode
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .pressable(pressedScale = 0.98f) { onPick(option.code) }
                                    .semantics { role = Role.RadioButton; selected = on }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (on) c.primaryContainer else c.primaryContainer.copy(alpha = 0f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        option.name,
                                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = if (on) c.onPrimaryContainer else c.onSurface,
                                    )
                                    Text(
                                        option.code,
                                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                        color = if (on) c.onPrimaryContainer.copy(alpha = 0.78f) else c.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    if (on) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                    if (on) stringResource(R.string.ui_selected) else null,
                                    tint = if (on) c.onPrimaryContainer else c.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpoilerChannelsSheet(
    channels: List<ChannelRef>, selected: Set<String>, onChange: (Set<String>) -> Unit, onDismiss: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    var picked by remember { mutableStateOf(selected) }
    fun pick(next: Set<String>) { picked = next; onChange(next) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.spoiler_choose), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).pressable { pick(emptySet()) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.spoiler_all), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                if (picked.isEmpty()) Icon(Icons.Rounded.Check, null, tint = c.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            ChannelRowSection(channels, picked, Modifier.weight(1f, fill = false)) { id ->
                pick(if (id in picked) picked - id else picked + id)
            }
            Spacer(Modifier.height(12.dp))
            PillButton(stringResource(R.string.ui_done), onClick = onDismiss)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChannelRowSection(
    channels: List<ChannelRef>, picked: Set<String>, modifier: Modifier = Modifier, onToggle: (String) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    if (channels.isEmpty()) {
        Text(stringResource(R.string.feed_muted_channels_none), color = c.onSurfaceVariant, fontSize = 13.sp, modifier = modifier)
        return
    }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        channels.forEach { ch ->
            Row(
                Modifier.fillMaxWidth().pressable { onToggle(ch.id) }.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChannelAvatar(ch.avatar, ch.name, size = 34)
                Spacer(Modifier.width(12.dp))
                Text(ch.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (ch.id in picked) Icon(Icons.Rounded.Check, null, tint = c.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun FocusPage() {
    val context = LocalContext.current
    Spacer(Modifier.height(14.dp))
    Joined(2) { i, shape ->
        if (i == 0) SwitchSetting(
            "focus_now", shape, stringResource(R.string.settings_focus_now), stringResource(R.string.settings_focus_now_line),
            FocusMode.on, icon = Icons.Rounded.FilterCenterFocus,
        ) { FocusMode.chooseOn(it) }
        else SwitchSetting(
            "focus_schedule", shape, stringResource(R.string.settings_focus_schedule), stringResource(R.string.settings_focus_schedule_line),
            FocusMode.scheduled, icon = Icons.Rounded.Schedule,
        ) { FocusMode.chooseScheduled(it) }
    }
    Spacer(Modifier.height(14.dp))
    Joined(2) { i, shape ->
        val minute = if (i == 0) FocusMode.startMinute else FocusMode.endMinute
        fun pick() = android.app.TimePickerDialog(
            context,
            { _, hour, min -> if (i == 0) FocusMode.setStart(hour * 60 + min) else FocusMode.setEnd(hour * 60 + min) },
            minute / 60, minute % 60, true,
        ).show()
        LinkSetting(
            if (i == 0) "focus_from" else "focus_to", shape, Icons.Rounded.Schedule,
            stringResource(if (i == 0) R.string.settings_focus_from else R.string.settings_focus_to),
            FocusMode.label(minute),
            onClick = { pick() },
        )
    }
    Note(stringResource(R.string.settings_focus_note))
}

private enum class SurfaceContrastOption(
    val title: String,
    val subtitle: String,
    val mode: ThemeMode,
    val amoled: Boolean,
    val plus: Boolean,
) {
    FOLLOW_SYSTEM("Follow system", "Match your device light or dark appearance", ThemeMode.AUTO, false, false),
    M3_DARK("Material 3 Dark", "Rich tonal dark surfaces tinted toward your palette", ThemeMode.DARK, false, false),
    LIGHT("Light mode", "Crisp light surfaces with subtle tonal depth", ThemeMode.LIGHT, false, false),
    AMOLED_BLACK("AMOLED Black", "Pure #000000 canvas with elevated tonal cards", ThemeMode.DARK, true, false),
    AMOLED_PLUS("AMOLED+", "All-black #000000 surfaces across every container", ThemeMode.DARK, true, true),
}

@Composable
private fun AppearancePage() {
    val c = MaterialTheme.colorScheme
    val settings = LocalAppThemeSettings.current
    var iconSurfaceExpanded by rememberSaveable { mutableStateOf(false) }
    var textGeometryExpanded by rememberSaveable { mutableStateOf(false) }
    var showSurfaceSheet by remember { mutableStateOf(false) }
    var showCustomPicker by remember { mutableStateOf(false) }

    val currentSurfaceOption = when {
        settings.themeMode == ThemeMode.AUTO -> SurfaceContrastOption.FOLLOW_SYSTEM
        settings.themeMode == ThemeMode.LIGHT -> SurfaceContrastOption.LIGHT
        settings.amoledBlack && settings.amoledPlus -> SurfaceContrastOption.AMOLED_PLUS
        settings.amoledBlack -> SurfaceContrastOption.AMOLED_BLACK
        else -> SurfaceContrastOption.M3_DARK
    }

    Spacer(Modifier.height(10.dp))

    // Group 1: Dynamic Color, Dynamic Shades, 18 Palette Styles, One UI Style
    val showDynamicShades = settings.dynamicColor && settings.wallpaperAvailable
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SettingsGroupRow(
            position = if (settings.wallpaperAvailable) CardPosition.Top else CardPosition.Single,
            icon = Icons.Rounded.AutoAwesome,
            title = "Use system theme color",
            subtitle = if (settings.wallpaperAvailable) {
                "Derive Material You colors from your wallpaper"
            } else {
                "Requires Android 12 or newer"
            },
            onClick = { if (settings.wallpaperAvailable) settings.chooseDynamicColor(!settings.dynamicColor) },
            trailingContent = {
                ExpressiveSwitch(
                    checked = settings.dynamicColor && settings.wallpaperAvailable,
                    enabled = settings.wallpaperAvailable,
                    onCheckedChange = { settings.chooseDynamicColor(it) },
                )
            },
        )

        if (showDynamicShades) {
            GroupedCard(position = CardPosition.Middle) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularIconWell(icon = Icons.Rounded.Tune, size = 38.dp, iconSize = 19.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Dynamic palette shade", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                        Text(
                            settings.dynamicPaletteStyle.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(DynamicPaletteStyle.entries) { shade ->
                        val selected = settings.dynamicPaletteStyle == shade
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { settings.chooseDynamicPaletteStyle(shade) }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(shade.swatch)
                                    .then(if (selected) Modifier.border(2.5.dp, c.onSurface, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = shade.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) c.primary else c.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        GroupedCard(position = CardPosition.Middle) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularIconWell(icon = Icons.Rounded.Palette, size = 38.dp, iconSize = 19.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Palette style (${PaletteStyle.entries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (!settings.dynamicColor) {
                    RoundedBadgeTag(text = settings.paletteStyle.label.uppercase())
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PaletteStyle.entries) { style ->
                    val selected = !settings.dynamicColor && settings.paletteStyle == style
                    PaletteStyleTile(
                        style = style,
                        selected = selected,
                        onClick = { settings.choosePaletteStyle(style) },
                    )
                }
            }
            AnimatedVisibility(visible = !settings.dynamicColor && settings.paletteStyle == PaletteStyle.CUSTOM) {
                Column(Modifier.padding(top = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hue (${settings.customHue.toInt()}°)", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                        CircularActionIconButton(
                            icon = Icons.Rounded.Colorize,
                            contentDescription = "Open HEX color picker",
                            onClick = { showCustomPicker = true },
                            size = 34.dp,
                            iconSize = 18.dp,
                        )
                    }
                    ExpressiveSteppedSlider(
                        value = settings.customHue / 360f,
                        onValueChange = { settings.updateCustomColor(it * 360f, settings.customSaturation) },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Saturation (${(settings.customSaturation * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.onSurface,
                    )
                    ExpressiveSteppedSlider(
                        value = (settings.customSaturation - 0.2f) / 0.8f,
                        onValueChange = { settings.updateCustomColor(settings.customHue, 0.2f + it * 0.8f) },
                    )
                }
            }
        }

        SettingsGroupRow(
            position = CardPosition.Bottom,
            icon = Icons.Rounded.ZoomOutMap,
            title = "One UI style",
            subtitle = "Extra-large 28dp card corners and bold display scale",
            badge = "ONE UI",
            onClick = { settings.chooseOneUiScale(!settings.oneUiScale) },
            trailingContent = {
                ExpressiveSwitch(
                    checked = settings.oneUiScale,
                    onCheckedChange = { settings.chooseOneUiScale(it) },
                )
            },
        )
    }

    Spacer(Modifier.height(14.dp))

    // Group 2: Icon & surface style
    ExpandableSectionGroup(
        title = "Icon & surface style",
        icon = Icons.Rounded.Contrast,
        expanded = iconSurfaceExpanded,
        onToggle = { iconSurfaceExpanded = !iconSurfaceExpanded },
        collapsedCountBadge = "${settings.iconStyle.label} · ${settings.twoToneColorMode.label}",
    ) {
        GroupedCard(position = CardPosition.Middle) {
            Text("Icon style", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
            Spacer(Modifier.height(10.dp))
            ExpressiveSegmentedControl(
                options = IconVisualStyle.entries,
                selected = settings.iconStyle,
                onSelect = { settings.chooseIconStyle(it) },
                label = { it.label },
            )
        }
        GroupedCard(position = CardPosition.Middle) {
            Text("Two-tone icon colors", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
            Spacer(Modifier.height(10.dp))
            ExpressiveSegmentedControl(
                options = TwoToneColorMode.entries,
                selected = settings.twoToneColorMode,
                onSelect = { settings.chooseTwoToneColorMode(it) },
                label = { it.label },
            )
        }
        SettingsGroupRow(
            position = CardPosition.Middle,
            icon = Icons.Rounded.DarkMode,
            title = "Dark & Surface Mode",
            subtitle = currentSurfaceOption.title,
            onClick = { showSurfaceSheet = true },
        )
        SettingsGroupRow(
            position = CardPosition.Bottom,
            icon = Icons.Rounded.BrightnessMedium,
            title = "Card borders",
            subtitle = "Subtle 1dp outline on grouped cards",
            onClick = { settings.chooseCardBorders(!settings.cardBorders) },
            trailingContent = {
                ExpressiveSwitch(
                    checked = settings.cardBorders,
                    onCheckedChange = { settings.chooseCardBorders(it) },
                )
            },
        )
    }

    Spacer(Modifier.height(14.dp))

    // Group 3: Text & geometry
    ExpandableSectionGroup(
        title = "Text & geometry",
        icon = Icons.Rounded.Tune,
        expanded = textGeometryExpanded,
        onToggle = { textGeometryExpanded = !textGeometryExpanded },
        collapsedCountBadge = "${settings.textScale.label} · ${settings.titleScale.label}",
    ) {
        SettingsGroupRow(
            position = CardPosition.Middle,
            icon = Icons.Rounded.CheckCircle,
            title = "Bold typography",
            subtitle = "Extra-bold display and headline weights",
            onClick = { settings.chooseBoldHeaders(!settings.boldHeaders) },
            trailingContent = {
                ExpressiveSwitch(
                    checked = settings.boldHeaders,
                    onCheckedChange = { settings.chooseBoldHeaders(it) },
                )
            },
        )
        GroupedCard(position = CardPosition.Middle) {
            Text("Overall app text size", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
            Spacer(Modifier.height(10.dp))
            ExpressiveSegmentedControl(
                options = TextScalePreset.entries,
                selected = settings.textScale,
                onSelect = { settings.chooseTextScale(it) },
                label = { it.label },
            )
        }
        GroupedCard(position = CardPosition.Bottom) {
            Text("Title size boost", style = MaterialTheme.typography.titleMedium, color = c.onSurface)
            Spacer(Modifier.height(10.dp))
            ExpressiveSegmentedControl(
                options = TitleSizePreset.entries,
                selected = settings.titleScale,
                onSelect = { settings.chooseTitleScale(it) },
                label = { it.label },
            )
        }
    }

    Spacer(Modifier.height(14.dp))

    // Group 4: YooTube Ambient & App Icon
    Joined(2) { i, shape ->
        if (i == 0) {
            SwitchSetting(
                "ambient", shape, stringResource(R.string.settings_ambient_title),
                stringResource(R.string.settings_ambient_line),
                Ambient.on, icon = Icons.Rounded.LightMode,
            ) { Ambient.set(it) }
        } else {
            AppIconSetting(shape)
        }
    }

    if (showSurfaceSheet) {
        ExpressiveListBottomSheet(
            eyebrow = "SURFACE & CONTRAST",
            title = "Dark & Surface Mode",
            items = SurfaceContrastOption.entries,
            selected = currentSurfaceOption,
            itemTitle = { it.title },
            itemSubtitle = { it.subtitle },
            onSelect = { opt ->
                settings.chooseSurfaceMode(opt.mode, opt.amoled, opt.plus)
                showSurfaceSheet = false
            },
            onDismiss = { showSurfaceSheet = false },
        )
    }

    if (showCustomPicker) {
        AdvancedColorPickerDialog(
            initialHue = settings.customHue,
            initialSaturation = settings.customSaturation,
            initialTint = settings.customTint,
            onApply = { h, s, t -> settings.updateCustomColor(h, s, t) },
            onDismiss = { showCustomPicker = false },
        )
    }
}

@Composable
private fun AppIconSetting(shape: Shape) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val selected = AppIcon.selected
    SettingBox("icon", shape) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconSquare(Icons.Rounded.Apps)
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.settings_icon_title), fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AppIcon.Choice.entries.forEach { choice ->
                val on = selected == choice
                Column(Modifier.width(68.dp).pressable { AppIcon.choose(context, choice) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(choice.previewRes),
                            contentDescription = null,
                            modifier = Modifier.size(52.dp),
                        )
                        if (on) {
                            Box(
                                Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(c.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Check, stringResource(R.string.ui_selected), tint = c.onPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(choice.labelRes),
                        fontSize = 11.5.sp, maxLines = 1, softWrap = false,
                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (on) c.onSurface else c.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_icon_note), color = c.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun LanguagePage() {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val chosen = AppLanguage.pickedChoice
    val options = listOf("" to phoneLanguageLabel()) + AppLanguage.choices.map { it.tag to it.name }
    Spacer(Modifier.height(14.dp))
    Joined(options.size) { i, shape ->
        val (tag, label) = options[i]
        val on = tag == chosen
        SettingBox(if (i == 0) "lang" else null, shape, Modifier.pressable(pressedScale = 0.98f) { context.findActivity()?.let { AppLanguage.pick(it, tag) } }) {
            Row(verticalAlignment = Alignment.CenterVertically) {

                Text(label, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Icon(
                    if (on) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                    if (on) stringResource(R.string.ui_selected) else null,
                    tint = if (on) c.primary else c.onSurfaceVariant,
                )
            }
        }
    }
    Note(stringResource(R.string.language_line))
}

@Composable
private fun NotificationsPage(player: PlayerState) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val toggle = rememberBellToggle { player.actionMessage = it }

    val channels = remember { Bells.on.values.sortedBy { it.name?.lowercase() ?: it.id } }
    Spacer(Modifier.height(14.dp))
    if (channels.isEmpty()) {
        Joined(1) { _, shape ->
            SettingBox(null, shape) {
                Text(stringResource(R.string.settings_bells_empty), color = c.onSurfaceVariant, fontSize = 13.5.sp, lineHeight = 19.sp)
            }
        }
    } else {
        Joined(channels.size) { i, shape ->
            val channel = channels[i]
            val on = Bells.isOn(channel.id)
            SettingBox("bell_${channel.id}", shape, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChannelAvatar(channel.avatar, channel.name.orEmpty(), size = 40)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(channel.name ?: channel.id, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(if (on) R.string.settings_bell_line else R.string.settings_off),
                            color = c.onSurfaceVariant, fontSize = 12.5.sp,
                        )
                    }
                    val key by animateColorAsState(if (on) c.primary else c.surfaceContainerHighest, tween(260), label = "bellKey")
                    Box(
                        Modifier
                            .size(44.dp)
                            .pressable { toggle(channel) }
                            .clip(CircleShape)
                            .drawBehind { drawRect(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (on) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            stringResource(if (on) R.string.app_bell_on_description else R.string.app_bell_off_description),
                            tint = if (on) c.onPrimary else c.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Joined(1) { _, shape ->
        LinkSetting(
            "system", shape, Icons.Rounded.Notifications,
            stringResource(R.string.settings_system_notifications), stringResource(R.string.settings_system_notifications_line),
        ) {
            context.openOrSay(
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
            ) { player.actionMessage = it }
        }
    }
}

@Composable
private fun SavedCard() {
    val c = MaterialTheme.colorScheme
    val savedMs = SponsorBlock.savedMs
    Joined(1) { _, shape ->
        SettingBox("saved", shape, padding = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(c.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.FastForward, null, tint = c.onPrimaryContainer, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.settings_saved_title), color = c.onSurfaceVariant,
                        fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        watchTimeLabel(savedMs / 1000),
                        fontFamily = RoundedHeavy, fontWeight = FontWeight.Black, fontSize = 26.sp, letterSpacing = (-0.6).sp,
                    )
                    Text(
                        stringResource(R.string.settings_saved_line), color = c.onSurfaceVariant,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountPage(onSignIn: () -> Unit, onSignedOut: () -> Unit, onContinue: () -> Unit = {}) {
    val c = MaterialTheme.colorScheme
    val state = accountUiState(Account.profile, Account.accounts)
    var showClearSearchDialog by remember { mutableStateOf(false) }

    Spacer(Modifier.height(10.dp))
    SavedCard()
    Spacer(Modifier.height(14.dp))

    when (state) {
        AccountUiState.Guest -> GroupedCard(
            position = CardPosition.Single,
            containerColor = c.primaryContainer.copy(alpha = 0.42f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularIconWell(
                    icon = Icons.Rounded.Person,
                    size = 56.dp,
                    iconSize = 28.dp,
                    containerColor = c.primary,
                    contentColor = c.onPrimary,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.account_guest_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.account_guest_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            BalancedButtonRow {
                androidx.compose.material3.OutlinedButton(
                    onClick = onContinue,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                ) {
                    Text(stringResource(R.string.account_guest_continue), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                androidx.compose.material3.Button(
                    onClick = onSignIn,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                ) {
                    Text(stringResource(R.string.ui_sign_in_with_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        is AccountUiState.SignedIn -> {
            val profile = state.profile
            var refreshing by remember { mutableStateOf(false) }
            var refreshFailed by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            fun refresh() {
                if (refreshing) return
                refreshing = true
                refreshFailed = false
                scope.launch {
                    val result = try {
                        Result.success(Account.refreshProfile())
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                    refreshing = false
                    refreshFailed = result.getOrNull() == null
                }
            }

            GroupedCard(
                position = CardPosition.Single,
                containerColor = c.primaryContainer.copy(alpha = 0.42f),
                contentPadding = PaddingValues(20.dp),
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ChannelAvatar(profile.avatar, profile.name, size = 78)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        profile.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = c.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    profile.handle?.let {
                        Spacer(Modifier.height(4.dp))
                        RoundedBadgeTag(
                            text = it,
                            containerColor = c.surfaceContainerHigh,
                            contentColor = c.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(c.surfaceContainerHigh)
                            .pressable { refresh() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (refreshing) {
                                GoogleExpressiveLoadingIndicator(size = 18.dp, contained = false)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    stringResource(R.string.account_refresh_checking),
                                    color = c.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, null, tint = c.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.account_refresh),
                                    color = c.primary,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    if (refreshFailed) {
                        Text(
                            stringResource(R.string.account_refresh_failed),
                            color = c.error,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    BalancedButtonRow {
                        androidx.compose.material3.Button(
                            onClick = { AccountSwitcher.open = true },
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                        ) {
                            Icon(
                                if (state.accounts.size > 1) Icons.Rounded.SwapHoriz else Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(if (state.accounts.size > 1) R.string.ui_account_switch else R.string.ui_account_add),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = { Account.signOut(); onSignedOut() },
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = c.error),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.ui_sign_out), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Text(
        text = "PRIVACY & DATA",
        style = MaterialTheme.typography.labelMedium,
        color = c.primary,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SettingsGroupRow(
            position = CardPosition.Top,
            icon = Icons.Rounded.VisibilityOff,
            title = "Guest / Incognito mode",
            subtitle = "Browse without using your signed-in account or saving history",
            onClick = { GuestMode.set(!GuestMode.active) },
            trailingContent = {
                ExpressiveSwitch(
                    checked = GuestMode.active,
                    onCheckedChange = { GuestMode.set(it) },
                )
            },
        )
        SettingsGroupRow(
            position = CardPosition.Middle,
            icon = Icons.Rounded.Sync,
            title = "Account sync",
            subtitle = stringResource(R.string.settings_sync_note),
            trailingContent = null,
        )
        SettingsGroupRow(
            position = CardPosition.Bottom,
            icon = Icons.Rounded.AutoDelete,
            title = "Clear search history",
            subtitle = "Remove all saved local search queries",
            iconContainerColor = c.errorContainer,
            iconContentColor = c.onErrorContainer,
            onClick = { showClearSearchDialog = true },
        )
    }

    if (showClearSearchDialog) {
        ExpressiveDialog(
            icon = Icons.Rounded.AutoDelete,
            title = "Clear search history?",
            text = "This removes all local search queries stored on this device.",
            onDismiss = { showClearSearchDialog = false },
            confirmLabel = "Clear",
            dismissLabel = "Cancel",
            destructive = true,
            onConfirm = {
                SearchHistory.clear()
                showClearSearchDialog = false
            },
        )
    }
}

@Composable
private fun AboutPage(player: PlayerState) {
    val context = LocalContext.current
    var whatsNew by remember { mutableStateOf(false) }
    Spacer(Modifier.height(14.dp))
    val sendReport = rememberProblemReportSender(player)
    Joined(3) { i, shape ->
        if (i == 0) {
            LinkSetting("version", shape, Icons.Rounded.SystemUpdateAlt, stringResource(R.string.settings_version, BuildConfig.VERSION_NAME), updateStatus()) {
                if (AppUpdate.available != null) whatsNew = true else AppUpdate.checkNow()
            }
        } else if (i == 1) {

            val line = stringResource(if (CrashLog.unshared) R.string.settings_crash_saved else R.string.settings_crash_none)
            LinkSetting("crash", shape, Icons.Rounded.BugReport, stringResource(R.string.settings_crash_title), line, onClick = sendReport)
        } else {
            LinkSetting("source", shape, Icons.Rounded.Code, stringResource(R.string.settings_source), stringResource(R.string.settings_source_line)) {
                context.openOrSay(Intent(Intent.ACTION_VIEW, Uri.parse(SourceUrl))) { player.actionMessage = it }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Joined(2) { i, shape ->
        if (i == 0) SwitchSetting(
            "auto_update", shape,
            stringResource(R.string.settings_auto_update), stringResource(R.string.settings_auto_update_line),
            AppUpdate.auto, icon = Icons.Rounded.SystemUpdateAlt,
        ) { AppUpdate.chooseAuto(it) }
        else LinkSetting(
            "install_permission", shape, Icons.Rounded.InstallMobile,
            stringResource(R.string.settings_install_title), stringResource(R.string.settings_install_line),
        ) {

            context.openOrSay(
                Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
            ) { player.actionMessage = it }
        }
    }
    Note(stringResource(R.string.settings_update_note))

    if (!LocalWindowLayout.current.tv) {
        Spacer(Modifier.height(14.dp))
        OpenLinksSetting(player)
    }
    Spacer(Modifier.height(14.dp))
    ContactCard(player)
    if (DonateUrl.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        DonateCard(player)
    }
    if (whatsNew) AppUpdate.available?.let { WhatsNewSheet(it, onDismiss = { whatsNew = false }) }
}

@Composable
private fun OpenLinksSetting(player: PlayerState) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(YouTubeLinks.status(context)) }
    LifecycleResumeEffect(Unit) {
        status = YouTubeLinks.status(context)
        onPauseOrDispose { }
    }
    fun open(pkg: String) = context.openOrSay(YouTubeLinks.openByDefault(pkg)) { player.actionMessage = it }
    val other = status as? YouTubeLinks.Status.OtherApp
    Joined(if (other != null) 3 else 1) { i, shape ->
        when (i) {
            0 -> LinkSetting(
                "links", shape,
                if (status == YouTubeLinks.Status.Mine) Icons.Rounded.CheckCircle else Icons.Rounded.Link,
                stringResource(R.string.settings_open_links_title),
                when {
                    status == YouTubeLinks.Status.Mine -> stringResource(R.string.settings_open_links_done)
                    other != null -> stringResource(R.string.settings_open_links_other, other.label)
                    else -> stringResource(R.string.settings_open_links_line)
                },
            ) { open(context.packageName) }
            1 -> LinkSetting(
                "links_other", shape, Icons.Rounded.LinkOff,
                stringResource(R.string.settings_open_links_step1_title, other!!.label),
                stringResource(R.string.settings_open_links_step1_line, other.label),
            ) { open(other.packageName) }
            else -> LinkSetting(
                "links_skipjack", shape, Icons.Rounded.AddLink,
                stringResource(R.string.settings_open_links_step2_title),
                stringResource(R.string.settings_open_links_step2_line),
            ) { open(context.packageName) }
        }
    }
}

private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
