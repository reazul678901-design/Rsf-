package com.example.control

import android.util.Log
import com.example.ai.ArfinAiEngine
import com.example.ai.ScreenActionStep
import com.example.data.local.ArfinSettings
import com.example.service.ArfinAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private const val TAG = "ArfinScreenAction"

class ArfinScreenActionEngine(
    private val phoneControl: PhoneControlEngine,
    private val aiEngine: ArfinAiEngine
) {

    private val actionKeywords = listOf(
        "খোলো", "খুলে", "খুল", "ওপেন", "open", "launch",
        "ক্লিক", "ট্যাপ", "চাপো", "চাপ", "click", "tap", "press",
        "টাইপ", "লিখো", "লিখে", "type", "write",
        "সার্চ", "খুঁজো", "খোঁজ", "খোজ", "search",
        "স্ক্রল", "scroll", "swipe", "সোয়াইপ", "সোয়াইপ",
        "ব্যাক", "হোম", "হোমে", "রিসেন্ট", "back", "home", "recents",
        "স্ক্রিনশট", "screenshot", "নোটিফিকেশন", "notification",
        "ভলিউম", "সাউন্ড", "volume", "ব্রাইটনেস", "আলো", "brightness",
        "ফ্ল্যাশ", "টর্চ", "flashlight", "torch",
        "কল করো", "ফোন করো", "call ", "ডায়াল", "dial",
        "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ", "whatsapp",
        "ইউটিউব", "youtube", "চালাও", "প্লে", "play", "বন্ধ করো", "পাঠাও"
    )

    private val multiStepHints = listOf(
        "তারপর", "এরপর", "তার পর", "এবং", "আর ", "দিয়ে", "দিয়ে", "করে ", "লিখে ", "গিয়ে", "গিয়ে", "then", " and "
    )

    fun looksLikeActionCommand(command: String): Boolean {
        val lower = command.lowercase().trim()
        return actionKeywords.any { it in lower }
    }

    suspend fun tryExecuteCommand(
        rawCommand: String,
        settings: ArfinSettings,
        forceCheckPlanner: Boolean = false,
        onStepProgress: (String) -> Unit = {}
    ): Pair<Boolean, String> {
        val cmd = rawCommand.trim()
        if (cmd.isBlank()) return false to ""

        // 1. Fast deterministic path for unmistakable single-step commands
        if (multiStepHints.none { it in cmd.lowercase() }) {
            tryFastSingleCommand(cmd, onStepProgress)?.let { fastReply ->
                return true to fastReply
            }
        }

        // 2. If command implies screen/device automation (1, 2, or multi-step), use AI Screen Planner
        if (!forceCheckPlanner && !looksLikeActionCommand(cmd)) {
            return false to ""
        }

        return try {
            val acc = ArfinAccessibilityService.instance
            val snapshot = acc?.captureInteractiveSnapshot(55)
                ?: "Accessibility Service NOT connected (can still open apps, YouTube search, calls, WhatsApp, volume, brightness, flashlight)."
            val appNames = phoneControl.listInstalledApps().map { it.appName }

            onStepProgress("কাজ পরিকল্পনা করছি...")
            val plan = aiEngine.planScreenActions(
                command = cmd,
                screenSnapshot = snapshot,
                installedAppNames = appNames,
                settings = settings
            )

            if (!plan.isDeviceAction || plan.steps.isEmpty()) {
                return false to ""
            }

            var needsAccessibilityHint = false
            plan.steps.forEachIndexed { index, step ->
                val ok = executeAtomicStep(step, index + 1, plan.steps.size, onStepProgress)
                if (!ok && stepRequiresAccessibility(step.action) && ArfinAccessibilityService.instance == null) {
                    needsAccessibilityHint = true
                }
                val waitMs = if (step.action == "OPEN_APP" || step.action == "YOUTUBE_SEARCH") {
                    maxOf(step.delayMs, 950L)
                } else {
                    step.delayMs
                }
                if (index < plan.steps.lastIndex) {
                    delay(waitMs)
                }
            }

            val finalReply = if (needsAccessibilityHint) {
                "${plan.replyBengali} (স্ক্রিনে অটো-ক্লিক/টাইপ করার জন্য ফোনের Accessibility সেটিংসে ARFIN চালু করে দাও।)"
            } else {
                plan.replyBengali
            }
            true to finalReply
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "AI screen planner fallback failed: ${e.message}")
            tryFastSingleCommand(cmd, onStepProgress)?.let { return true to it }
            false to ""
        }
    }

    private fun tryFastSingleCommand(
        cmd: String,
        onStepProgress: (String) -> Unit
    ): String? {
        val lower = cmd.lowercase().trim()

        if (lower.contains("flashlight on") || lower.contains("torch on") ||
            lower.contains("টর্চ অন") || lower.contains("ফ্ল্যাশলাইট অন") || lower.contains("লাইট জ্বালাও") || lower.contains("টর্চ জ্বালাও")
        ) {
            val res = phoneControl.toggleFlashlight(true)
            onStepProgress("ফ্ল্যাশলাইট অন")
            return if (res.isSuccess) "ফ্ল্যাশলাইট অন করে দিয়েছি।" else "ফ্ল্যাশলাইট অন করা যায়নি: ${res.exceptionOrNull()?.message}"
        }

        if (lower.contains("flashlight off") || lower.contains("torch off") ||
            lower.contains("টর্চ অফ") || lower.contains("ফ্ল্যাশলাইট অফ") || lower.contains("লাইট বন্ধ") || lower.contains("টর্চ বন্ধ")
        ) {
            val res = phoneControl.toggleFlashlight(false)
            onStepProgress("ফ্ল্যাশলাইট অফ")
            return if (res.isSuccess) "ফ্ল্যাশলাইট বন্ধ করে দিয়েছি।" else "ফ্ল্যাশলাইট বন্ধ করা যায়নি।"
        }

        if (lower in listOf("back", "go back", "ব্যাক", "ব্যাক যাও", "পিছনে যাও", "আগের পেজে যাও")) {
            val ok = ArfinAccessibilityService.instance?.navigateBack() == true
            onStepProgress("Back")
            return if (ok) "পিছনে ফিরেছি।" else "স্ক্রিন ব্যাক করতে Accessibility চালু করে দাও।"
        }

        if (lower in listOf("home", "go home", "হোম", "হোমে যাও", "হোম স্ক্রিন")) {
            val ok = ArfinAccessibilityService.instance?.navigateHome() == true
            onStepProgress("Home")
            return if (ok) "হোম স্ক্রিনে চলে এসেছি।" else "হোমে যেতে Accessibility চালু করে দাও।"
        }

        if (lower in listOf("scroll down", "নিচে নামো", "নিচে স্ক্রল করো", "স্ক্রল ডাউন", "নিচে যাও")) {
            val ok = ArfinAccessibilityService.instance?.performScrollDown() == true
            onStepProgress("Scroll Down")
            return if (ok) "নিচে স্ক্রল করেছি।" else "স্ক্রল করতে Accessibility চালু করে দাও।"
        }

        if (lower in listOf("scroll up", "উপরে ওঠো", "উপরে স্ক্রল করো", "স্ক্রল আপ", "উপরে যাও")) {
            val ok = ArfinAccessibilityService.instance?.performScrollUp() == true
            onStepProgress("Scroll Up")
            return if (ok) "উপরে স্ক্রল করেছি।" else "স্ক্রল করতে Accessibility চালু করে দাও।"
        }

        if (lower.contains("screenshot") || lower.contains("স্ক্রিনশট")) {
            val ok = ArfinAccessibilityService.instance?.takeSystemScreenshot() == true
            onStepProgress("Screenshot")
            return if (ok) "স্ক্রিনশট নিয়েছি।" else "স্ক্রিনশট নিতে Accessibility চালু করে দাও।"
        }

        if (lower == "volume up" || lower == "ভলিউম বাড়াও" || lower == "ভলিউম বাড়াও" || lower == "সাউন্ড বাড়াও") {
            val next = (phoneControl.getMediaVolumePercent() + 20).coerceAtMost(100)
            phoneControl.setMediaVolumePercent(next)
            onStepProgress("Volume $next%")
            return "মিডিয়া ভলিউম $next% করেছি।"
        }

        if (lower == "volume down" || lower == "ভলিউম কমাও" || lower == "সাউন্ড কমাও") {
            val next = (phoneControl.getMediaVolumePercent() - 20).coerceAtLeast(0)
            phoneControl.setMediaVolumePercent(next)
            onStepProgress("Volume $next%")
            return "মিডিয়া ভলিউম $next% করেছি।"
        }

        if (lower.startsWith("open ") && !lower.contains(" and ") && !lower.contains(" then ")) {
            val appQuery = cmd.substringAfter(" ", "").trim()
            if (appQuery.isNotBlank()) {
                val ok = phoneControl.launchAppByNameOrPackage(appQuery)
                onStepProgress("Open $appQuery")
                return if (ok) "$appQuery চালু করেছি।" else "\"$appQuery\" অ্যাপটি ফোনে খুঁজে পাইনি।"
            }
        }

        val bnOpenSuffixes = listOf(" খোলো", " খুলে দাও", " ওপেন করো", " চালু করো")
        bnOpenSuffixes.firstOrNull { lower.endsWith(it) }?.let { suffix ->
            val appQuery = cmd.dropLast(suffix.length).trim()
            if (appQuery.isNotBlank()) {
                val ok = phoneControl.launchAppByNameOrPackage(appQuery)
                onStepProgress("Open $appQuery")
                return if (ok) "$appQuery চালু করেছি।" else "\"$appQuery\" অ্যাপটি খুঁজে পাইনি।"
            }
        }

        return null
    }

    private suspend fun executeAtomicStep(
        step: ScreenActionStep,
        stepNum: Int,
        totalSteps: Int,
        onStepProgress: (String) -> Unit
    ): Boolean {
        val acc = ArfinAccessibilityService.instance
        val label = when (step.action) {
            "OPEN_APP" -> "[$stepNum/$totalSteps] ${step.target} খোলা হচ্ছে..."
            "YOUTUBE_SEARCH" -> "[$stepNum/$totalSteps] YouTube সার্চ: ${step.target}"
            "CLICK_TEXT" -> "[$stepNum/$totalSteps] ক্লিক: ${step.target}"
            "TAP_PERCENT" -> "[$stepNum/$totalSteps] ট্যাপ করা হচ্ছে..."
            "TYPE_TEXT" -> "[$stepNum/$totalSteps] লেখা হচ্ছে: ${step.text.take(24)}"
            "SCROLL_DOWN" -> "[$stepNum/$totalSteps] নিচে স্ক্রল..."
            "SCROLL_UP" -> "[$stepNum/$totalSteps] উপরে স্ক্রল..."
            else -> "[$stepNum/$totalSteps] ${step.action}"
        }
        onStepProgress(label)

        return when (step.action.uppercase()) {
            "OPEN_APP" -> phoneControl.launchAppByNameOrPackage(step.target)
            "CLICK_TEXT" -> acc?.clickByTextOrDesc(step.target) == true
            "TAP_PERCENT" -> acc?.clickAtPercent(step.xPct, step.yPct) == true
            "TYPE_TEXT" -> {
                val submit = step.target.equals("submit", ignoreCase = true) ||
                    step.text.endsWith("\n")
                val hint = if (step.target.equals("submit", ignoreCase = true)) null else step.target.ifBlank { null }
                acc?.typeTextSmart(step.text.trim(), hint, submitAction = submit) == true
            }
            "SCROLL_DOWN" -> acc?.performScrollDown() == true
            "SCROLL_UP" -> acc?.performScrollUp() == true
            "SWIPE_LEFT" -> acc?.performSwipe("left") == true
            "SWIPE_RIGHT" -> acc?.performSwipe("right") == true
            "BACK" -> acc?.navigateBack() == true
            "HOME" -> acc?.navigateHome() == true
            "RECENTS" -> acc?.openRecents() == true
            "NOTIFICATIONS" -> acc?.openNotificationsShade() == true
            "QUICK_SETTINGS" -> acc?.openQuickSettings() == true
            "SCREENSHOT" -> acc?.takeSystemScreenshot() == true
            "YOUTUBE_SEARCH" -> {
                phoneControl.searchYouTube(step.target)
                true
            }
            "FLASHLIGHT_ON" -> phoneControl.toggleFlashlight(true).isSuccess
            "FLASHLIGHT_OFF" -> phoneControl.toggleFlashlight(false).isSuccess
            "VOLUME_PERCENT" -> {
                val pct = step.target.filter { it.isDigit() }.toIntOrNull() ?: 70
                phoneControl.setMediaVolumePercent(pct)
                true
            }
            "BRIGHTNESS_PERCENT" -> {
                val pct = step.target.filter { it.isDigit() }.toIntOrNull() ?: 70
                phoneControl.setBrightnessPercent(pct)
            }
            "CALL" -> {
                val query = step.target.trim()
                val number = if (query.any { it.isDigit() } && query.count { it.isDigit() } >= 5) {
                    query
                } else {
                    phoneControl.searchContacts(query).firstOrNull()?.phoneNumber ?: query
                }
                if (number.isNotBlank()) {
                    phoneControl.initiatePhoneCall(number, directCallIfPermitted = true)
                    true
                } else false
            }
            "WHATSAPP" -> {
                val query = step.target.trim()
                val number = if (query.any { it.isDigit() } && query.count { it.isDigit() } >= 5) {
                    query
                } else {
                    phoneControl.searchContacts(query).firstOrNull()?.phoneNumber.orEmpty()
                }
                phoneControl.openWhatsAppMessage(number, step.text)
            }
            "WAIT" -> {
                delay(step.delayMs.coerceIn(300L, 2500L))
                true
            }
            else -> false
        }
    }

    private fun stepRequiresAccessibility(action: String): Boolean = action.uppercase() in setOf(
        "CLICK_TEXT",
        "TAP_PERCENT",
        "TYPE_TEXT",
        "SCROLL_DOWN",
        "SCROLL_UP",
        "SWIPE_LEFT",
        "SWIPE_RIGHT",
        "BACK",
        "HOME",
        "RECENTS",
        "NOTIFICATIONS",
        "QUICK_SETTINGS",
        "SCREENSHOT"
    )
}
