package com.ffaibooster.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ffaibooster.engine.*
import com.ffaibooster.ui.*
import java.text.DateFormat
import java.util.Date

// ============================ DASHBOARD ============================
@Composable
fun DashboardScreen(vm: AppViewModel) {
    val scan = vm.scan
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())
            .statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("FF AI BOOSTER", fontSize = 26.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                Hint(vm.t("Scan your phone. Get your best settings. Train your aim. Improve your gameplay.",
                    "ফোন স্ক্যান করুন। সেরা সেটিংস নিন। এইম ট্রেইন করুন। গেমপ্লে উন্নত করুন।"))
            }
            LangToggle(vm)
            TextButton(onClick = { vm.setTheme(!vm.dark) }) { Text(if (vm.dark) "☀" else "☾", fontSize = 18.sp) }
        }

        PrimaryButton(vm.t("GENERATE MY BEST FREE FIRE SETTINGS", "আমার সেরা FREE FIRE সেটিংস তৈরি করুন")) {
            vm.go(Screen.SCAN); vm.runScan(then = Screen.RESULT)
        }

        if (scan != null) {
            val p = vm.perf!!
            GCard(highlight = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${scan.brand.replaceFirstChar { it.uppercase() }} ${scan.model}", fontWeight = FontWeight.Bold)
                        Hint(vm.t("Last scan: ", "শেষ স্ক্যান: ") + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(scan.timestamp)))
                    }
                    Tag(vm.t(p.tier.label), tierColor(p.tier))
                }
                vm.sens()?.let { s ->
                    Hint(vm.t("Current ${vm.t(vm.activeLayout.label)} sensitivity: ", "বর্তমান ${vm.t(vm.activeLayout.label)} সেনসিটিভিটি: ") +
                        SensKey.values().joinToString(" · ") { "${vm.t(it.label)} ${s[it]}" })
                }
                TextButton(onClick = { vm.go(Screen.RESULT) }) { Text(vm.t("Open my full configuration →", "আমার পূর্ণ কনফিগারেশন দেখুন →")) }
            }
        } else {
            GCard {
                Body(vm.t("No scan yet. Tap the button above or \"Phone Scan\" below. Everything runs on your phone — nothing is uploaded.",
                    "এখনও স্ক্যান হয়নি। উপরের বাটন বা নিচের \"ফোন স্ক্যান\" চাপুন। সব কিছু ফোনেই চলে — কিছু আপলোড হয় না।"))
            }
        }

        val tiles = listOf(
            Triple("📱", Txt("Phone Scan", "ফোন স্ক্যান"), Screen.SCAN),
            Triple("🎯", Txt("AI Headshot Assistant", "AI হেডশট অ্যাসিস্ট্যান্ট"), Screen.HEADSHOT),
            Triple("🎚", Txt("Best Sensitivity", "সেরা সেনসিটিভিটি"), Screen.SENSITIVITY),
            Triple("🧪", Txt("Calibration", "ক্যালিব্রেশন"), Screen.CALIBRATION),
            Triple("🖐", Txt("Custom HUD", "কাস্টম HUD"), Screen.HUD),
            Triple("🔍", Txt("Smart DPI", "স্মার্ট DPI"), Screen.DPI),
            Triple("🕹", Txt("Joystick Customizer", "জয়স্টিক কাস্টমাইজার"), Screen.JOYSTICK),
            Triple("🔥", Txt("Fire Button Optimizer", "ফায়ার বাটন অপটিমাইজার"), Screen.FIRE),
            Triple("🖼", Txt("Graphics & FPS", "গ্রাফিক্স ও FPS"), Screen.GRAPHICS),
            Triple("🧹", Txt("Phone Optimizer", "ফোন অপটিমাইজার"), Screen.OPTIMIZER),
            Triple("⚡", Txt("Ultimate Gaming Mode", "আল্টিমেট গেমিং মোড"), Screen.GAMING_MODE),
            Triple("🔋", Txt("Battery Optimizer", "ব্যাটারি অপটিমাইজার"), Screen.BATTERY),
            Triple("🔧", Txt("Smart ON/OFF Settings", "স্মার্ট অন/অফ সেটিংস"), Screen.SETTINGS_MGR),
            Triple("📈", Txt("Live Performance", "লাইভ পারফরম্যান্স"), Screen.LIVE),
            Triple("👤", Txt("My Gaming Profile", "আমার গেমিং প্রোফাইল"), Screen.PROFILES),
            Triple("💬", Txt("AI Gaming Assistant", "AI গেমিং অ্যাসিস্ট্যান্ট"), Screen.ASSISTANT),
            Triple("🔒", Txt("Privacy & Data", "প্রাইভেসি ও ডেটা"), Screen.PRIVACY),
        )
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (icon, label, target) ->
                    Column(
                        Modifier.weight(1f).height(96.dp)
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                            .clickable { vm.go(target) }.padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(icon, fontSize = 24.sp)
                        Text(vm.t(label), fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 16.sp)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Hint(vm.t("FF AI BOOSTER is an independent tool, not affiliated with Garena. It never modifies the game, uses no aimbot, macros or scripts.",
            "FF AI BOOSTER একটি স্বাধীন টুল, Garena-র সাথে যুক্ত নয়। এটি গেম পরিবর্তন করে না, কোনো এইমবট, ম্যাক্রো বা স্ক্রিপ্ট নেই।"))
    }
}

fun tierColor(t: PerfTier) = when (t) {
    PerfTier.LOW -> Bad
    PerfTier.MID -> Warn
    PerfTier.HIGH -> Ok
    PerfTier.GAMING -> Cyan
}

// ============================ SCAN ============================
@Composable
fun ScanScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Phone Scan", "ফোন স্ক্যান")) {
    val s = vm.scan
    GCard(highlight = true) {
        if (vm.scanning) {
            SectionTitle(vm.t("Scanning… ", "স্ক্যান হচ্ছে… ") + "${vm.scanProgress}%")
            LinearProgressIndicator(progress = { vm.scanProgress / 100f }, modifier = Modifier.fillMaxWidth())
            Hint(vm.scanStep)
        } else {
            PrimaryButton(vm.t("SCAN MY PHONE", "আমার ফোন স্ক্যান করুন")) { vm.runScan() }
            Hint(vm.t("Reads real values from Android and runs a ~1 second CPU test. Values Android doesn't expose are shown as Not Available.",
                "Android থেকে আসল মান পড়ে এবং ~১ সেকেন্ডের CPU টেস্ট চালায়। Android যা দেয় না তা \"পাওয়া যায়নি\" দেখায়।"))
        }
        vm.scanError?.let { Text(vm.t("Scan failed: ", "স্ক্যান ব্যর্থ: ") + it, color = Bad) }
    }
    if (s != null && !vm.scanning) {
        val p = vm.perf!!
        val na = vm.t("Not Available", "পাওয়া যায়নি")
        fun <T> m(x: Measured<T>, f: (T) -> String = { it.toString() }) = when (x) { is Measured.Value -> f(x.v); is Measured.NotAvailable -> na }
        fun <T> n(x: Measured<T>) = (x as? Measured.NotAvailable)?.reason

        GCard {
            SectionTitle(vm.t("Result", "ফলাফল"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                BigValue(vm.t(p.tier.label), vm.t("Performance category", "পারফরম্যান্স ক্যাটাগরি"))
                BigValue("${p.score}/100", vm.t("Measured score", "পরিমাপিত স্কোর"))
            }
            Expandable(vm.t("How the score was calculated", "স্কোর কীভাবে হিসাব হলো")) {
                p.factors.forEach { (f, pts) -> KV(vm.t(f), (if (pts >= 0) "+" else "") + pts) }
            }
            p.warnings.forEach { Text("⚠ " + vm.t(it), color = Warn, style = MaterialTheme.typography.bodySmall) }
        }
        GCard {
            SectionTitle(vm.t("Device", "ডিভাইস"))
            KV(vm.t("Brand", "ব্র্যান্ড"), s.brand)
            KV(vm.t("Model", "মডেল"), "${s.model} (${s.device})")
            KV("Android", "${s.androidVersion} (API ${s.sdkInt})")
            KV(vm.t("Security patch", "সিকিউরিটি প্যাচ"), m(s.securityPatch), n(s.securityPatch))
        }
        GCard {
            SectionTitle(vm.t("Display", "ডিসপ্লে"))
            KV(vm.t("Screen size", "স্ক্রিন সাইজ"), "%.2f\"".format(s.diagonalIn), vm.t("Calculated from pixels ÷ physical DPI", "পিক্সেল ÷ ফিজিক্যাল DPI থেকে হিসাব"))
            KV(vm.t("Resolution", "রেজোলিউশন"), "${s.widthPx} × ${s.heightPx}")
            KV(vm.t("Aspect ratio", "অ্যাসপেক্ট রেশিও"), s.aspectLabel())
            KV(vm.t("Display density", "ডিসপ্লে ডেনসিটি"), "${s.densityDpi} dpi" + if (s.stableDensityDpi != s.densityDpi) " (stock ${s.stableDensityDpi})" else "")
            KV(vm.t("Refresh rate (now)", "রিফ্রেশ রেট (এখন)"), "${s.refreshRateHz.toInt()} Hz")
            KV(vm.t("Supported refresh rates", "সাপোর্টেড রিফ্রেশ রেট"), s.supportedRefreshRates.joinToString { "${it.toInt()}" } + " Hz")
            KV(vm.t("Touch sampling rate", "টাচ স্যাম্পলিং রেট"), na, n(s.touchSamplingRate))
        }
        GCard {
            SectionTitle(vm.t("Hardware", "হার্ডওয়্যার"))
            KV("SoC", m(s.socModel), n(s.socModel))
            KV(vm.t("CPU hardware", "CPU হার্ডওয়্যার"), m(s.cpuHardware), n(s.cpuHardware))
            KV(vm.t("CPU cores / ABI", "CPU কোর / ABI"), "${s.cpuCores} / ${s.cpuAbi}")
            KV(vm.t("CPU max clock", "CPU সর্বোচ্চ ক্লক"), m(s.cpuMaxFreqMHz) { "$it MHz" }, n(s.cpuMaxFreqMHz))
            KV("GPU", m(s.gpuRenderer), n(s.gpuRenderer))
            KV(vm.t("CPU benchmark (measured)", "CPU বেঞ্চমার্ক (পরিমাপিত)"), m(s.benchmarkScore), n(s.benchmarkScore))
            KV(vm.t("RAM total / free", "র‍্যাম মোট / ফাঁকা"), "%.1f GB / %.1f GB".format(s.totalRamMb / 1024.0, s.availRamMb / 1024.0))
            KV(vm.t("Storage total / free", "স্টোরেজ মোট / ফাঁকা"), "%.0f GB / %.1f GB".format(s.totalStorageMb / 1024.0, s.availStorageMb / 1024.0))
            KV(vm.t("Battery", "ব্যাটারি"), m(s.batteryPct) { "$it%" } + " · " + m(s.batteryStatus))
            KV(vm.t("Battery temperature", "ব্যাটারির তাপমাত্রা"), m(s.batteryTempC) { "%.1f °C".format(it) }, n(s.batteryTempC))
            KV(vm.t("Battery health (Android)", "ব্যাটারি হেলথ"), m(s.batteryHealth), n(s.batteryHealth))
            KV(vm.t("Thermal status", "থার্মাল অবস্থা"), m(s.thermalStatus) { com.ffaibooster.device.LiveMonitor.thermalLabel(it) }, n(s.thermalStatus))
        }
        GCard {
            SectionTitle(vm.t("Gaming", "গেমিং"))
            KV("Free Fire", if (s.freeFireInstalled) vm.t("Installed", "ইনস্টল আছে") else vm.t("Not installed", "ইনস্টল নেই"), valueColor = if (s.freeFireInstalled) Ok else Color.Gray)
            KV("Free Fire MAX", if (s.freeFireMaxInstalled) vm.t("Installed", "ইনস্টল আছে") else vm.t("Not installed", "ইনস্টল নেই"), valueColor = if (s.freeFireMaxInstalled) Ok else Color.Gray)
            KV(vm.t("Game version", "গেম ভার্সন"), m(s.freeFireVersion))
            KV(vm.t("Battery Saver", "ব্যাটারি সেভার"), if (s.powerSaveMode) "ON" else "OFF", valueColor = if (s.powerSaveMode) Warn else Ok)
            KV(vm.t("High refresh available", "হাই রিফ্রেশ আছে"), if (s.maxRefresh > 61) vm.t("Yes", "হ্যাঁ") + " (${s.maxRefresh.toInt()} Hz)" else vm.t("No", "না"))
            KV(vm.t("Game FPS options", "গেমের FPS অপশন"), vm.t("Decided by Free Fire per device — check in-game", "Free Fire ডিভাইস অনুযায়ী ঠিক করে — গেমে দেখুন"))
        }
        PrimaryButton(vm.t("SEE MY BEST SETTINGS", "আমার সেরা সেটিংস দেখুন")) { vm.go(Screen.RESULT) }
    }
}

// ============================ RESULT (sections 13 + 30) ============================
@Composable
fun ResultScreen(vm: AppViewModel) = ScreenScaffold(vm, vm.t("Your Best Configuration", "আপনার সেরা কনফিগারেশন")) {
    if (vm.scan == null) { NeedScan(vm); return@ScreenScaffold }
    val s = vm.scan!!
    val p = vm.perf!!
    val l = vm.activeLayout
    val sens = vm.sens(l)!!
    val hud = vm.hud(l)!!
    val dpi = DpiEngine.recommend(s)
    val gp = GraphicsEngine.primaryProfile(p, s)
    val g = GraphicsEngine.recommend(gp, s)
    val fire = hud.button("fire")!!
    val joy = hud.button("joystick")!!
    val fb = vm.feedback()

    Text(vm.t("YOUR PHONE'S BEST FREE FIRE CONFIGURATION", "আপনার ফোনের সেরা FREE FIRE কনফিগারেশন"),
        fontWeight = FontWeight.Black, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)

    GCard {
        Hint(vm.t("Finger layout (the whole configuration follows this choice):", "আঙুলের লেআউট (পুরো কনফিগারেশন এটি অনুসরণ করে):"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FingerLayout.values().forEach { fl ->
                FilterChip(selected = fl == l, onClick = { vm.selectLayout(fl) }, label = { Text(vm.t(fl.label)) })
            }
        }
        if (vm.layout == null) Hint(vm.t("AI picked ${l.label.en} for your ${"%.1f".format(s.diagonalIn)}\" screen.", "আপনার ${"%.1f".format(s.diagonalIn)}\" স্ক্রিনের জন্য AI ${l.label.bn} বেছেছে।"))
    }

    val manual = vm.t("Manual — set in Free Fire", "ম্যানুয়াল — Free Fire-এ সেট করুন")
    val ok = vm.t("Compatible", "সামঞ্জস্যপূর্ণ")

    @Composable
    fun Item(n: Int, label: String, value: String, why: String, benefit: String, compat: String, apply: String, target: Screen? = null) {
        GCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$n. $label", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(value, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End)
            }
            Hint(why)
            Expandable(vm.t("Benefit · compatibility · how to apply", "সুবিধা · সামঞ্জস্য · কীভাবে প্রয়োগ")) {
                KV(vm.t("Expected benefit", "প্রত্যাশিত সুবিধা"), benefit)
                KV(vm.t("Compatibility", "সামঞ্জস্য"), compat)
                KV(vm.t("Application", "প্রয়োগ"), apply)
                if (target != null) TextButton(onClick = { vm.go(target) }) { Text(vm.t("Open details →", "বিস্তারিত →")) }
            }
        }
    }

    val sv = SensitivityEngine.explain(SensitivityEngine.Inputs(s, p, l), sens, vm.offsets(l)).associateBy { it.key }
    Item(1, vm.t("Detected phone", "শনাক্ত ফোন"), "${s.brand} ${s.model}", vm.t("Read from Android Build info.", "Android Build তথ্য থেকে।"), "-", ok, vm.t("Detected", "শনাক্ত"), Screen.SCAN)
    Item(2, vm.t("Performance category", "পারফরম্যান্স ক্যাটাগরি"), vm.t(p.tier.label), vm.t("Score ${p.score}/100 from measured CPU, GPU, RAM, refresh rate, storage and temperature.", "পরিমাপিত CPU, GPU, RAM, রিফ্রেশ, স্টোরেজ ও তাপ থেকে স্কোর ${p.score}/100।"), "-", ok, vm.t("Measured", "পরিমাপিত"), Screen.SCAN)
    Item(3, vm.t("Best DPI", "সেরা DPI"), if (dpi.keepStock) "${dpi.recommendedDpi} (stock)" else "${dpi.recommendedDpi}", vm.t(dpi.why),
        vm.t("More screen space; does not directly change aim.", "বেশি জায়গা; সরাসরি এইম বদলায় না।"), vm.t(dpi.compatibility),
        if (dpi.keepStock) vm.t("No change needed", "বদলানোর দরকার নেই") else vm.t("Manual via ADB", "ADB দিয়ে ম্যানুয়াল"), Screen.DPI)
    var n = 4
    SensKey.values().forEach { k ->
        val v = sv.getValue(k)
        Item(n++, vm.t("Best ", "সেরা ") + vm.t(k.label), "${v.value}", vm.t(v.why), vm.t(v.helps), ok + " (0–200)", manual, Screen.SENSITIVITY)
    }
    Item(n++, vm.t("Fire Button size", "ফায়ার বাটন সাইজ"), "%.0f mm (~%d%%)".format(fire.sizeMm, HudEngine.approxGameSizePct(s, fire)), vm.t(fire.reason),
        vm.t("Easier to press and drag without missing.", "মিস না করে চাপা ও ড্র্যাগ সহজ।"), ok, manual, Screen.FIRE)
    Item(n++, vm.t("Fire Button position", "ফায়ার বাটন পজিশন"), HudEngine.posText(fire), vm.t(fire.supports), vm.t("Leaves room for the upward drag.", "উপরে ড্র্যাগের জায়গা থাকে।"), ok, manual, Screen.FIRE)
    Item(n++, vm.t("Joystick size", "জয়স্টিক সাইজ"), "%.0f mm (~%d%%)".format(joy.sizeMm, HudEngine.approxGameSizePct(s, joy)), vm.t(joy.reason), vm.t("Fewer slips off the stick.", "স্টিক থেকে আঙুল কম পিছলায়।"), ok, manual, Screen.JOYSTICK)
    Item(n++, vm.t("Joystick position", "জয়স্টিক পজিশন"), HudEngine.posText(joy), vm.t(joy.supports), vm.t("Natural thumb rest.", "স্বাভাবিক আঙুলের জায়গা।"), ok, manual, Screen.JOYSTICK)
    FingerLayout.values().forEach { fl ->
        Item(n++, vm.t("Best ", "সেরা ") + vm.t(fl.label) + " HUD", if (fl == l) vm.t("PRIMARY", "প্রধান") else vm.t("Alternative", "বিকল্প"),
            vm.t("${vm.hud(fl)!!.buttons.size} buttons placed for your ${"%.1f".format(s.diagonalIn)}\" screen.", "আপনার ${"%.1f".format(s.diagonalIn)}\" স্ক্রিনের জন্য ${vm.hud(fl)!!.buttons.size}টি বাটন সাজানো।"),
            vm.t("Reachable buttons without stopping aim.", "এইম না থামিয়ে বাটনে পৌঁছানো।"), ok, manual, Screen.HUD)
    }
    Item(n++, vm.t("Best graphics", "সেরা গ্রাফিক্স"), g.graphics, vm.t(g.why), vm.t("Stable frame rate.", "স্থির ফ্রেম রেট।"), ok, manual, Screen.GRAPHICS)
    Item(n++, vm.t("Best supported FPS", "সেরা সাপোর্টেড FPS"), if (g.highFps) "High FPS" else "Normal", vm.t(g.fpsNote),
        vm.t("Smoother aim tracking.", "মসৃণ এইম ট্র্যাকিং।"), vm.t("Game decides which FPS options appear", "কোন FPS অপশন আসবে তা গেম ঠিক করে"), manual, Screen.GRAPHICS)
    val bm = GraphicsEngine.recommendBatteryMode(s, null, null, null)
    Item(n++, vm.t("Best gaming mode", "সেরা গেমিং মোড"), vm.t(bm.label), vm.t("Ultimate Gaming Mode with the ${bm.label.en} plan for your current battery.", "বর্তমান ব্যাটারির জন্য ${bm.label.bn} প্ল্যানসহ আল্টিমেট গেমিং মোড।"),
        vm.t("Fewer interruptions, temperature monitoring.", "কম বাধা, তাপ পর্যবেক্ষণ।"), vm.t("Needs permissions", "অনুমতি লাগবে"), vm.t("Automatic (with permission)", "স্বয়ংক্রিয় (অনুমতিসহ)"), Screen.GAMING_MODE)
    val weakClose = fb.count { it.feedback == AimFeedback.CLOSE_RANGE_HARD } >= 1
    val weakLong = fb.count { it.feedback == AimFeedback.LONG_RANGE_HARD } >= 1
    val dragIssue = fb.any { it.feedback == AimFeedback.DRAG_DIFFICULT || it.feedback == AimFeedback.ABOVE_HEAD || it.feedback == AimFeedback.BELOW_HEAD }
    val plan = TrainingContent.dailyPlan(weakClose, weakLong, dragIssue)
    Item(n, vm.t("Headshot training plan", "হেডশট ট্রেনিং প্ল্যান"), "${plan.sumOf { it.minutes }} min/day",
        plan.joinToString(" → ") { vm.t(it.title) }, vm.t("Real skill improvement over time.", "সময়ের সাথে আসল দক্ষতা বাড়ে।"), ok, vm.t("Practice", "অনুশীলন"), Screen.HEADSHOT)

    GCard {
        Hint(vm.t("These are starting values calculated for your phone. No setting can guarantee headshots — test in Training Ground and use Calibration to refine them.",
            "এগুলো আপনার ফোনের জন্য হিসাব করা শুরুর মান। কোনো সেটিং হেডশট নিশ্চিত করে না — ট্রেনিং গ্রাউন্ডে টেস্ট করে ক্যালিব্রেশন দিয়ে ঠিক করুন।"))
        PrimaryButton(vm.t("TEST & CALIBRATE", "টেস্ট ও ক্যালিব্রেট")) { vm.go(Screen.CALIBRATION) }
        OutlinedButton(onClick = { vm.saveCurrentAsProfile("My Best Settings (${vm.t(l.label)})") }, modifier = Modifier.fillMaxWidth()) {
            Text(vm.t("Save as \"My Best Settings\" profile", "\"আমার সেরা সেটিংস\" প্রোফাইল হিসেবে সেভ"))
        }
    }
}
