package com.ffaibooster.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ffaibooster.device.*
import com.ffaibooster.engine.*
import com.ffaibooster.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

private fun open(ctx: android.content.Context, i: Intent) {
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

// ============================ GRAPHICS & FPS ============================
@Composable
fun GraphicsScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Graphics & FPS Optimizer", "গ্রাফিক্স ও FPS অপটিমাইজার")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val primary = GraphicsEngine.primaryProfile(vm.perf!!, s)
    GraphicsEngine.Profile.values().forEach { p ->
        val r = GraphicsEngine.recommend(p, s)
        GCard(highlight = p == primary) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(vm.t(p.label), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (p == primary) Tag(vm.t("RECOMMENDED", "সুপারিশকৃত"), Neon)
            }
            KV(vm.t("Graphics", "গ্রাফিক্স"), r.graphics)
            KV(vm.t("High FPS", "হাই FPS"), if (r.highFps) "ON" else "OFF", vm.t(r.fpsNote))
            KV(vm.t("Display refresh", "ডিসপ্লে রিফ্রেশ"), "", vm.t(r.refreshRec))
            Hint(vm.t(r.why))
        }
    }
    GCard {
        Body(vm.t("Apply in Free Fire → Settings → Basic → Graphics / High FPS.", "Free Fire → সেটিংস → বেসিক → গ্রাফিক্স / হাই FPS-এ প্রয়োগ করুন।"))
        Hint(vm.t("FF AI BOOSTER never modifies game files or unlocks hidden FPS. Only options Free Fire shows for your phone can be used.",
            "FF AI BOOSTER গেমের ফাইল বদলায় না বা লুকানো FPS আনলক করে না। শুধু Free Fire যা দেখায় তাই ব্যবহার করা যায়।"))
        val ctx = LocalContext.current
        OutlinedButton(onClick = { open(ctx, Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)) }) { Text(vm.t("Open display settings", "ডিসপ্লে সেটিংস খুলুন")) }
    }
}

// ============================ PHONE OPTIMIZER ============================
@Composable
fun OptimizerScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("One-Tap Phone Optimizer", "ওয়ান-ট্যাপ ফোন অপটিমাইজার")) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var results by remember { mutableStateOf<List<OpResult>>(emptyList()) }
    var running by remember { mutableStateOf(false) }
    GCard(highlight = true) {
        Body(vm.t("Runs only safe actions and verifies each one. No fake RAM boost numbers — you see exactly what Android measured.",
            "শুধু নিরাপদ কাজ করে এবং প্রতিটি যাচাই করে। কোনো ভুয়া র‍্যাম বুস্ট নেই — Android যা মেপেছে তাই দেখবেন।"))
        PrimaryButton(if (running) vm.t("OPTIMIZING…", "অপটিমাইজ হচ্ছে…") else vm.t("OPTIMIZE NOW", "এখনই অপটিমাইজ"), enabled = !running) {
            running = true
            scope.launch {
                results = withContext(Dispatchers.IO) {
                    val o = PhoneOptimizer(ctx)
                    val live = LiveMonitor.sample(ctx)
                    listOf(
                        o.trimBackground(),
                        o.usageAccessCheck(),
                        o.storageCheck(live.availStorageMb, vm.scan?.totalStorageMb ?: 0),
                        o.clearOwnCache(),
                        o.batterySaverCheck(live.powerSave),
                        o.thermalCheck(live.thermalStatus, live.batteryTempC),
                        o.gameModeCheck(),
                    )
                }
                running = false
            }
        }
    }
    results.forEach { ResultRow(vm, it) { i -> open(ctx, i) } }
    if (results.isNotEmpty()) GCard {
        SectionTitle(vm.t("Recommended performance settings", "সুপারিশকৃত পারফরম্যান্স সেটিংস"))
        TextButton(onClick = { vm.go(Screen.SETTINGS_MGR) }) { Text(vm.t("Smart ON/OFF Settings →", "স্মার্ট অন/অফ সেটিংস →")) }
        TextButton(onClick = { vm.go(Screen.GRAPHICS) }) { Text(vm.t("Graphics & FPS →", "গ্রাফিক্স ও FPS →")) }
    }
}

// ============================ ULTIMATE GAMING MODE ============================
@Composable
fun GamingModeScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Ultimate Gaming Mode", "আল্টিমেট গেমিং মোড")) {
    val ctx = LocalContext.current
    val sm = remember { SettingsManager(ctx) }
    val opt = remember { PhoneOptimizer(ctx) }
    var running by remember { mutableStateOf(GamingModeService.running) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { vm.startLive() }
    DisposableEffect(Unit) { onDispose { vm.stopLive() } }
    LaunchedEffect(vm.live) { running = GamingModeService.running; tick++ }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val scan = vm.scan
    val plan = scan?.let { GraphicsEngine.batteryPlan(GraphicsEngine.recommendBatteryMode(it, vm.live?.batteryPct, vm.live?.batteryTempC, vm.live?.thermalStatus), it) }

    Text(vm.t("ONE-TAP ULTIMATE GAMING MODE", "ওয়ান-ট্যাপ আল্টিমেট গেমিং মোড"), fontWeight = FontWeight.Black, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
    GCard(highlight = true) {
        KV(vm.t("Status", "অবস্থা"), if (running) "ON" else "OFF", valueColor = if (running) Ok else MaterialTheme.colorScheme.onSurface)
        PrimaryButton(if (running) vm.t("TURN OFF & RESTORE", "বন্ধ ও রিস্টোর") else vm.t("ENABLE GAMING MODE", "গেমিং মোড চালু")) {
            if (running) GamingModeService.stop(ctx) else {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                GamingModeService.start(ctx, plan?.brightnessPct)
            }
        }
        if (GamingModeService.lastStatus.isNotBlank()) Hint(GamingModeService.lastStatus)
    }
    GCard {
        SectionTitle(vm.t("What it does", "কী করে"))
        listOf(
            Txt("Turns on Do Not Disturb (Priority) — your allowed calls and alarms still come through.", "ডু নট ডিস্টার্ব (প্রায়োরিটি) চালু — অনুমোদিত কল ও অ্যালার্ম আসবে।"),
            Txt("Keeps the screen on longer and sets brightness for your battery plan.", "স্ক্রিন বেশিক্ষণ চালু রাখে ও ব্যাটারি প্ল্যান অনুযায়ী ব্রাইটনেস দেয়।"),
            Txt("Shows live temperature, battery and free RAM in a notification; warns when hot.", "নোটিফিকেশনে লাইভ তাপ, ব্যাটারি ও ফাঁকা র‍্যাম দেখায়; গরম হলে সতর্ক করে।"),
            Txt("Restores every changed setting when you turn it off, or 60 s after Free Fire closes (needs Usage Access).", "বন্ধ করলে, বা Free Fire বন্ধের ৬০ সেকেন্ড পর সব রিস্টোর করে (Usage Access লাগবে)।"),
            Txt("Never touches calls, Wi-Fi, mobile data or security. It cannot reserve CPU/GPU for one app — Android doesn't allow that.", "কল, ওয়াই-ফাই, ডেটা বা নিরাপত্তায় হাত দেয় না। কোনো অ্যাপের জন্য CPU/GPU রিজার্ভ করা যায় না — Android অনুমতি দেয় না।"),
        ).forEach { Body("• " + vm.t(it)) }
    }
    GCard {
        SectionTitle(vm.t("Permissions", "অনুমতি"))
        key(tick) {
            PermRow(vm, vm.t("Do Not Disturb access", "ডু নট ডিস্টার্ব অনুমতি"), sm.hasDndAccess()) { open(ctx, sm.dndAccessIntent()) }
            PermRow(vm, vm.t("Modify system settings", "সিস্টেম সেটিংস পরিবর্তন"), sm.canWriteSystem()) { open(ctx, sm.writeSettingsIntent()) }
            PermRow(vm, vm.t("Usage Access (auto-restore when game closes)", "Usage Access (গেম বন্ধে অটো-রিস্টোর)"), opt.hasUsageAccess()) { open(ctx, Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        }
        Hint(vm.t("Without a permission, that part is skipped and shown as PERMISSION REQUIRED.", "অনুমতি না দিলে সেই অংশ বাদ যায় এবং \"অনুমতি লাগবে\" দেখায়।"))
    }
    if (scan != null && plan != null) GCard {
        SectionTitle(vm.t("Recommended for right now", "এই মুহূর্তের জন্য সুপারিশ"))
        val g = GraphicsEngine.recommend(GraphicsEngine.primaryProfile(vm.perf!!, scan), scan)
        KV(vm.t("Graphics / FPS", "গ্রাফিক্স / FPS"), "${g.graphics} / ${if (g.highFps) "High" else "Normal"}")
        KV(vm.t("Refresh rate", "রিফ্রেশ রেট"), "${plan.refreshHz} Hz")
        KV(vm.t("Battery plan", "ব্যাটারি প্ল্যান"), vm.t(plan.mode.label))
        vm.live?.let { l ->
            KV(vm.t("Temperature", "তাপমাত্রা"), l.batteryTempC?.let { "%.1f °C".format(it) } ?: vm.t("Not available", "পাওয়া যায়নি"))
            KV(vm.t("Free RAM", "ফাঁকা র‍্যাম"), "${l.availRamMb} MB")
        }
    }
    OemGameLauncher.find(ctx)?.let { f ->
        GCard {
            KV(vm.t("Manufacturer gaming mode", "কোম্পানির গেমিং মোড"), f.name)
            Button(onClick = { open(ctx, f.intent) }) { Text(vm.t("Open ", "খুলুন: ") + f.name) }
        }
    }
    val launch = remember { ctx.packageManager.getLaunchIntentForPackage(DeviceScanner.FF_MAX_PACKAGE) ?: ctx.packageManager.getLaunchIntentForPackage(DeviceScanner.FF_PACKAGE) }
    if (launch != null) OutlinedButton(onClick = { open(ctx, launch) }, modifier = Modifier.fillMaxWidth()) { Text(vm.t("Launch Free Fire", "Free Fire চালু করুন")) }
}

@Composable
private fun PermRow(vm: AppViewModel, label: String, granted: Boolean, onGrant: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        if (granted) Tag(vm.t("GRANTED", "দেওয়া আছে"), Ok) else TextButton(onClick = onGrant) { Text(vm.t("Grant", "অনুমতি দিন")) }
    }
}

// ============================ BATTERY OPTIMIZER ============================
@Composable
fun BatteryScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("AI Battery Optimizer", "AI ব্যাটারি অপটিমাইজার")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val ctx = LocalContext.current
    val sm = remember { SettingsManager(ctx) }
    var result by remember { mutableStateOf<OpResult?>(null) }
    LaunchedEffect(Unit) { vm.startLive() }
    DisposableEffect(Unit) { onDispose { vm.stopLive() } }
    val l = vm.live
    val rec = GraphicsEngine.recommendBatteryMode(s, l?.batteryPct, l?.batteryTempC, l?.thermalStatus)
    GCard {
        KV(vm.t("Battery", "ব্যাটারি"), l?.batteryPct?.let { "$it%" } ?: "…")
        KV(vm.t("Temperature", "তাপমাত্রা"), l?.batteryTempC?.let { "%.1f °C".format(it) } ?: vm.t("Not available", "পাওয়া যায়নি"))
        KV(vm.t("Charging", "চার্জিং"), if (l?.charging == true) vm.t("Yes", "হ্যাঁ") else vm.t("No", "না"))
        KV(vm.t("Battery health (Android)", "ব্যাটারি হেলথ"), s.batteryHealth.orNull() ?: vm.t("Not available", "পাওয়া যায়নি"))
        Hint(vm.t("Software cannot restore a worn battery's capacity. These modes only reduce drain and heat.", "সফটওয়্যার পুরনো ব্যাটারির ক্ষমতা ফেরাতে পারে না। এই মোডগুলো শুধু খরচ ও তাপ কমায়।"))
    }
    GraphicsEngine.BatteryMode.values().forEach { m ->
        val p = GraphicsEngine.batteryPlan(m, s)
        GCard(highlight = m == rec) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(vm.t(m.label), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (m == rec) Tag(vm.t("RECOMMENDED NOW", "এখন সুপারিশকৃত"), Neon)
            }
            KV(vm.t("Brightness", "ব্রাইটনেস"), "${p.brightnessPct}%")
            KV("FPS", vm.t(p.fps))
            KV(vm.t("Graphics", "গ্রাফিক্স"), p.graphics)
            KV(vm.t("Refresh rate", "রিফ্রেশ রেট"), "${p.refreshHz} Hz")
            KV(vm.t("Background", "ব্যাকগ্রাউন্ড"), "", vm.t(p.background))
            Hint(vm.t(p.why))
            OutlinedButton(onClick = { result = sm.setBrightnessPct(p.brightnessPct) }) { Text(vm.t("Apply brightness", "ব্রাইটনেস প্রয়োগ")) }
        }
    }
    result?.let { ResultRow(vm, it) { i -> open(ctx, i) } }
    if (sm.hasBackups()) OutlinedButton(onClick = { result = sm.restore("brightness").also { sm.restore("autobright") } }) { Text(vm.t("Restore previous brightness", "আগের ব্রাইটনেস ফেরান")) }
}

// ============================ SMART ON/OFF SETTINGS ============================
@Composable
fun SettingsMgrScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Smart ON/OFF Settings", "স্মার্ট অন/অফ সেটিংস")) {
    val ctx = LocalContext.current
    val sm = remember { SettingsManager(ctx) }
    var tick by remember { mutableStateOf(0) }
    var last by remember { mutableStateOf<OpResult?>(null) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick++ }
        lifecycle.lifecycle.addObserver(obs); onDispose { lifecycle.lifecycle.removeObserver(obs) }
    }
    Hint(vm.t("Changes are made only when Android allows it and you tap Apply. Previous values are saved for Restore.",
        "Android অনুমতি দিলে এবং আপনি Apply চাপলেই পরিবর্তন হয়। রিস্টোরের জন্য আগের মান সেভ থাকে।"))
    last?.let { ResultRow(vm, it) { i -> open(ctx, i) } }
    key(tick) {
        sm.items().forEach { it ->
            GCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(vm.t(it.name, it.nameBn), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Tag(when (it.recommended) { Rec.ON -> "ON"; Rec.OFF -> "OFF"; Rec.OPTIONAL -> vm.t("OPTIONAL", "ঐচ্ছিক") },
                        when (it.recommended) { Rec.ON -> Ok; Rec.OFF -> Warn; Rec.OPTIONAL -> Cyan })
                }
                KV(vm.t("Current", "বর্তমান"), it.current)
                KV(vm.t("Recommended", "সুপারিশ"), it.recommendedValue)
                Hint(vm.t(it.reason, it.reasonBn))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        it.essential -> Tag(vm.t("PROTECTED — never changed", "সুরক্ষিত — কখনো বদলায় না"), Ok)
                        it.canApply -> Button(onClick = { last = sm.apply(it.id); tick++ }) { Text(vm.t("Apply", "প্রয়োগ")) }
                        it.manual -> OutlinedButton(onClick = { it.permissionIntent?.let { i -> open(ctx, i) } }) { Text(vm.t("Open settings (manual)", "সেটিংস খুলুন (ম্যানুয়াল)")) }
                        it.permissionIntent != null -> OutlinedButton(onClick = { open(ctx, it.permissionIntent) }) { Text(vm.t("Grant permission", "অনুমতি দিন")) }
                    }
                    if (it.canRestore) OutlinedButton(onClick = { last = sm.restore(it.id); tick++ }) { Text(vm.t("Restore", "রিস্টোর")) }
                }
            }
        }
    }
}

// ============================ LIVE PERFORMANCE ============================
@Composable
fun LiveScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Live Performance Monitor", "লাইভ পারফরম্যান্স মনিটর")) {
    LaunchedEffect(Unit) { vm.startLive() }
    DisposableEffect(Unit) { onDispose { vm.stopLive() } }
    val l = vm.live
    val na = vm.t("Not available", "পাওয়া যায়নি")
    if (l == null) { CircularProgressIndicator(); return@ScreenScaffold }
    GCard(highlight = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            BigValue("${l.availRamMb}", vm.t("MB RAM free", "MB র‍্যাম ফাঁকা"))
            BigValue(l.batteryTempC?.let { "%.1f°".format(it) } ?: "—", vm.t("Battery °C", "ব্যাটারি °C"))
            BigValue(l.batteryPct?.let { "$it%" } ?: "—", vm.t("Battery", "ব্যাটারি"))
        }
        LinearProgressIndicator(progress = { l.usedRamPct / 100f }, modifier = Modifier.fillMaxWidth())
        Hint(vm.t("RAM used ${l.usedRamPct}% of ${l.totalRamMb} MB", "র‍্যাম ব্যবহৃত ${l.usedRamPct}% (${l.totalRamMb} MB)"))
    }
    GCard {
        KV(vm.t("Thermal status", "থার্মাল অবস্থা"), LiveMonitor.thermalLabel(l.thermalStatus))
        KV(vm.t("Thermal headroom", "থার্মাল হেডরুম"), l.thermalHeadroom?.let { "%.0f%% of throttle point".format(it * 100) } ?: na)
        KV(vm.t("CPU core clocks", "CPU কোর ক্লক"), if (l.cpuCurFreqMHz.all { it == null }) na else l.cpuCurFreqMHz.joinToString(" ") { it?.toString() ?: "–" } + " MHz",
            if (l.cpuCurFreqMHz.all { it == null }) vm.t("This phone restricts CPU frequency files.", "এই ফোন CPU ফ্রিকোয়েন্সি ফাইল সীমিত করে।") else null)
        KV(vm.t("CPU usage %", "CPU ব্যবহার %"), na, vm.t("Android 8+ blocks apps from reading system-wide CPU usage.", "Android 8+ সিস্টেম-ব্যাপী CPU ব্যবহার পড়তে দেয় না।"))
        KV(vm.t("Storage free", "ফাঁকা স্টোরেজ"), "%.1f GB".format(l.availStorageMb / 1024.0))
        KV(vm.t("Refresh rate", "রিফ্রেশ রেট"), "${l.refreshHz.toInt()} Hz")
        KV(vm.t("Game FPS", "গেম FPS"), na, vm.t("Another app's FPS cannot be measured reliably without root, so it is not shown rather than guessed. Use Free Fire's own FPS display if available.",
            "রুট ছাড়া অন্য অ্যাপের FPS নির্ভরযোগ্যভাবে মাপা যায় না, তাই অনুমান না করে দেখানো হয় না।"))
        KV(vm.t("Battery Saver", "ব্যাটারি সেভার"), if (l.powerSave) "ON" else "OFF")
    }
    // ---- before / after ----
    val base = vm.store.baseline.also { vm.version }?.let { runCatching { JSONObject(it) }.getOrNull() }
    GCard {
        SectionTitle(vm.t("Before / after comparison", "আগে / পরে তুলনা"))
        Hint(vm.t("Record a baseline, run the Optimizer or Gaming Mode, then compare with real measurements.", "বেসলাইন রেকর্ড করুন, অপটিমাইজার/গেমিং মোড চালান, তারপর আসল মাপে তুলনা করুন।"))
        Button(onClick = {
            vm.store.baseline = JSONObject().put("t", l.time).put("ram", l.availRamMb).put("temp", (l.batteryTempC ?: -1f).toDouble())
                .put("batt", l.batteryPct ?: -1).put("st", l.availStorageMb).toString(); vm.bump()
        }) { Text(vm.t("Record baseline now", "এখন বেসলাইন রেকর্ড")) }
        if (base != null) {
            Hint(vm.t("Baseline: ", "বেসলাইন: ") + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(base.getLong("t"))))
            fun d(a: Double, b: Double, unit: String) = "%.1f → %.1f %s (%+.1f)".format(a, b, unit, b - a)
            KV(vm.t("Free RAM", "ফাঁকা র‍্যাম"), d(base.getLong("ram").toDouble(), l.availRamMb.toDouble(), "MB"))
            if (base.getDouble("temp") > 0 && l.batteryTempC != null) KV(vm.t("Temperature", "তাপমাত্রা"), d(base.getDouble("temp"), l.batteryTempC.toDouble(), "°C"))
            if (base.getInt("batt") >= 0 && l.batteryPct != null) KV(vm.t("Battery", "ব্যাটারি"), d(base.getInt("batt").toDouble(), l.batteryPct.toDouble(), "%"))
            KV(vm.t("Free storage", "ফাঁকা স্টোরেজ"), d(base.getLong("st").toDouble(), l.availStorageMb.toDouble(), "MB"))
        }
    }
}

// ============================ PROFILES ============================
@Composable
fun ProfilesScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("My Gaming Profiles", "আমার গেমিং প্রোফাইল")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val perf = vm.perf!!
    val list = vm.profiles()
    var renaming by remember { mutableStateOf<com.ffaibooster.data.GamingProfile?>(null) }
    var cmpA by remember { mutableStateOf<String?>(null) }
    var cmpB by remember { mutableStateOf<String?>(null) }

    GCard(highlight = true) {
        SectionTitle(vm.t("AI-generated setups", "AI তৈরি সেটআপ"))
        Hint(vm.t("Tap Save to keep any of these as a profile. The primary one is on your Result screen.", "যেকোনোটি প্রোফাইল হিসেবে রাখতে সেভ চাপুন।"))
        ProfileGenerator.allSetups(perf).forEach { st ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(vm.t(st.name), fontWeight = FontWeight.SemiBold); Hint(vm.t(st.description)) }
                TextButton(onClick = {
                    val base = SensitivityEngine.generate(SensitivityEngine.Inputs(s, perf, st.layout, st.style))
                    vm.saveCurrentAsProfile(st.name.en, st.layout, SensitivityEngine.applyOffsets(base, vm.offsets(st.layout)),
                        HudEngine.generate(s, st.layout, st.style), GraphicsEngine.recommend(st.graphics, s))
                }) { Text(vm.t("Save", "সেভ")) }
            }
        }
        Hint(vm.t("Quick saves:", "দ্রুত সেভ:"))
        FlowRowCompat(listOf("Headshot Practice", "Battery Saving", "Ultimate Gaming Mode"), 2) { n ->
            OutlinedButton(onClick = { vm.saveCurrentAsProfile(n) }) { Text(n) }
        }
    }

    SectionTitle(vm.t("Saved profiles", "সেভ করা প্রোফাইল") + " (${list.size})")
    if (list.isEmpty()) Hint(vm.t("No saved profiles yet.", "এখনও কোনো প্রোফাইল নেই।"))
    list.sortedByDescending { it.created }.forEach { p ->
        GCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Tag(vm.t(p.layout.label), Cyan)
            }
            Hint(SensKey.values().joinToString(" · ") { "${vm.t(it.label)} ${p.sens[it]}" })
            Hint("${p.graphics} · ${if (p.highFps) "High FPS" else "Normal FPS"} · DPI ${p.dpi ?: "-"} · " + DateFormat.getDateInstance(DateFormat.SHORT).format(Date(p.created)))
            FlowRowCompat(listOf(0, 1, 2, 3), 4) { i ->
                when (i) {
                    0 -> TextButton(onClick = { vm.loadProfile(p) }) { Text(vm.t("Restore", "রিস্টোর")) }
                    1 -> TextButton(onClick = { renaming = p }) { Text(vm.t("Rename", "নাম বদল")) }
                    2 -> TextButton(onClick = { vm.loadProfile(p); vm.go(Screen.HUD) }) { Text(vm.t("Edit", "এডিট")) }
                    else -> TextButton(onClick = { vm.deleteProfile(p) }) { Text(vm.t("Delete", "মুছুন"), color = Bad) }
                }
            }
        }
    }

    if (list.size >= 2) {
        SectionTitle(vm.t("Compare", "তুলনা"))
        GCard {
            Hint("A:"); FlowRowCompat(list, 2) { p -> FilterChip(selected = cmpA == p.id, onClick = { cmpA = p.id }, label = { Text(p.name, maxLines = 1) }) }
            Hint("B:"); FlowRowCompat(list, 2) { p -> FilterChip(selected = cmpB == p.id, onClick = { cmpB = p.id }, label = { Text(p.name, maxLines = 1) }) }
            val a = list.firstOrNull { it.id == cmpA }; val b = list.firstOrNull { it.id == cmpB }
            if (a != null && b != null) {
                SensKey.values().forEach { k -> KV(vm.t(k.label), "${a.sens[k]}  vs  ${b.sens[k]}", valueColor = if (a.sens[k] != b.sens[k]) Neon else androidx.compose.ui.graphics.Color.Unspecified) }
                KV(vm.t("Layout", "লেআউট"), "${vm.t(a.layout.label)}  vs  ${vm.t(b.layout.label)}")
                KV(vm.t("Graphics", "গ্রাফিক্স"), "${a.graphics}  vs  ${b.graphics}")
                val fa = a.hud.button("fire"); val fb = b.hud.button("fire")
                if (fa != null && fb != null) KV(vm.t("Fire Button", "ফায়ার বাটন"), "%.0f mm  vs  %.0f mm".format(fa.sizeMm, fb.sizeMm))
            }
        }
    }

    renaming?.let { p ->
        var name by remember(p.id) { mutableStateOf(p.name) }
        AlertDialog(onDismissRequest = { renaming = null },
            title = { Text(vm.t("Rename profile", "প্রোফাইলের নাম বদল")) },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { vm.renameProfile(p, name.trim()); renaming = null }) { Text(vm.t("Save", "সেভ")) } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(vm.t("Cancel", "বাতিল")) } })
    }
}

// ============================ ASSISTANT ============================
@Composable
fun AssistantScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("AI Gaming Assistant", "AI গেমিং অ্যাসিস্ট্যান্ট")) {
    val ctx = LocalContext.current
    val msgs = remember { mutableStateListOf<Pair<Boolean, String>>() }
    var q by remember { mutableStateOf("") }
    fun ask(text: String) {
        if (text.isBlank()) return
        msgs += true to text
        val live = runCatching { LiveMonitor.sample(ctx) }.getOrNull()
        val c = AssistantEngine.Context(vm.scan, vm.perf, vm.sens(), vm.hud(), vm.feedback(), live?.batteryTempC, live?.availRamMb)
        msgs += false to vm.t(AssistantEngine.answer(text, c))
        q = ""
    }
    Hint(vm.t("Offline assistant: answers are generated on your phone from your scan, settings and feedback. No internet needed.",
        "অফলাইন অ্যাসিস্ট্যান্ট: আপনার স্ক্যান, সেটিংস ও ফিডব্যাক থেকে ফোনেই উত্তর তৈরি হয়। ইন্টারনেট লাগে না।"))
    val suggestions = listOf(
        Txt("Which sensitivity is suitable for my phone?", "আমার ফোনের জন্য কোন সেনসিটিভিটি?"),
        Txt("Why is my aim going above the head?", "আমার এইম মাথার উপরে যায় কেন?"),
        Txt("Why is my drag headshot not working?", "ড্র্যাগ হেডশট হচ্ছে না কেন?"),
        Txt("Which Fire Button size should I use?", "কোন ফায়ার বাটন সাইজ?"),
        Txt("Which HUD is better for my phone?", "আমার ফোনে কোন HUD ভালো?"),
        Txt("Why is my game lagging?", "গেম ল্যাগ করে কেন?"),
        Txt("Which graphics option should I use?", "কোন গ্রাফিক্স ব্যবহার করব?"),
        Txt("How can I improve close-range headshots?", "ক্লোজ-রেঞ্জ হেডশট কীভাবে বাড়াব?"),
    )
    if (msgs.isEmpty()) suggestions.forEach { s -> OutlinedButton(onClick = { ask(vm.t(s)) }, modifier = Modifier.fillMaxWidth()) { Text(vm.t(s)) } }
    msgs.forEach { (user, text) ->
        Box(Modifier.fillMaxWidth(), contentAlignment = if (user) Alignment.CenterEnd else Alignment.CenterStart) {
            Text(text, modifier = Modifier.fillMaxWidth(0.85f)
                .background(if (user) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .padding(12.dp))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(q, { q = it }, modifier = Modifier.weight(1f), placeholder = { Text(vm.t("Ask a question…", "প্রশ্ন লিখুন…")) })
        Spacer(Modifier.width(8.dp))
        Button(onClick = { ask(q) }) { Text(vm.t("Ask", "জিজ্ঞাসা")) }
    }
}

// ============================ PRIVACY ============================
@Composable
fun PrivacyScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Privacy & Data", "প্রাইভেসি ও ডেটা")) {
    var confirm by remember { mutableStateOf(false) }
    GCard {
        SectionTitle(vm.t("What this app stores", "এই অ্যাপ কী সংরক্ষণ করে"))
        listOf(
            Txt("Your phone scan (hardware and display facts).", "আপনার ফোন স্ক্যান (হার্ডওয়্যার ও ডিসপ্লে তথ্য)।"),
            Txt("Your sensitivity calibration, HUD layouts and profiles.", "সেনসিটিভিটি ক্যালিব্রেশন, HUD লেআউট ও প্রোফাইল।"),
            Txt("Practice sessions and aim feedback you enter.", "আপনার দেওয়া অনুশীলন সেশন ও এইম ফিডব্যাক।"),
            Txt("Previous values of system settings you changed, so they can be restored.", "আপনার বদলানো সিস্টেম সেটিংয়ের আগের মান, রিস্টোরের জন্য।"),
        ).forEach { Body("• " + vm.t(it)) }
        SectionTitle(vm.t("What it never does", "যা কখনো করে না"))
        listOf(
            Txt("No internet permission — nothing is uploaded, ever.", "ইন্টারনেট অনুমতি নেই — কিছুই আপলোড হয় না।"),
            Txt("Never asks for your Free Fire account or password.", "কখনো Free Fire অ্যাকাউন্ট বা পাসওয়ার্ড চায় না।"),
            Txt("Never reads or modifies game data or memory.", "গেমের ডেটা বা মেমরি পড়ে বা বদলায় না।"),
            Txt("No aimbot, auto-aim, recoil scripts, macros or touch automation.", "কোনো এইমবট, অটো-এইম, রিকয়েল স্ক্রিপ্ট, ম্যাক্রো বা টাচ অটোমেশন নেই।"),
        ).forEach { Body("• " + vm.t(it)) }
    }
    GCard {
        SectionTitle(vm.t("Permissions and why", "অনুমতি ও কারণ"))
        KV(vm.t("Usage Access (optional)", "Usage Access (ঐচ্ছিক)"), "", vm.t("Lists apps used in the last hour, and detects when Free Fire closes to restore Gaming Mode settings.", "গত ১ ঘণ্টার অ্যাপ দেখায় ও Free Fire বন্ধ হলে গেমিং মোড রিস্টোর করে।"))
        KV(vm.t("Modify system settings (optional)", "সিস্টেম সেটিংস (ঐচ্ছিক)"), "", vm.t("Brightness, screen timeout, auto-rotate — only when you tap Apply.", "ব্রাইটনেস, টাইমআউট, অটো-রোটেট — শুধু Apply চাপলে।"))
        KV(vm.t("Do Not Disturb access (optional)", "ডু নট ডিস্টার্ব (ঐচ্ছিক)"), "", vm.t("Silences notifications during Gaming Mode.", "গেমিং মোডে নোটিফিকেশন বন্ধ।"))
        KV(vm.t("Notifications", "নোটিফিকেশন"), "", vm.t("Shows the Gaming Mode status and temperature.", "গেমিং মোড ও তাপ দেখায়।"))
        KV(vm.t("Close background apps", "ব্যাকগ্রাউন্ড অ্যাপ বন্ধ"), "", vm.t("Lets the Optimizer ask Android to stop cached apps.", "অপটিমাইজার Android-কে ক্যাশড অ্যাপ বন্ধ করতে বলে।"))
    }
    OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text(vm.t("Delete all my data", "আমার সব ডেটা মুছুন"), color = Bad) }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text(vm.t("Delete everything?", "সব মুছবেন?")) },
        text = { Text(vm.t("Scan, profiles, calibration and practice history will be deleted. This cannot be undone.", "স্ক্যান, প্রোফাইল, ক্যালিব্রেশন ও অনুশীলনের ইতিহাস মুছে যাবে। ফেরানো যাবে না।")) },
        confirmButton = { TextButton(onClick = { confirm = false; vm.deleteAllData() }) { Text(vm.t("Delete", "মুছুন"), color = Bad) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(vm.t("Cancel", "বাতিল")) } })
}
