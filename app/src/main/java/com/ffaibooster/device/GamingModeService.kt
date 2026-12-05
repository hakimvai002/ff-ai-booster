package com.ffaibooster.device

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.ffaibooster.MainActivity
import com.ffaibooster.R

/**
 * ONE-TAP ULTIMATE GAMING MODE.
 * - Applies permitted settings (DND priority, screen timeout, brightness) via SettingsManager, saving old values.
 * - Monitors temperature / RAM every 5 s and shows them in the notification (warns when hot).
 * - With Usage Access, detects when Free Fire leaves the foreground for 60 s and restores everything.
 * It never touches calls, network, or security, and does not claim to reserve CPU/GPU.
 */
class GamingModeService : Service() {

    companion object {
        const val CH = "gaming_mode"
        const val ACTION_STOP = "stop"
        const val EXTRA_BRIGHTNESS = "brightness"
        @Volatile var running = false
            private set
        @Volatile var lastStatus: String = ""
            private set

        fun start(ctx: Context, brightnessPct: Int?) {
            val i = Intent(ctx, GamingModeService::class.java).putExtra(EXTRA_BRIGHTNESS, brightnessPct ?: -1)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun stop(ctx: Context) { ctx.startService(Intent(ctx, GamingModeService::class.java).setAction(ACTION_STOP)) }
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var settings: SettingsManager
    private var gameSeen = false
    private var gameAwaySince = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        settings = SettingsManager(this)
        if (intent?.action == ACTION_STOP) { finish(); return START_NOT_STICKY }
        createChannel()
        val n = notification("Gaming Mode starting…")
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
        running = true
        val results = mutableListOf<OpResult>()
        results += settings.apply("dnd")
        results += settings.apply("timeout")
        val b = intent?.getIntExtra(EXTRA_BRIGHTNESS, -1) ?: -1
        if (b > 0) results += settings.setBrightnessPct(b)
        lastStatus = results.joinToString("\n") { "${it.title}: ${it.status}" }
        handler.post(tick)
        return START_NOT_STICKY
    }

    private val tick = object : Runnable {
        override fun run() {
            val s = LiveMonitor.sample(this@GamingModeService)
            val hot = (s.batteryTempC ?: 0f) >= 43f || (s.thermalStatus ?: 0) >= 3
            val txt = buildString {
                append("RAM free ${s.availRamMb} MB")
                s.batteryTempC?.let { append(" • %.1f°C".format(it)) }
                s.batteryPct?.let { append(" • $it%") }
                if (hot) append(" • HOT: lower graphics / take a break")
            }
            getSystemService(NotificationManager::class.java)?.notify(1, notification(txt))
            checkGame()
            if (running) handler.postDelayed(this, 5000)
        }
    }

    private fun checkGame() {
        val opt = PhoneOptimizer(this)
        if (!opt.hasUsageAccess()) return
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val ev = usm.queryEvents(now - 15_000, now)
        var lastFg: String? = null
        val e = UsageEvents.Event()
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) lastFg = e.packageName
        }
        val isGame = { p: String? -> p == DeviceScanner.FF_PACKAGE || p == DeviceScanner.FF_MAX_PACKAGE }
        if (lastFg != null) {
            if (isGame(lastFg)) { gameSeen = true; gameAwaySince = 0 }
            else if (gameSeen && gameAwaySince == 0L) gameAwaySince = now
        }
        if (gameSeen && gameAwaySince > 0 && now - gameAwaySince > 60_000) finish() // game closed → restore
    }

    private fun finish() {
        running = false
        handler.removeCallbacksAndMessages(null)
        val r = settings.restoreAll()
        lastStatus = if (r.isEmpty()) "Nothing to restore" else r.joinToString("\n") { "${it.title}: ${it.status}" }
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() { running = false; handler.removeCallbacksAndMessages(null); super.onDestroy() }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CH, "Gaming Mode", NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(text: String): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, GamingModeService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CH) else @Suppress("DEPRECATION") Notification.Builder(this)
        return b.setSmallIcon(R.drawable.ic_stat_game)
            .setContentTitle("Ultimate Gaming Mode ON")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,"Turn off & restore", stop).build())
            .build()
    }
}
