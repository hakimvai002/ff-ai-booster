package com.ffaibooster.engine

/**
 * Offline, rules-based gaming assistant. Uses the phone scan, the current sensitivity,
 * HUD and saved feedback to answer common questions in English or Bengali.
 * No internet, no cloud AI — answers are generated on the phone.
 */
object AssistantEngine {

    data class Context(
        val scan: DeviceScan?,
        val perf: PerfAnalysis?,
        val sens: SensitivityProfile?,
        val hud: HudLayout?,
        val feedback: List<FeedbackEntry>,
        val liveTempC: Float?,
        val availRamMb: Long?,
    )

    private data class Intent(val id: String, val keywords: List<String>)

    private val intents = listOf(
        Intent("above", listOf("above", "over the head", "overshoot", "উপরে", "মাথার উপর")),
        Intent("below", listOf("below", "under", "undershoot", "নিচে", "বডিতে")),
        Intent("drag", listOf("drag", "ড্র্যাগ", "ড্রাগ")),
        Intent("fire", listOf("fire button", "fire size", "ফায়ার")),
        Intent("hud", listOf("hud", "layout", "finger", "আঙুল", "লেআউট")),
        Intent("lag", listOf("lag", "stutter", "fps drop", "slow", "ল্যাগ", "আটকে")),
        Intent("graphics", listOf("graphic", "fps", "গ্রাফিক্স")),
        Intent("close", listOf("close", "rush", "ক্লোজ", "কাছ")),
        Intent("sens", listOf("sensitivity", "sens", "সেনসিটিভিটি", "সেন্সিটিভিটি")),
        Intent("dpi", listOf("dpi", "density", "ডিপিআই")),
        Intent("battery", listOf("battery", "heat", "hot", "temperature", "ব্যাটারি", "গরম")),
    )

    fun answer(question: String, c: Context): Txt {
        val q = question.lowercase()
        val hit = intents.firstOrNull { i -> i.keywords.any { q.contains(it) } }?.id
        if (c.scan == null && hit != null && hit != "drag" && hit != "close")
            return Txt("Scan your phone first (Dashboard → Scan My Phone) so I can answer for your exact device.",
                "আগে ফোন স্ক্যান করুন (ড্যাশবোর্ড → স্ক্যান মাই ফোন), তাহলে আপনার ডিভাইস অনুযায়ী উত্তর দিতে পারব।")
        val gen = c.sens?.get(SensKey.GENERAL)
        return when (hit) {
            "above" -> Txt(
                "Overshooting usually means your drag is longer than needed for General ${gen ?: "?"}. Shorten the drag first. If it keeps happening for 3 rounds, report \"Aim goes above the head\" in Calibration — it will lower only the sensitivity you were using by a small step.",
                "উপরে যাওয়া মানে জেনারেল ${gen ?: "?"}-এর জন্য ড্র্যাগ বেশি লম্বা। আগে ড্র্যাগ ছোট করুন। ৩ রাউন্ড ধরে হলে ক্যালিব্রেশনে \"এইম মাথার উপরে\" জানান — শুধু সেই সেনসিটিভিটি একটু কমবে।")
            "below" -> Txt(
                "If the burst lands on the body, start the drag from the chest and finish the motion. If it still stops low, report \"Aim stays below the head\" in Calibration to raise the value a little.",
                "বডিতে লাগলে বুক থেকে ড্র্যাগ শুরু করে পুরো টান দিন। তবুও নিচে থাকলে ক্যালিব্রেশনে \"এইম মাথার নিচে\" জানান।")
            "drag" -> Txt(
                "Drag headshot: aim at the chest, press Fire and slide straight up 1–2 cm in one motion, stopping at the head. Use a low-placed Fire Button (see Fire Button screen) and practise the Drag Headshot drill 10 min twice a day. No setting guarantees headshots — consistency comes from practice.",
                "ড্র্যাগ হেডশট: বুকে এইম, ফায়ার চেপে সোজা উপরে ১–২ সেমি এক টানে, মাথায় থামুন। নিচে রাখা ফায়ার বাটন ব্যবহার করুন ও দিনে দুবার ১০ মিনিট ড্রিল করুন। কোনো সেটিং হেডশট নিশ্চিত করে না — অনুশীলনই আসল।")
            "fire" -> {
                val f = c.hud?.button("fire")
                Txt("For your screen the recommended Fire Button is ${f?.let { "%.0f mm".format(it.sizeMm) } ?: "in the Fire Button screen"}. Bigger is easier to hit while dragging; if your thumb stretches, report \"Fire Button uncomfortable\" in Calibration.",
                    "আপনার স্ক্রিনে সুপারিশকৃত ফায়ার বাটন ${f?.let { "%.0f মিমি".format(it.sizeMm) } ?: "ফায়ার বাটন স্ক্রিনে"}। বড় হলে ড্র্যাগে চাপা সহজ; আঙুল টানলে ক্যালিব্রেশনে জানান।")
            }
            "hud" -> {
                val rec = c.scan?.let { ProfileGenerator.recommendedLayout(it) } ?: FingerLayout.TWO
                Txt("For a ${"%.1f".format(c.scan?.diagonalIn ?: 0.0)}\" screen I recommend ${rec.label.en}. 2-finger is easiest; 3-finger lets the left index fire so your right thumb can aim nonstop. Try the recommended one for a week before switching.",
                    "${"%.1f".format(c.scan?.diagonalIn ?: 0.0)}\" স্ক্রিনে ${rec.label.bn} সুপারিশ। ২-আঙুল সহজ; ৩-আঙুলে বাম তর্জনী ফায়ার করে। বদলানোর আগে এক সপ্তাহ চেষ্টা করুন।")
            }
            "lag" -> {
                val notes = mutableListOf<String>()
                val notesBn = mutableListOf<String>()
                c.liveTempC?.let { if (it >= 41f) { notes += "phone is hot (%.0f°C)".format(it); notesBn += "ফোন গরম (%.0f°C)".format(it) } }
                c.availRamMb?.let { if (it < 800) { notes += "only $it MB RAM free"; notesBn += "মাত্র $it MB র‍্যাম ফাঁকা" } }
                if (c.scan?.powerSaveMode == true) { notes += "Battery Saver is on"; notesBn += "ব্যাটারি সেভার চালু" }
                Txt("Likely causes now: ${if (notes.isEmpty()) "none detected right now" else notes.joinToString()}. Use the Graphics recommendation for your ${c.perf?.tier?.label?.en ?: ""} phone, run Phone Optimizer, and play off the charger.",
                    "সম্ভাব্য কারণ: ${if (notesBn.isEmpty()) "এখন কিছু শনাক্ত হয়নি" else notesBn.joinToString()}। আপনার ফোনের গ্রাফিক্স সুপারিশ মানুন, ফোন অপটিমাইজার চালান, চার্জে রেখে খেলবেন না।")
            }
            "graphics" -> {
                val s = c.scan!!
                val p = GraphicsEngine.primaryProfile(c.perf!!, s)
                val r = GraphicsEngine.recommend(p, s)
                Txt("Use ${r.graphics} graphics. ${r.fpsNote.en}", "${r.graphics} গ্রাফিক্স ব্যবহার করুন। ${r.fpsNote.bn}")
            }
            "close" -> Txt("Close range: keep the crosshair at head height, strafe while shooting, and do the Close-Range Combat drill. If turning feels slow, report \"Close-range aim is difficult\" in Calibration (it raises only General).",
                "ক্লোজ রেঞ্জ: ক্রসহেয়ার মাথার উচ্চতায় রাখুন, গুলির সময় স্ট্রেফ করুন, ক্লোজ-রেঞ্জ ড্রিল করুন। ঘোরা ধীর লাগলে ক্যালিব্রেশনে জানান (শুধু জেনারেল বাড়বে)।")
            "sens" -> {
                val s = c.sens
                if (s == null) Txt("Open \"Best Sensitivity\" to generate your values.", "\"বেস্ট সেনসিটিভিটি\" খুলে মান তৈরি করুন।")
                else Txt("Your current profile: General ${s[SensKey.GENERAL]}, Red Dot ${s[SensKey.RED_DOT]}, 2X ${s[SensKey.SCOPE_2X]}, 4X ${s[SensKey.SCOPE_4X]}, Sniper ${s[SensKey.SNIPER]}, Free Look ${s[SensKey.FREE_LOOK]}. Test in Training Ground, then use Calibration to refine.",
                    "আপনার প্রোফাইল: জেনারেল ${s[SensKey.GENERAL]}, রেড ডট ${s[SensKey.RED_DOT]}, ২X ${s[SensKey.SCOPE_2X]}, ৪X ${s[SensKey.SCOPE_4X]}, স্নাইপার ${s[SensKey.SNIPER]}, ফ্রি লুক ${s[SensKey.FREE_LOOK]}। ট্রেনিং গ্রাউন্ডে টেস্ট করে ক্যালিব্রেশন করুন।")
            }
            "dpi" -> {
                val d = DpiEngine.recommend(c.scan!!)
                Txt("Recommended DPI: ${d.recommendedDpi} (current ${d.currentDpi}). DPI only changes Android UI scale — it does not directly improve headshots. See Smart DPI for ADB steps and restore.",
                    "সুপারিশকৃত DPI: ${d.recommendedDpi} (বর্তমান ${d.currentDpi})। DPI শুধু UI-এর মাপ বদলায় — সরাসরি হেডশট বাড়ায় না। ADB ধাপ ও রিস্টোর Smart DPI-তে।")
            }
            "battery" -> Txt("Open Battery Optimizer — it picks a mode from your live battery level and temperature. Stop playing above 45°C and avoid gaming while charging.",
                "ব্যাটারি অপটিমাইজার খুলুন — লাইভ ব্যাটারি ও তাপমাত্রা দেখে মোড বেছে দেয়। ৪৫°C-এর বেশি হলে থামুন, চার্জে রেখে খেলবেন না।")
            else -> Txt("I can help with sensitivity, aim going above/below the head, drag headshots, Fire Button size, HUD, lag, graphics, DPI and battery. Try: \"Why is my aim going above the head?\"",
                "আমি সেনসিটিভিটি, এইম উপরে/নিচে, ড্র্যাগ হেডশট, ফায়ার বাটন, HUD, ল্যাগ, গ্রাফিক্স, DPI ও ব্যাটারি নিয়ে সাহায্য করতে পারি। যেমন: \"আমার এইম মাথার উপরে যায় কেন?\"")
        }
    }
}
