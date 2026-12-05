package com.ffaibooster.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import com.ffaibooster.engine.Benchmark
import com.ffaibooster.engine.DeviceScan
import com.ffaibooster.engine.Measured
import com.ffaibooster.engine.measured
import java.io.File

/** Reads real device facts through public Android APIs. Anything inaccessible becomes NotAvailable. */
class DeviceScanner(private val ctx: Context) {

    companion object {
        const val FF_PACKAGE = "com.dts.freefireth"
        const val FF_MAX_PACKAGE = "com.dts.freefiremax"
    }

    /** Scan steps shown as real progress in the UI. */
    enum class Step(val en: String, val bn: String) {
        DEVICE("Reading device info", "ডিভাইস তথ্য পড়া হচ্ছে"),
        DISPLAY("Measuring display", "ডিসপ্লে মাপা হচ্ছে"),
        CPU("Reading CPU", "CPU পড়া হচ্ছে"),
        GPU("Probing GPU", "GPU যাচাই"),
        MEMORY("Checking RAM & storage", "র‍্যাম ও স্টোরেজ"),
        BATTERY("Battery & thermal", "ব্যাটারি ও তাপ"),
        GAME("Checking Free Fire", "Free Fire যাচাই"),
        BENCH("Running CPU benchmark", "CPU বেঞ্চমার্ক চলছে"),
    }

    fun scan(onStep: (Step, Int) -> Unit): DeviceScan {
        var i = 0
        fun step(s: Step) = onStep(s, (++i) * 100 / Step.values().size)

        step(Step.DEVICE)
        val patch = if (Build.VERSION.SDK_INT >= 23) Build.VERSION.SECURITY_PATCH.takeIf { it.isNotBlank() } else null

        step(Step.DISPLAY)
        val d = DisplayInfo.read(ctx)

        step(Step.CPU)
        val soc = if (Build.VERSION.SDK_INT >= 31) listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL).filter { it.isNotBlank() && it != Build.UNKNOWN }.joinToString(" ").takeIf { it.isNotBlank() } else null
        val hw = readCpuInfoHardware() ?: Build.HARDWARE.takeIf { it.isNotBlank() }
        val cores = Runtime.getRuntime().availableProcessors()
        val maxFreq = readMaxCpuFreqMHz()

        step(Step.GPU)
        val gpu = runCatching { probeGpu() }.getOrNull()

        step(Step.MEMORY)
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val st = StatFs(Environment.getDataDirectory().path)

        step(Step.BATTERY)
        val b = readBattery(ctx)
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val thermal = if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else null

        step(Step.GAME)
        val ff = pkgVersion(FF_PACKAGE)
        val ffMax = pkgVersion(FF_MAX_PACKAGE)

        step(Step.BENCH)
        val bench = runCatching { Benchmark.run(cores) }.getOrNull()

        return DeviceScan(
            timestamp = System.currentTimeMillis(),
            brand = Build.BRAND, manufacturer = Build.MANUFACTURER, model = Build.MODEL, device = Build.DEVICE,
            androidVersion = Build.VERSION.RELEASE, sdkInt = Build.VERSION.SDK_INT,
            securityPatch = patch.measured("Requires Android 6+"),
            widthPx = d.widthPx, heightPx = d.heightPx, densityDpi = d.densityDpi, stableDensityDpi = d.stableDensityDpi,
            xdpi = d.xdpi, ydpi = d.ydpi, refreshRateHz = d.refreshHz, supportedRefreshRates = d.supportedRefresh,
            socModel = soc.measured("Requires Android 12+"),
            cpuHardware = hw.measured("Not exposed by this phone"),
            cpuCores = cores, cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
            cpuMaxFreqMHz = maxFreq.measured("CPU frequency files are restricted on this phone"),
            gpuRenderer = gpu?.first.measured("GPU could not be queried"),
            gpuVendor = gpu?.second.measured("GPU could not be queried"),
            totalRamMb = mi.totalMem / 1048576, availRamMb = mi.availMem / 1048576, lowRamDevice = am.isLowRamDevice,
            totalStorageMb = st.totalBytes / 1048576, availStorageMb = st.availableBytes / 1048576,
            batteryPct = b.pct.measured("Battery level unavailable"),
            batteryTempC = b.tempC.measured("Battery temperature not reported"),
            batteryStatus = b.status.measured("Unavailable"),
            batteryHealth = b.health.measured("Unavailable"),
            thermalStatus = thermal.measured("Requires Android 10+"),
            freeFireInstalled = ff != null, freeFireMaxInstalled = ffMax != null,
            freeFireVersion = (ffMax ?: ff).measured("Free Fire not installed"),
            powerSaveMode = pm.isPowerSaveMode,
            benchmarkScore = bench?.score.measured("Benchmark failed"),
        )
    }

    private fun pkgVersion(pkg: String): String? = try {
        val pi = ctx.packageManager.getPackageInfo(pkg, 0)
        pi.versionName ?: "installed"
    } catch (e: PackageManager.NameNotFoundException) { null }

    private fun readCpuInfoHardware(): String? = runCatching {
        File("/proc/cpuinfo").readLines().firstOrNull { it.startsWith("Hardware") }?.substringAfter(":")?.trim()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun readMaxCpuFreqMHz(): Int? = runCatching {
        (0 until Runtime.getRuntime().availableProcessors()).mapNotNull { c ->
            runCatching { File("/sys/devices/system/cpu/cpu$c/cpufreq/cpuinfo_max_freq").readText().trim().toLong() / 1000 }.getOrNull()
        }.maxOrNull()?.toInt()
    }.getOrNull()

    /** Creates a 1x1 offscreen EGL context to read GL_RENDERER / GL_VENDOR. */
    private fun probeGpu(): Pair<String, String>? {
        val dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val ver = IntArray(2)
        if (!EGL14.eglInitialize(dpy, ver, 0, ver, 1)) return null
        try {
            val attribs = intArrayOf(EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE)
            val cfgs = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            if (!EGL14.eglChooseConfig(dpy, attribs, 0, cfgs, 0, 1, n, 0) || n[0] == 0) return null
            val ctxEgl = EGL14.eglCreateContext(dpy, cfgs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
            val surf = EGL14.eglCreatePbufferSurface(dpy, cfgs[0], intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
            EGL14.eglMakeCurrent(dpy, surf, surf, ctxEgl)
            val r = GLES20.glGetString(GLES20.GL_RENDERER)
            val v = GLES20.glGetString(GLES20.GL_VENDOR)
            EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(dpy, surf); EGL14.eglDestroyContext(dpy, ctxEgl)
            return if (r == null) null else r to (v ?: "")
        } finally { EGL14.eglTerminate(dpy) }
    }
}

data class BatteryInfo(val pct: Int?, val tempC: Float?, val status: String?, val health: String?, val charging: Boolean)

fun readBattery(ctx: Context): BatteryInfo {
    val i: Intent? = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    if (i == null) return BatteryInfo(null, null, null, null, false)
    val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val pct = if (level >= 0 && scale > 0) level * 100 / scale else null
    val t = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val temp = if (t != Int.MIN_VALUE && t > 0) t / 10f else null
    val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val status = when (st) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
        else -> null
    }
    val health = when (i.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
        else -> null
    }
    return BatteryInfo(pct, temp, status, health, st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL)
}

/** Display facts normalised to landscape (width >= height). */
data class DisplayInfo(
    val widthPx: Int, val heightPx: Int, val densityDpi: Int, val stableDensityDpi: Int,
    val xdpi: Float, val ydpi: Float, val refreshHz: Float, val supportedRefresh: List<Float>,
) {
    companion object {
        @Suppress("DEPRECATION")
        fun read(ctx: Context): DisplayInfo {
            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val display = wm.defaultDisplay
            val m = DisplayMetrics()
            display.getRealMetrics(m)
            val w = maxOf(m.widthPixels, m.heightPixels)
            val h = minOf(m.widthPixels, m.heightPixels)
            val modes = if (Build.VERSION.SDK_INT >= 23) display.supportedModes.map { it.refreshRate }.distinct().sorted() else listOf(display.refreshRate)
            val stable = if (Build.VERSION.SDK_INT >= 24) DisplayMetrics.DENSITY_DEVICE_STABLE else m.densityDpi
            return DisplayInfo(w, h, m.densityDpi, stable, m.xdpi, m.ydpi, display.refreshRate, modes)
        }
    }
}
