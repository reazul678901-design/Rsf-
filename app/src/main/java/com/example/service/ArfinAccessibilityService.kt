package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreenNodeSummary(
    val index: Int,
    val text: String,
    val desc: String,
    val resourceId: String,
    val className: String,
    val clickable: Boolean,
    val editable: Boolean,
    val scrollable: Boolean,
    val centerX: Int,
    val centerY: Int
)

class ArfinAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        captureActiveScreenText()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        captureActiveScreenText()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        _isConnected.value = false
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun captureActiveScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        collectText(root, sb, 0)
        val text = sb.toString().trim()
        _lastScreenText.value = text
        return text
    }

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 14) return
        val txt = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        if (!txt.isNullOrBlank()) sb.appendLine(txt)
        else if (!desc.isNullOrBlank()) sb.appendLine("[$desc]")
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), sb, depth + 1)
        }
    }

    fun captureInteractiveNodes(maxNodes: Int = 60): List<ScreenNodeSummary> {
        val root = rootInActiveWindow ?: return emptyList()
        val dm = resources.displayMetrics
        val list = mutableListOf<ScreenNodeSummary>()
        val rect = Rect()

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 18 || list.size >= maxNodes) return
            node.getBoundsInScreen(rect)
            val txt = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            val resId = node.viewIdResourceName?.substringAfterLast("/")?.trim().orEmpty()
            val cls = node.className?.toString()?.substringAfterLast(".")?.trim().orEmpty()
            val editable = node.isEditable || cls.contains("EditText", ignoreCase = true)
            val clickable = node.isClickable || editable
            val scrollable = node.isScrollable
            val visible = node.isVisibleToUser && rect.width() > 4 && rect.height() > 4 &&
                rect.centerX() in 0..dm.widthPixels && rect.centerY() in 0..dm.heightPixels

            if (visible && (clickable || editable || scrollable || txt.isNotBlank() || desc.isNotBlank())) {
                list.add(
                    ScreenNodeSummary(
                        index = list.size,
                        text = txt.take(80),
                        desc = desc.take(80),
                        resourceId = resId.take(40),
                        className = cls,
                        clickable = clickable,
                        editable = editable,
                        scrollable = scrollable,
                        centerX = rect.centerX(),
                        centerY = rect.centerY()
                    )
                )
            }
            for (i in 0 until node.childCount) {
                if (list.size >= maxNodes) break
                traverse(node.getChild(i), depth + 1)
            }
        }
        traverse(root, 0)
        return list
    }

    fun captureInteractiveSnapshot(maxNodes: Int = 55): String {
        val root = rootInActiveWindow ?: return "Accessibility connected, but active window root is empty."
        val pkg = root.packageName?.toString().orEmpty()
        val dm = resources.displayMetrics
        val nodes = captureInteractiveNodes(maxNodes)
        if (nodes.isEmpty()) return "Package: $pkg (no visible nodes)"
        val sb = StringBuilder()
        sb.appendLine("Package: $pkg (${dm.widthPixels}x${dm.heightPixels})")
        nodes.forEach { n ->
            val flags = buildString {
                if (n.clickable) append("[CLICK]")
                if (n.editable) append("[EDIT]")
                if (n.scrollable) append("[SCROLL]")
            }
            val label = listOf(n.text, n.desc, n.resourceId).filter { it.isNotBlank() }.joinToString(" | ")
            val xPct = ((n.centerX * 100f) / dm.widthPixels.coerceAtLeast(1)).toInt()
            val yPct = ((n.centerY * 100f) / dm.heightPixels.coerceAtLeast(1)).toInt()
            sb.appendLine("#${n.index} $flags @(${xPct}%,${yPct}%) ${n.className}: $label")
        }
        return sb.toString().trim()
    }

    fun clickByTextOrDesc(query: String): Boolean {
        val clean = query.trim()
        if (clean.isBlank()) return false
        val root = rootInActiveWindow ?: return false
        val candidates = expandQueryAliases(clean)

        val allNodes = mutableListOf<AccessibilityNodeInfo>()
        fun collect(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 18) return
            if (node.isVisibleToUser) allNodes.add(node)
            for (i in 0 until node.childCount) collect(node.getChild(i), depth + 1)
        }
        collect(root, 0)

        fun nodeMatches(n: AccessibilityNodeInfo, exact: Boolean): Boolean {
            val fields = listOf(
                n.text?.toString()?.trim().orEmpty(),
                n.contentDescription?.toString()?.trim().orEmpty(),
                n.viewIdResourceName?.substringAfterLast("/")?.trim().orEmpty()
            )
            return candidates.any { cand ->
                fields.any { f ->
                    f.isNotBlank() && if (exact) f.equals(cand, ignoreCase = true) else f.contains(cand, ignoreCase = true)
                }
            }
        }

        val target = allNodes.firstOrNull { nodeMatches(it, exact = true) }
            ?: allNodes.firstOrNull { nodeMatches(it, exact = false) }
            ?: return false

        var clickableNode: AccessibilityNodeInfo? = target
        var hops = 0
        while (clickableNode != null && !clickableNode.isClickable && hops < 4) {
            clickableNode = clickableNode.parent
            hops++
        }
        if (clickableNode != null && clickableNode.isClickable) {
            if (clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
        }
        val rect = Rect()
        target.getBoundsInScreen(rect)
        return if (!rect.isEmpty) {
            performTap(rect.centerX().toFloat(), rect.centerY().toFloat())
        } else {
            false
        }
    }

    private fun expandQueryAliases(raw: String): List<String> {
        val lower = raw.lowercase()
        val extras = when {
            lower.contains("সার্চ") || lower.contains("খোঁজ") || lower.contains("খোজ") -> listOf("search", "খোঁজ", "সার্চ", "query")
            lower.contains("পাঠা") || lower.contains("সেন্ড") -> listOf("send", "পাঠান", "submit", "post")
            lower.contains("লাইক") -> listOf("like", "লাইক")
            lower.contains("সাবস্ক্রাইব") -> listOf("subscribe", "সাবস্ক্রাইব")
            lower.contains("কমেন্ট") -> listOf("comment", "comments", "মন্তব্য")
            lower.contains("শেয়ার") -> listOf("share", "শেয়ার")
            lower.contains("প্লে") || lower.contains("চালাও") -> listOf("play", "watch", "open")
            lower.contains("পজ") || lower.contains("থামাও") -> listOf("pause", "stop")
            lower.contains("বন্ধ") || lower.contains("ক্লোজ") -> listOf("close", "dismiss", "cancel")
            lower.contains("সেটিংস") -> listOf("settings", "সেটিংস")
            lower.contains("নেক্সট") || lower.contains("পরের") -> listOf("next", "skip", "forward")
            lower.contains("ব্যাক") || lower.contains("ফিরো") -> listOf("back", "navigate up")
            else -> emptyList()
        }
        return (listOf(raw) + extras).distinct()
    }

    fun clickAtPercent(xPercent: Float, yPercent: Float): Boolean {
        val dm = resources.displayMetrics
        val x = (xPercent.coerceIn(0.02f, 0.98f) * dm.widthPixels)
        val y = (yPercent.coerceIn(0.02f, 0.98f) * dm.heightPixels)
        return performTap(x, y)
    }

    fun performSwipe(direction: String): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        val path = Path().apply {
            when (direction.lowercase()) {
                "up" -> {
                    moveTo(w * 0.5f, h * 0.30f)
                    lineTo(w * 0.5f, h * 0.75f)
                }
                "left" -> {
                    moveTo(w * 0.85f, h * 0.5f)
                    lineTo(w * 0.15f, h * 0.5f)
                }
                "right" -> {
                    moveTo(w * 0.15f, h * 0.5f)
                    lineTo(w * 0.85f, h * 0.5f)
                }
                else -> { // down / scroll down
                    moveTo(w * 0.5f, h * 0.74f)
                    lineTo(w * 0.5f, h * 0.26f)
                }
            }
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 320L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performScrollDown(): Boolean = performSwipe("down")
    fun performScrollUp(): Boolean = performSwipe("up")

    fun performTap(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 70L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun typeTextSmart(
        text: String,
        targetHint: String? = null,
        submitAction: Boolean = false
    ): Boolean {
        val root = rootInActiveWindow ?: return false
        val editables = mutableListOf<AccessibilityNodeInfo>()
        fun collectEditables(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 18) return
            val cls = node.className?.toString().orEmpty()
            if (node.isVisibleToUser && (node.isEditable || cls.contains("EditText", ignoreCase = true))) {
                editables.add(node)
            }
            for (i in 0 until node.childCount) collectEditables(node.getChild(i), depth + 1)
        }
        collectEditables(root, 0)

        val hintClean = targetHint?.trim().orEmpty()
        val chosen = if (hintClean.isNotBlank()) {
            editables.firstOrNull { n ->
                val combined = "${n.text?.toString().orEmpty()} ${n.contentDescription?.toString().orEmpty()} ${n.hintText?.toString().orEmpty()} ${n.viewIdResourceName.orEmpty()}"
                combined.contains(hintClean, ignoreCase = true)
            } ?: root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: editables.firstOrNull()
        } else {
            root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: editables.firstOrNull()
        } ?: return false

        chosen.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        chosen.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val typed = chosen.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (typed && submitAction) {
            var submitted = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                submitted = chosen.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
            if (!submitted) {
                clickByTextOrDesc("search") || clickByTextOrDesc("send") || clickByTextOrDesc("go")
            }
        }
        return typed
    }

    fun performTypeInFocusedField(text: String): Boolean = typeTextSmart(text)

    fun navigateHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun navigateBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun openRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun openNotificationsShade(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    fun openQuickSettings(): Boolean = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
    fun openPowerDialog(): Boolean = performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
    fun lockScreen(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        else false

    fun takeSystemScreenshot(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        else false

    companion object {
        @Volatile
        var instance: ArfinAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _lastScreenText = MutableStateFlow("")
        val lastScreenText: StateFlow<String> = _lastScreenText.asStateFlow()
    }
}

