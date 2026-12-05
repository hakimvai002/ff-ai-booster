package com.ffaibooster.engine

data class PracticeMode(
    val id: String,
    val title: Txt,
    val whatToDo: Txt,
    val button: Txt,
    val fingerMove: Txt,
    val duration: Txt,
    val minutes: Int,
    val mistakes: Txt,
    val measure: Txt,
)

data class AimLesson(val title: Txt, val body: Txt)

object TrainingContent {

    val modes = listOf(
        PracticeMode("beginner", Txt("Beginner", "বিগিনার"),
            Txt("In Training Ground, stand still 10 m from a static dummy. Keep the crosshair at head height while strafing left and right.", "ট্রেনিং গ্রাউন্ডে স্থির ডামি থেকে ১০ মিটার দূরে দাঁড়ান। ডানে-বামে সরতে সরতে ক্রসহেয়ার মাথার উচ্চতায় রাখুন।"),
            Txt("Right Fire Button + joystick.", "ডান ফায়ার বাটন + জয়স্টিক।"),
            Txt("Tap Fire without dragging. Rest the thumb flat; move only the joystick.", "ড্র্যাগ ছাড়া ফায়ার ট্যাপ করুন। শুধু জয়স্টিক নাড়ান।"),
            Txt("10 minutes", "১০ মিনিট"), 10,
            Txt("Looking at the ground while moving; spraying a full magazine.", "চলার সময় মাটির দিকে তাকানো; পুরো ম্যাগাজিন স্প্রে করা।"),
            Txt("Count headshots out of 30 taps. Record it below.", "৩০ ট্যাপে কতগুলো হেডশট গুনুন ও নিচে লিখুন।")),
        PracticeMode("intermediate", Txt("Intermediate", "ইন্টারমিডিয়েট"),
            Txt("Use the moving targets. Track them with Red Dot and fire 3–5 round bursts.", "চলমান টার্গেট রেড ডট দিয়ে ট্র্যাক করে ৩–৫ গুলির বার্স্ট দিন।"),
            Txt("Fire + Scope.", "ফায়ার + স্কোপ।"),
            Txt("Small, continuous thumb slides — don't lift between bursts.", "ছোট, একটানা আঙুল সরানো — বার্স্টের মাঝে আঙুল তুলবেন না।"),
            Txt("15 minutes", "১৫ মিনিট"), 15,
            Txt("Over-correcting after a miss; scoping too late.", "মিস হলে বেশি সংশোধন; দেরিতে স্কোপ।"),
            Txt("Hits out of 50 bursts, and rate how steady it felt (1–5).", "৫০ বার্স্টে কত হিট, আর কতটা স্থির লাগল (১–৫)।")),
        PracticeMode("advanced", Txt("Advanced", "অ্যাডভান্সড"),
            Txt("Jump-shot and crouch-spray on moving targets; switch weapons between targets.", "চলমান টার্গেটে জাম্প-শট ও ক্রাউচ-স্প্রে; টার্গেটের মাঝে অস্ত্র বদল।"),
            Txt("Fire, Jump, Crouch, Weapon switch (3- or 4-finger).", "ফায়ার, জাম্প, ক্রাউচ, অস্ত্র বদল (৩/৪-আঙুল)।"),
            Txt("Index finger for jump/crouch while the thumb keeps aiming.", "তর্জনী দিয়ে জাম্প/ক্রাউচ, বুড়ো আঙুল এইমে।"),
            Txt("20 minutes", "২০ মিনিট"), 20,
            Txt("Stopping aim to press other buttons.", "অন্য বাটন চাপতে এইম থামানো।"),
            Txt("Headshots out of 40 shots fired during movement.", "চলন্ত অবস্থায় ৪০ শটে কত হেডশট।")),
        PracticeMode("drag", Txt("Drag Headshot", "ড্র্যাগ হেডশট"),
            Txt("Aim at the chest of a dummy 5–10 m away, press Fire and drag upward in one smooth movement as you fire. Use M1887, MP40 or UMP.", "৫–১০ মিটারে ডামির বুকে এইম করে ফায়ার চেপে এক টানে উপরে ড্র্যাগ করুন। M1887, MP40 বা UMP ব্যবহার করুন।"),
            Txt("Right Fire Button (the one placed low on your HUD).", "ডান ফায়ার বাটন (HUD-এ নিচে রাখা)।"),
            Txt("Press with the thumb pad, then slide straight up ~1–2 cm. Speed: quick but stop exactly at the head — do not flick past it.", "আঙুলের নরম অংশে চেপে সোজা উপরে ১–২ সেমি টানুন। দ্রুত কিন্তু মাথায় গিয়ে থামুন — পার হবেন না।"),
            Txt("10 minutes, twice a day", "দিনে দুবার ১০ মিনিট"), 10,
            Txt("Dragging diagonally; starting from the feet; lifting the thumb too early.", "কোণাকুণি টানা; পা থেকে শুরু; আগে আঙুল তোলা।"),
            Txt("Out of 20 drags, how many end on the head? Report above/below in Calibration.", "২০ ড্র্যাগে কতটি মাথায় থামে? উপরে/নিচে গেলে ক্যালিব্রেশনে জানান।")),
        PracticeMode("close", Txt("Close-Range Combat", "ক্লোজ-রেঞ্জ কমব্যাট"),
            Txt("Within 3–5 m, strafe left-right around the dummy while firing with a shotgun or SMG.", "৩–৫ মিটারের মধ্যে ডামির চারপাশে ডানে-বামে সরে শটগান বা SMG দিয়ে ফায়ার করুন।"),
            Txt("Joystick + Fire + Crouch.", "জয়স্টিক + ফায়ার + ক্রাউচ।"),
            Txt("Left thumb strafes continuously; right thumb keeps the crosshair on the head line.", "বাম আঙুল একটানা স্ট্রেফ; ডান আঙুল ক্রসহেয়ার মাথার লাইনে।"),
            Txt("10 minutes", "১০ মিনিট"), 10,
            Txt("Standing still while shooting; aiming at the body first.", "দাঁড়িয়ে গুলি করা; আগে শরীরে এইম।"),
            Txt("Time to kill 10 dummies, and headshot count.", "১০টি ডামি মারতে সময় ও হেডশট সংখ্যা।")),
        PracticeMode("long", Txt("Long-Range Aim", "লং-রেঞ্জ এইম"),
            Txt("Use 4X or sniper on 80–150 m targets. Tap-fire only.", "৮০–১৫০ মিটারে ৪X বা স্নাইপার দিয়ে শুধু ট্যাপ ফায়ার।"),
            Txt("Scope + Fire.", "স্কোপ + ফায়ার।"),
            Txt("Very small thumb movements; pause, then tap.", "খুব ছোট আঙুলের নড়াচড়া; থেমে তারপর ট্যাপ।"),
            Txt("10 minutes", "১০ মিনিট"), 10,
            Txt("Holding fire (recoil climbs); rushing the shot.", "ফায়ার চেপে রাখা (রিকয়েল ওঠে); তাড়াহুড়ো।"),
            Txt("Hits out of 20 taps.", "২০ ট্যাপে কত হিট।")),
        PracticeMode("onetap", Txt("One-Tap Aim Practice", "ওয়ান-ট্যাপ এইম"),
            Txt("With Desert Eagle or Woodpecker, place the crosshair on the head BEFORE firing and fire once.", "ডেজার্ট ঈগল বা উডপেকার দিয়ে ফায়ারের আগেই মাথায় ক্রসহেয়ার রেখে একবার গুলি।"),
            Txt("Fire (tap only).", "ফায়ার (শুধু ট্যাপ)।"),
            Txt("No drag — tap and release.", "ড্র্যাগ নয় — ট্যাপ করে ছেড়ে দিন।"),
            Txt("5–10 minutes", "৫–১০ মিনিট"), 8,
            Txt("Firing before the crosshair settles.", "ক্রসহেয়ার স্থির হওয়ার আগে ফায়ার।"),
            Txt("Headshots out of 30 single taps.", "৩০ ট্যাপে কত হেডশট।")),
    )

    val aimLessons = listOf(
        AimLesson(Txt("Crosshair placement", "ক্রসহেয়ার প্লেসমেন্ট"), Txt("Keep the crosshair at head height while moving, so most fights need only a small horizontal adjustment.", "চলার সময় ক্রসহেয়ার মাথার উচ্চতায় রাখুন, তাহলে ফাইটে শুধু পাশে একটু সরালেই হয়।")),
        AimLesson(Txt("Head-level aiming", "মাথা-সমান এইম"), Txt("When entering a building or peeking, pre-aim where a head would appear, not the floor.", "বিল্ডিংয়ে ঢোকা বা পিক করার আগে যেখানে মাথা দেখা যাবে সেখানে এইম রাখুন।")),
        AimLesson(Txt("Target tracking", "টার্গেট ট্র্যাকিং"), Txt("Match the enemy's speed with steady thumb movement instead of chasing with jerks.", "ঝাঁকি দিয়ে নয়, শত্রুর গতির সাথে সমানভাবে আঙুল নাড়ুন।")),
        AimLesson(Txt("Recoil control", "রিকয়েল কন্ট্রোল"), Txt("Pull down slowly while spraying; with scopes, fire short bursts instead of full sprays.", "স্প্রে করার সময় ধীরে নিচে টানুন; স্কোপে ছোট বার্স্ট দিন।")),
        AimLesson(Txt("Drag speed", "ড্র্যাগের গতি"), Txt("A drag that is too fast overshoots; too slow and the burst lands on the body. Practise one consistent length, then let calibration tune the sensitivity to it.", "খুব দ্রুত ড্র্যাগে উপরে চলে যায়; ধীরে হলে বডিতে লাগে। একটি নির্দিষ্ট দৈর্ঘ্য অনুশীলন করুন, তারপর ক্যালিব্রেশন সেনসিটিভিটি মিলিয়ে দেবে।")),
        AimLesson(Txt("Moving targets", "চলমান টার্গেট"), Txt("Lead slightly in the direction of movement at range; at close range, strafe opposite to the enemy.", "দূরে চলার দিকে একটু আগে এইম করুন; কাছে শত্রুর উল্টো দিকে স্ট্রেফ করুন।")),
    )

    /** A daily plan that emphasises weak points found in feedback. */
    fun dailyPlan(weakClose: Boolean, weakLong: Boolean, dragIssue: Boolean): List<PracticeMode> {
        val byId = modes.associateBy { it.id }
        val plan = mutableListOf(byId.getValue("beginner"))
        plan += byId.getValue("drag")
        if (weakClose) plan += byId.getValue("close")
        if (weakLong) plan += byId.getValue("long")
        if (!weakClose && !weakLong) plan += byId.getValue("intermediate")
        if (dragIssue) plan += byId.getValue("onetap")
        return plan
    }
}
