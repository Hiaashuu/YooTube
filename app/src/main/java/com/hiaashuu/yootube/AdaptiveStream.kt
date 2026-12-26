package com.hiaashuu.yootube

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock

enum class StreamTransport { None, Wifi, Cellular, Ethernet, Other }

enum class StreamStability { Stable, Uncertain, Unstable }

data class StreamConditions(
    val transport: StreamTransport = StreamTransport.Other,
    val metered: Boolean = false,
    val validated: Boolean = true,

    val bandwidthKbps: Int = 0,
    val dataSaver: Boolean = false,
    val batterySaver: Boolean = false,

    val batteryPercent: Int = 100,

    val screenShortSidePx: Int = 0,
    val stability: StreamStability = StreamStability.Stable,
)

enum class AdaptiveReason {
    ManualLock,
    DataSaver,
    LowBattery,
    BatterySaver,
    Offline,
    UnstableConnection,
    UncertainConnection,
    SlowConnection,
    MeteredConnection,
    ScreenLimit,
    FullSpeed,
}

data class AdaptiveChoice(val height: Int, val reason: AdaptiveReason, val locked: Boolean)

object AdaptiveStreamPolicy {
    const val MIN_HEIGHT = 144
    const val MAX_HEIGHT = 1080
    const val DEFAULT_HEIGHT = MAX_HEIGHT
    const val UPGRADE_HOLD_MS = 30_000L
    private val screenHeights = intArrayOf(144, 240, 360, 480, 720, 1080)

    private fun tighten(current: Int, currentReason: AdaptiveReason, limit: Int, reason: AdaptiveReason): Pair<Int, AdaptiveReason> =
        if (limit < current) limit to reason else current to currentReason

    fun screenCap(shortSidePx: Int): Int {
        if (shortSidePx <= 0) return MAX_HEIGHT
        return screenHeights.toList().lastOrNull { it <= shortSidePx } ?: MIN_HEIGHT
    }

    fun choose(conditions: StreamConditions, manualHeight: Int? = null): AdaptiveChoice {
        if (manualHeight != null) return AdaptiveChoice(manualHeight, AdaptiveReason.ManualLock, locked = true)
        var height = DEFAULT_HEIGHT
        var reason = AdaptiveReason.FullSpeed

        fun limit(to: Int, why: AdaptiveReason) {
            val next = tighten(height, reason, to.coerceIn(MIN_HEIGHT, MAX_HEIGHT), why)
            height = next.first
            reason = next.second
        }

        if (conditions.dataSaver) limit(480, AdaptiveReason.DataSaver)
        if (conditions.batteryPercent in 1..15) limit(360, AdaptiveReason.LowBattery)
        if (conditions.batterySaver) limit(480, AdaptiveReason.BatterySaver)
        if (conditions.transport == StreamTransport.None) limit(480, AdaptiveReason.Offline)
        if (!conditions.validated) limit(480, AdaptiveReason.Offline)
        when (conditions.stability) {
            StreamStability.Unstable -> limit(480, AdaptiveReason.UnstableConnection)
            StreamStability.Uncertain -> limit(720, AdaptiveReason.UncertainConnection)
            StreamStability.Stable -> Unit
        }
        val kbps = conditions.bandwidthKbps
        if (kbps > 0) {
            when {
                kbps < 1_200 -> limit(360, AdaptiveReason.SlowConnection)
                kbps < 3_000 -> limit(480, AdaptiveReason.SlowConnection)
                kbps < 6_000 -> limit(720, AdaptiveReason.SlowConnection)
            }
        }
        if (conditions.metered) limit(720, AdaptiveReason.MeteredConnection)
        if (conditions.screenShortSidePx > 0) limit(screenCap(conditions.screenShortSidePx), AdaptiveReason.ScreenLimit)
        return AdaptiveChoice(height, reason, locked = false)
    }

    fun applyHysteresis(
        previous: AdaptiveChoice?,
        target: AdaptiveChoice,
        sinceLastChangeMs: Long,
        upgradeHoldMs: Long = UPGRADE_HOLD_MS,
    ): AdaptiveChoice {
        if (target.locked || previous == null || previous.locked) return target
        if (target.height <= previous.height) return target
        return if (sinceLastChangeMs >= upgradeHoldMs) target else previous
    }
}

object AdaptiveStream {
    @Volatile private var appContext: Context? = null
    private val networkEvents = ArrayDeque<Long>()
    @Volatile private var lastChoice: AdaptiveChoice? = null
    @Volatile private var lastChangeAt = 0L

    fun init(context: Context) {
        appContext = context.applicationContext
        synchronized(this) {
            lastChoice = null
            lastChangeAt = 0L
            networkEvents.clear()
        }
    }

    internal fun noteNetworkChange(now: Long = SystemClock.elapsedRealtime()) {
        synchronized(this) {
            networkEvents.addLast(now)
            while (networkEvents.isNotEmpty() && now - networkEvents.first() > STABILITY_WINDOW_MS) networkEvents.removeFirst()
        }
    }

    fun conditions(now: Long = SystemClock.elapsedRealtime()): StreamConditions {
        val context = appContext ?: return StreamConditions()
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.let { c -> c.activeNetwork?.let { n -> c.getNetworkCapabilities(n) } }
        val transport = when {
            caps == null -> StreamTransport.None
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> StreamTransport.Wifi
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> StreamTransport.Cellular
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> StreamTransport.Ethernet
            else -> StreamTransport.Other
        }
        val metered = caps != null && (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            cm?.isActiveNetworkMetered == true)
        val dataSaver = runCatching {
            cm?.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
        }.getOrDefault(false)
        val power = context.getSystemService(PowerManager::class.java)
        val batterySaver = runCatching { power?.isPowerSaveMode == true }.getOrDefault(false)
        val battery = runCatching {
            context.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        }.getOrDefault(-1).let { if (it in 0..100) it else 100 }
        val screenShortSide = runCatching {
            val dm = context.resources.displayMetrics
            minOf(dm.widthPixels, dm.heightPixels)
        }.getOrDefault(0)

        val recentEvents = synchronized(this) {
            while (networkEvents.isNotEmpty() && now - networkEvents.first() > STABILITY_WINDOW_MS) networkEvents.removeFirst()
            networkEvents.toList()
        }
        val lastStall = Net.lastStallAt.takeIf { it > 0L }
        val stalledRecently = lastStall != null && now >= lastStall && now - lastStall <= STALL_WINDOW_MS
        val switchesRecently = recentEvents.count { now >= it && now - it <= STABILITY_WINDOW_MS }
        val stability = when {
            recentEvents.isNotEmpty() && now >= recentEvents.last() && now - recentEvents.last() <= 10_000L -> StreamStability.Unstable
            stalledRecently || switchesRecently >= 2 -> StreamStability.Unstable
            switchesRecently == 1 -> StreamStability.Uncertain
            else -> StreamStability.Stable
        }
        return StreamConditions(
            transport = transport,
            metered = metered,
            validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
            bandwidthKbps = caps?.linkDownstreamBandwidthKbps ?: 0,
            dataSaver = dataSaver,
            batterySaver = batterySaver,
            batteryPercent = battery,
            screenShortSidePx = screenShortSide,
            stability = stability,
        )
    }

    @Synchronized
    fun choice(now: Long = SystemClock.elapsedRealtime()): AdaptiveChoice {
        val manual = QualityPreference.height
        val target = AdaptiveStreamPolicy.choose(conditions(now), manual)
        if (manual != null) {
            lastChoice = target
            lastChangeAt = now
            return target
        }
        val previous = lastChoice
        val since = if (lastChangeAt == 0L) Long.MAX_VALUE else now - lastChangeAt
        val settled = AdaptiveStreamPolicy.applyHysteresis(previous, target, since)
        if (settled != previous) {
            lastChoice = settled
            if (previous == null || previous.height != settled.height) lastChangeAt = now
        }
        return settled
    }

    fun ceiling(now: Long = SystemClock.elapsedRealtime()): Int = choice(now).height

    internal fun resetForTest() {
        synchronized(this) {
            lastChoice = null
            lastChangeAt = 0L
            networkEvents.clear()
        }
    }

    private const val STABILITY_WINDOW_MS = 120_000L
    private const val STALL_WINDOW_MS = 45_000L
}
