package com.hiaashuu.yootube

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import org.schabi.newpipe.extractor.NewPipe
import kotlin.concurrent.thread

class MyTubeApplication : Application(), ImageLoaderFactory {

    val shorts by lazy { ShortsState(this, kotlinx.coroutines.MainScope()) }

    override fun onCreate() {
        super.onCreate()

        CrashLog.install(this)

        AppLog.init(this)

        SavedSession.init(this)

        AppLanguage.init(this)

        Account.init(this)

        CountryPreference.init(this)
        NewPipe.init(NewPipeDownloader.instance)

        org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor.setFetchIosClient(false)
        ThemeSettings.init(this)
        AppIcon.init(this)
        QualityPreference.init(this)
        AdaptiveStream.init(this)
        AudioTrackPreference.init(this)
        PlaybackSpeed.init(this)
        AudioOnly.init(this)
        PlayerControls.init(this)
        FullscreenAspectSetting.init(this)
        FullscreenSwipes.init(this)
        SeekStep.init(this)
        ChaptersStayOpen.init(this)
        BackgroundPlay.init(this)
        AutoNextVideo.init(this)
        AutoPip.init(this)
        LiveControls.init(this)
        LiveSetting.init(this)
        LiveReminders.init(this)
        CaptionSettings.init(this)
        CaptionTranslator.refresh()
        SearchHistory.init(this)
        ResumeStore.init(this)
        WatchedStore.init(this)
        RecentVideos.init(this)
        Wrapped.init(this)
        Moments.init(this)
        GuestMode.init(this)
        Dismissed.init(this)
        Ambient.init(this)
        FocusMode.init(this)
        FeedFilters.init(this)
        SafeFeedFilter.init(this)
        PersonalFeed.init(this)
        SubscriptionGroups.init(this)
        Downloads.init(this)
        LocalPlaylists.init(this)
        SceneIndex.init(this)
        FocusTrails.init(this)

        WidgetUpdater.updateLater(this)
        Bells.init(this)
        NewVideos.schedule(this)
        SponsorBlock.init(this)
        ShortsSetting.init(this)

        thread(name = "shorts-bank-init") { ShortsBank.init(this) }
        AppUpdate.init(this)

        listOf<Any>(BotCheck, StreamRecovery, ChannelNames, Dismissed, IncomingLinks, StatusBarOverVideo, SharedVideoTexture, LiveSetting, LiveReminders, Downloads, LocalPlaylists, WatchedStore, RecentVideos, Wrapped, Moments, GuestMode, FeedFilters, SafeFeedFilter, PersonalFeed, SubscriptionGroups, CountryPreference, OpenDownloads, AccountSwitcher, SleepTimer, Ambient, Dislikes, FocusMode, SceneIndex, FocusTrails)
            .forEach { it.hashCode() }

        getSystemService(android.net.ConnectivityManager::class.java)?.registerDefaultNetworkCallback(
            object : android.net.ConnectivityManager.NetworkCallback() {
                private var last: android.net.Network? = null

                private var down = false

                override fun onAvailable(network: android.net.Network) {

                    val changed = last != network || down
                    if (last != null && changed) {
                        StreamCache.invalidateAll()
                        AdaptiveStream.noteNetworkChange()
                    }
                    if (last != network || down) AppLog.i("MyTube", "network: ${if (last == null) "connected" else if (last == network) "back" else "switched"}")

                    if (changed) Net.networkChanged(up = true, first = last == null)
                    last = network
                    down = false
                }

                override fun onLost(network: android.net.Network) {
                    if (network == last) {
                        AppLog.i("MyTube", "network: lost")
                        down = true
                        AdaptiveStream.noteNetworkChange()
                        Net.networkChanged(up = false)
                    }
                }
            },
        )
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .crossfade(180)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }

        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("image_cache"))
                .maxSizePercent(0.02)
                .build()
        }
        .build()
}
