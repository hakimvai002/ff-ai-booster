package com.ffaibooster.device

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings

enum class OpStatus { SUCCESS, FAILED, NOT_SUPPORTED, PERMISSION_REQUIRED, MANUAL_ACTION_REQUIRED }

data class OpResult(
    val title: String,
    val titleBn: String,
    val status: OpStatus,
    val detail: String,
    val detailBn: String,
    val action: Intent? = null, // settings page to open for manual/permission cases
)

/**
 * Safe, verifiable optimizations only. Every action reports what was MEASURED afterwards.
 * No fake "RAM boost" numbers: if nothing measurable changed, we say so.
 */
class PhoneOptimizer(private val ctx: Context) {

    private val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun hasUsageAccess(): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29)
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        else @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Apps used in the last hour (requires Usage Access). */
    fun recentApps(): List<Pair<String, Long>>? {
        if (!hasUsageAccess()) return null
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 3_600_000, now) ?: return emptyList()
        val pm = ctx.packageManager
        return stats.filter { it.lastTimeUsed > now - 3_600_000 && it.packageName != ctx.packageName && it.totalTimeInForeground > 0 }
            .sortedByDescending { it.lastTimeUsed }
            .take(10)
            .map { s ->
                val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(s.packageName, 0)).toString() }.getOrDefault(s.packageName)
                label to s.totalTimeInForeground / 60000
            }
    }

    private fun availMb(): Long = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem / 1048576

    /** Asks Android to kill cached background processes of user apps. Measures RAM before/after. */
    fun trimBackground(): OpResult {
        val before = availMb()
        val pm = ctx.packageManager
        val launchable = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }.distinct()
            .filter { it != ctx.packageName && it != DeviceScanner.FF_PACKAGE && it != DeviceScanner.FF_MAX_PACKAGE }
            .filterNot { isEssential(it) }
        var asked = 0
        for (p in launchable) runCatching { am.killBackgroundProcesses(p); asked++ }
        Thread.sleep(1200)
        val after = availMb()
        val delta = after - before
        return if (asked == 0) OpResult("Close background apps", "ব্যাকগ্রাউন্ড অ্যাপ বন্ধ", OpStatus.FAILED,
            "Android did not accept the request.", "Android অনুরোধ গ্রহণ করেনি।")
        else OpResult("Close background apps", "ব্যাকগ্রাউন্ড অ্যাপ বন্ধ", OpStatus.SUCCESS,
            "Requested for $asked apps. Measured free RAM: $before → $after MB (${if (delta >= 0) "+" else ""}$delta MB). " +
                if (delta < 50) "Little change — Android already manages cached apps well; for more, close apps from Recents." else "",
            "$asked অ্যাপের জন্য অনুরোধ। মাপা ফাঁকা র‍্যাম: $before → $after MB (${if (delta >= 0) "+" else ""}$delta MB)। " +
                if (delta < 50) "সামান্য পরিবর্তন — Android নিজেই ক্যাশড অ্যাপ সামলায়; আরও চাইলে Recents থেকে বন্ধ করুন।" else "")
    }

    private fun isEssential(pkg: String): Boolean {
        val p = pkg.lowercase()
        return listOf("phone", "dialer", "telecom", "messag", "sms", "contacts", "launcher", "inputmethod", "keyboard",
            "systemui", "settings", "security", "bluetooth", "nfc", "wallet", "clock", "alarm", "deskclock").any { p.contains(it) }
    }

    fun clearOwnCache(): OpResult {
        val before = dirSize(ctx.cacheDir)
        ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        val after = dirSize(ctx.cacheDir)
        return OpResult("Clear FF AI BOOSTER cache", "এই অ্যাপের ক্যাশ মুছুন", if (after <= before) OpStatus.SUCCESS else OpStatus.FAILED,
            "Freed ${(before - after) / 1024} KB (verified).", "${(before - after) / 1024} KB মুক্ত (যাচাইকৃত)।")
    }

    fun storageCheck(availMb: Long, totalMb: Long): OpResult {
        val pct = if (totalMb > 0) availMb * 100 / totalMb else 100
        return if (pct >= 15) OpResult("Storage", "স্টোরেজ", OpStatus.SUCCESS, "$pct% free ($availMb MB). No cleanup needed.", "$pct% ফাঁকা ($availMb MB)। পরিষ্কারের দরকার নেই।")
        else OpResult("Storage", "স্টোরেজ", OpStatus.MANUAL_ACTION_REQUIRED,
            "Only $pct% free. Delete large videos/unused apps. Other apps' caches can only be cleared by you in Settings (Android blocks apps from doing it).",
            "মাত্র $pct% ফাঁকা। বড় ভিডিও/অপ্রয়োজনীয় অ্যাপ মুছুন। অন্য অ্যাপের ক্যাশ শুধু আপনি সেটিংস থেকে মুছতে পারবেন।",
            Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
    }

    fun batterySaverCheck(powerSave: Boolean): OpResult = if (!powerSave)
        OpResult("Battery Saver", "ব্যাটারি সেভার", OpStatus.SUCCESS, "OFF — CPU is not limited.", "বন্ধ — CPU সীমিত নয়।")
    else OpResult("Battery Saver", "ব্যাটারি সেভার", OpStatus.MANUAL_ACTION_REQUIRED,
        "ON — it lowers game performance. Apps cannot switch it off; turn it off in Settings if your battery allows.",
        "চালু — গেম পারফরম্যান্স কমায়। অ্যাপ এটি বন্ধ করতে পারে না; ব্যাটারি থাকলে সেটিংস থেকে বন্ধ করুন।",
        Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))

    fun thermalCheck(status: Int?, tempC: Float?): OpResult = when {
        status == null && tempC == null -> OpResult("Temperature", "তাপমাত্রা", OpStatus.NOT_SUPPORTED, "This phone does not report thermal data.", "এই ফোন তাপের তথ্য দেয় না।")
        (status ?: 0) >= 2 || (tempC ?: 0f) >= 42f -> OpResult("Temperature", "তাপমাত্রা", OpStatus.MANUAL_ACTION_REQUIRED,
            "Phone is warm (${tempC ?: "?"}°C, ${LiveMonitor.thermalLabel(status)}). Let it cool, remove the case, unplug the charger.",
            "ফোন গরম (${tempC ?: "?"}°C)। ঠান্ডা হতে দিন, কভার খুলুন, চার্জার খুলুন।")
        else -> OpResult("Temperature", "তাপমাত্রা", OpStatus.SUCCESS, "Normal (${tempC ?: "?"}°C).", "স্বাভাবিক (${tempC ?: "?"}°C)।")
    }

    fun usageAccessCheck(): OpResult = if (hasUsageAccess()) {
        val apps = recentApps().orEmpty()
        OpResult("Background apps (last hour)", "ব্যাকগ্রাউন্ড অ্যাপ (গত ১ ঘণ্টা)", OpStatus.SUCCESS,
            if (apps.isEmpty()) "No other apps used recently." else apps.joinToString { "${it.first} (${it.second} min)" } + ". Swipe away the ones you don't need in Recents.",
            if (apps.isEmpty()) "সম্প্রতি অন্য অ্যাপ ব্যবহার হয়নি।" else apps.joinToString { "${it.first} (${it.second} মি.)" } + "। অপ্রয়োজনীয়গুলো Recents থেকে সরান।")
    } else OpResult("Background apps (last hour)", "ব্যাকগ্রাউন্ড অ্যাপ", OpStatus.PERMISSION_REQUIRED,
        "Grant Usage Access so the app can list which apps ran recently. It is used only on this phone.",
        "কোন অ্যাপ চলেছে দেখতে Usage Access দিন। শুধু এই ফোনেই ব্যবহার হয়।",
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

    fun gameModeCheck(): OpResult {
        val launcher = OemGameLauncher.find(ctx)
        return if (launcher != null) OpResult("Manufacturer game mode", "কোম্পানির গেম মোড", OpStatus.MANUAL_ACTION_REQUIRED,
            "${launcher.name} found. Open it and add Free Fire for the maker's performance mode.",
            "${launcher.name} পাওয়া গেছে। খুলে Free Fire যোগ করুন।", launcher.intent)
        else OpResult("Manufacturer game mode", "কোম্পানির গেম মোড", OpStatus.NOT_SUPPORTED,
            "No known game launcher detected on this phone.", "এই ফোনে পরিচিত গেম লঞ্চার পাওয়া যায়নি।")
    }

    private fun dirSize(f: java.io.File): Long = if (f.isFile) f.length() else f.listFiles()?.sumOf { dirSize(it) } ?: 0
}

/** Known OEM game launchers. Opened only if installed. */
object OemGameLauncher {
    data class Found(val name: String, val intent: Intent)

    private val candidates = listOf(
        "Samsung Game Launcher" to "com.samsung.android.game.gamehome",
        "Xiaomi Game Turbo" to "com.xiaomi.migameservice",
        "Xiaomi Game Turbo" to "com.miui.securitycenter",
        "Realme/OPPO Game Space" to "com.coloros.gamespace",
        "OPPO Game Space" to "com.oplus.games",
        "Vivo Ultra Game Mode" to "com.vivo.gamewatch",
        "OnePlus Games" to "com.oneplus.gamespace",
        "Infinix/Tecno Game Space" to "com.transsion.gamemode",
        "Moto Gametime" to "com.motorola.gamemode",
        "ASUS Game Genie" to "com.asus.gamewidget",
    )

    fun find(ctx: Context): Found? {
        val pm = ctx.packageManager
        for ((name, pkg) in candidates) {
            val i = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (i != null && pkg != "com.miui.securitycenter") return Found(name, i)
            if (pkg == "com.miui.securitycenter" && isInstalled(pm, pkg)) {
                // Game Turbo has no public launcher; open Security app
                if (i != null) return Found(name, i)
            }
        }
        return null
    }

    private fun isInstalled(pm: PackageManager, p: String) = runCatching { pm.getPackageInfo(p, 0); true }.getOrDefault(false)
}
