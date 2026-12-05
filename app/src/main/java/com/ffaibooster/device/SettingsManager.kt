package com.ffaibooster.device

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

enum class Rec { ON, OFF, OPTIONAL }

data class SettingItem(
    val id: String,
    val name: String, val nameBn: String,
    val current: String,
    val recommended: Rec,
    val recommendedValue: String,
    val reason: String, val reasonBn: String,
    val canApply: Boolean,
    val canRestore: Boolean,
    val essential: Boolean = false,
    val permissionIntent: Intent? = null, // grant/permission or manual settings page
    val manual: Boolean = false,
)

/**
 * Reads real Android settings and changes only the ones the OS allows apps to change
 * (with the user's permission). Previous values are saved so every change can be restored.
 * Essential functions (calls, Wi-Fi, mobile data, security) are read-only here.
 */
class SettingsManager(private val ctx: Context) {

    private val prefs = ctx.getSharedPreferences("settings_backup", Context.MODE_PRIVATE)
    private val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val cr = ctx.contentResolver

    fun canWriteSystem() = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx)
    fun hasDndAccess() = Build.VERSION.SDK_INT >= 23 && nm.isNotificationPolicyAccessGranted

    fun writeSettingsIntent() = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    fun dndAccessIntent() = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    private fun sysInt(key: String, def: Int) = runCatching { Settings.System.getInt(cr, key) }.getOrDefault(def)
    private fun globalFloat(key: String) = runCatching { Settings.Global.getFloat(cr, key) }.getOrNull()

    fun items(): List<SettingItem> {
        val list = mutableListOf<SettingItem>()
        val write = canWriteSystem()

        // Do Not Disturb (priority mode keeps starred calls/alarms per the user's own DND rules)
        val filter = if (Build.VERSION.SDK_INT >= 23) nm.currentInterruptionFilter else 1
        val dndOn = filter > NotificationManager.INTERRUPTION_FILTER_ALL
        list += SettingItem("dnd", "Do Not Disturb (Priority)", "বিরক্ত করবেন না (প্রায়োরিটি)",
            if (dndOn) "ON" else "OFF", Rec.ON, "Priority only",
            "Stops pop-ups during matches. Priority mode still allows the calls and alarms you allowed in your DND settings.",
            "ম্যাচে পপ-আপ বন্ধ রাখে। প্রায়োরিটি মোডে আপনার অনুমোদিত কল ও অ্যালার্ম আসবে।",
            canApply = hasDndAccess(), canRestore = prefs.contains("dnd"),
            permissionIntent = if (hasDndAccess()) null else dndAccessIntent())

        val autoB = sysInt(Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        list += SettingItem("autobright", "Auto-brightness", "অটো-ব্রাইটনেস", if (autoB) "ON" else "OFF", Rec.OFF, "OFF",
            "Prevents the screen dimming suddenly when your hand covers the light sensor mid-fight.",
            "ফাইটের সময় হাত সেন্সর ঢাকলে হঠাৎ স্ক্রিন কালো হওয়া রোধ করে।",
            canApply = write, canRestore = prefs.contains("autobright"), permissionIntent = if (write) null else writeSettingsIntent())

        val timeout = sysInt(Settings.System.SCREEN_OFF_TIMEOUT, 30000)
        list += SettingItem("timeout", "Screen timeout", "স্ক্রিন টাইমআউট", "${timeout / 1000}s", Rec.ON, "10 min",
            "Avoids the screen turning off while waiting in lobby or spectating.",
            "লবিতে বা দেখার সময় স্ক্রিন বন্ধ হওয়া রোধ করে।",
            canApply = write, canRestore = prefs.contains("timeout"), permissionIntent = if (write) null else writeSettingsIntent())

        val rot = sysInt(Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        list += SettingItem("rotate", "Auto-rotate", "অটো-রোটেট", if (rot) "ON" else "OFF", Rec.OPTIONAL, "Your choice",
            "Free Fire locks landscape itself; turning auto-rotate off stops accidental flips to the other landscape side.",
            "Free Fire নিজেই ল্যান্ডস্কেপ রাখে; অটো-রোটেট বন্ধ করলে উল্টো দিকে ঘুরে যাওয়া রোধ হয়।",
            canApply = write, canRestore = prefs.contains("rotate"), permissionIntent = if (write) null else writeSettingsIntent())

        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        list += SettingItem("saver", "Battery Saver", "ব্যাটারি সেভার", if (pm.isPowerSaveMode) "ON" else "OFF", Rec.OFF, "OFF (if battery > 30%)",
            "Battery Saver caps CPU/GPU speed and refresh rate.", "ব্যাটারি সেভার CPU/GPU গতি ও রিফ্রেশ রেট সীমিত করে।",
            canApply = false, canRestore = false, manual = true, permissionIntent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))

        val anim = globalFloat(Settings.Global.ANIMATOR_DURATION_SCALE)
        list += SettingItem("anim", "Animation scale", "অ্যানিমেশন স্কেল", anim?.let { "${it}x" } ?: "Not available", Rec.OPTIONAL, "0.5x",
            "Makes menus feel faster. Has no effect on in-game FPS. Change in Developer options (apps cannot change it).",
            "মেনু দ্রুত লাগে। গেমের FPS-এ প্রভাব নেই। ডেভেলপার অপশনে বদলান।",
            canApply = false, canRestore = false, manual = true, permissionIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))

        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val dataSaver = if (Build.VERSION.SDK_INT >= 24) cm.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED else false
        list += SettingItem("datasaver", "Data Saver", "ডেটা সেভার", if (dataSaver) "ON" else "OFF", Rec.OFF, "OFF or whitelist Free Fire",
            "Data Saver can delay game traffic when Free Fire is in background (e.g. during loading).", "ডেটা সেভার গেমের ডেটা আটকাতে পারে।",
            canApply = false, canRestore = false, manual = true, permissionIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS))

        list += SettingItem("refresh", "Display refresh rate", "ডিসপ্লে রিফ্রেশ রেট", "${DisplayInfo.read(ctx).refreshHz.toInt()} Hz", Rec.ON, "Highest / Adaptive",
            "Higher refresh = smoother aim. Apps cannot change the system setting.", "বেশি রিফ্রেশ = মসৃণ এইম। অ্যাপ এটি বদলাতে পারে না।",
            canApply = false, canRestore = false, manual = true, permissionIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS))

        // Essentials: always shown as read-only, never changed.
        list += SettingItem("wifi", "Wi-Fi / Mobile data", "ওয়াই-ফাই / মোবাইল ডেটা", "Unchanged", Rec.ON, "Keep ON",
            "Essential for online play — never turned off by this app.", "অনলাইন খেলার জন্য জরুরি — এই অ্যাপ কখনো বন্ধ করে না।",
            canApply = false, canRestore = false, essential = true)
        list += SettingItem("calls", "Calls & security", "কল ও নিরাপত্তা", "Unchanged", Rec.ON, "Keep ON",
            "Essential system functions are never changed.", "জরুরি সিস্টেম ফাংশন কখনো বদলানো হয় না।",
            canApply = false, canRestore = false, essential = true)
        return list
    }

    /** Apply the recommended value; saves the previous value first. Returns verified result. */
    fun apply(id: String): OpResult = runCatching {
        when (id) {
            "dnd" -> {
                if (!hasDndAccess()) return perm("Do Not Disturb", dndAccessIntent())
                if (!prefs.contains("dnd")) prefs.edit().putInt("dnd", nm.currentInterruptionFilter).apply()
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                verify("Do Not Disturb", nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            }
            "autobright" -> sys("Auto-brightness", "autobright", Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, 0)
            "timeout" -> sys("Screen timeout", "timeout", Settings.System.SCREEN_OFF_TIMEOUT, 600_000, 30000)
            "rotate" -> sys("Auto-rotate", "rotate", Settings.System.ACCELEROMETER_ROTATION, 0, 1)
            else -> OpResult(id, id, OpStatus.NOT_SUPPORTED, "Apps cannot change this setting.", "অ্যাপ এটি বদলাতে পারে না।")
        }
    }.getOrElse { OpResult(id, id, OpStatus.FAILED, it.message ?: "Error", it.message ?: "ত্রুটি") }

    fun restore(id: String): OpResult = runCatching {
        when (id) {
            "dnd" -> {
                if (!hasDndAccess()) return perm("Do Not Disturb", dndAccessIntent())
                val v = prefs.getInt("dnd", NotificationManager.INTERRUPTION_FILTER_ALL)
                nm.setInterruptionFilter(v); prefs.edit().remove("dnd").apply()
                verify("Do Not Disturb restored", nm.currentInterruptionFilter == v)
            }
            "autobright" -> sysRestore("Auto-brightness", "autobright", Settings.System.SCREEN_BRIGHTNESS_MODE)
            "timeout" -> sysRestore("Screen timeout", "timeout", Settings.System.SCREEN_OFF_TIMEOUT)
            "rotate" -> sysRestore("Auto-rotate", "rotate", Settings.System.ACCELEROMETER_ROTATION)
            "brightness" -> sysRestore("Brightness", "brightness", Settings.System.SCREEN_BRIGHTNESS)
            else -> OpResult(id, id, OpStatus.NOT_SUPPORTED, "Nothing to restore.", "রিস্টোর করার কিছু নেই।")
        }
    }.getOrElse { OpResult(id, id, OpStatus.FAILED, it.message ?: "Error", it.message ?: "ত্রুটি") }

    /** Sets brightness to a percentage (0..100) with auto-brightness off. Saves previous values. */
    fun setBrightnessPct(pct: Int): OpResult {
        if (!canWriteSystem()) return perm("Brightness", writeSettingsIntent())
        sys("Auto-brightness", "autobright", Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, 0)
        return sys("Brightness $pct%", "brightness", Settings.System.SCREEN_BRIGHTNESS, (pct.coerceIn(5, 100) * 255 / 100), 128)
    }

    fun restoreAll(): List<OpResult> = listOf("dnd", "autobright", "timeout", "rotate", "brightness").filter { prefs.contains(it) }.map { restore(it) }

    fun hasBackups() = listOf("dnd", "autobright", "timeout", "rotate", "brightness").any { prefs.contains(it) }

    private fun sys(title: String, key: String, setting: String, value: Int, def: Int): OpResult {
        if (!canWriteSystem()) return perm(title, writeSettingsIntent())
        if (!prefs.contains(key)) prefs.edit().putInt(key, sysInt(setting, def)).apply()
        Settings.System.putInt(cr, setting, value)
        return verify(title, sysInt(setting, -999) == value)
    }

    private fun sysRestore(title: String, key: String, setting: String): OpResult {
        if (!prefs.contains(key)) return OpResult(title, title, OpStatus.NOT_SUPPORTED, "No saved previous value.", "আগের মান সংরক্ষিত নেই।")
        if (!canWriteSystem()) return perm(title, writeSettingsIntent())
        val v = prefs.getInt(key, 0)
        Settings.System.putInt(cr, setting, v); prefs.edit().remove(key).apply()
        return verify("$title restored", sysInt(setting, -999) == v)
    }

    private fun verify(title: String, ok: Boolean) = if (ok)
        OpResult(title, title, OpStatus.SUCCESS, "Change confirmed by Android.", "Android পরিবর্তন নিশ্চিত করেছে।")
    else OpResult(title, title, OpStatus.FAILED, "Android did not keep the new value (the phone maker may block it).", "Android নতুন মান রাখেনি (কোম্পানি ব্লক করতে পারে)।")

    private fun perm(title: String, i: Intent) = OpResult(title, title, OpStatus.PERMISSION_REQUIRED,
        "Permission needed. Tap to open the permission page, allow FF AI BOOSTER, then try again.",
        "অনুমতি লাগবে। ট্যাপ করে অনুমতি দিন, তারপর আবার চেষ্টা করুন।", i)
}
