package com.ffaibooster.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import java.io.File

/** One real-time reading. Null fields = not accessible on this phone. */
data class LiveSample(
    val time: Long,
    val availRamMb: Long,
    val totalRamMb: Long,
    val batteryPct: Int?,
    val batteryTempC: Float?,
    val charging: Boolean,
    val thermalStatus: Int?,
    val thermalHeadroom: Float?, // 0..1+ ; 1.0 = throttling threshold (Android 11+)
    val cpuCurFreqMHz: List<Int?>,
    val availStorageMb: Long,
    val refreshHz: Float,
    val powerSave: Boolean,
) {
    val usedRamPct get() = if (totalRamMb > 0) ((totalRamMb - availRamMb) * 100 / totalRamMb).toInt() else 0
}

object LiveMonitor {
    fun sample(ctx: Context): LiveSample {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val b = readBattery(ctx)
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val thermal = if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else null
        val headroom = if (Build.VERSION.SDK_INT >= 30) pm.getThermalHeadroom(0).takeIf { !it.isNaN() } else null
        val freqs = (0 until Runtime.getRuntime().availableProcessors()).map { c ->
            runCatching { File("/sys/devices/system/cpu/cpu$c/cpufreq/scaling_cur_freq").readText().trim().toInt() / 1000 }.getOrNull()
        }
        val st = StatFs(Environment.getDataDirectory().path)
        return LiveSample(
            System.currentTimeMillis(), mi.availMem / 1048576, mi.totalMem / 1048576,
            b.pct, b.tempC, b.charging, thermal, headroom, freqs, st.availableBytes / 1048576,
            DisplayInfo.read(ctx).refreshHz, pm.isPowerSaveMode,
        )
    }

    fun thermalLabel(s: Int?): String = when (s) {
        null -> "Not available"
        0 -> "Normal"
        1 -> "Light"
        2 -> "Moderate"
        3 -> "Severe"
        4 -> "Critical"
        5 -> "Emergency"
        else -> "Shutdown"
    }
}
