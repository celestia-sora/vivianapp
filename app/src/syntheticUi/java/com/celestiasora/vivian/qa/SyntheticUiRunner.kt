package com.celestiasora.vivian.qa

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.roundToInt

/** Platform-only runner. Package/hardware checked before any activity, tree read or input. */
class SyntheticUiRunner : Instrumentation() {
    private var count = 0
    private var stage = "target guard"
    private var host: SyntheticUiHost? = null

    private var allowWired = false
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        allowWired = arguments?.getString("allowQaPhone") == "yes"
        start()
    }

    override fun onStart() {
        started("target guard")
        var result = Activity.RESULT_CANCELED
        val summary = Bundle()
        try {
            check(allowedTarget(targetContext, allowWired)) { "Use the synthetic QA package on an Android Studio AVD." }
            check(targetContext.packageManager.checkPermission("android.permission.INTERNET", QA_ID) ==
                PackageManager.PERMISSION_DENIED) { "Refusing network-capable package." }
            // Compose tags exposed by testTagsAsResourceId need the service to request view IDs.
            val automation = uiAutomation
            automation.serviceInfo = automation.serviceInfo.apply {
                flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            }
            started("signed-out gateway")
            val gateway = launch("gateway")
            requireNode(byText("Sign in to Vivian"))
            // The production primary action would open Google. The fixture intercepts it locally.
            click(byText("Sign in"))
            requireNode(byText("Couldn't open a browser. Try again."))
            check(gateway.external.get() == 1)
            click(byText("Other sign-in methods"))
            click(byText("Sign in with email"))
            requireNode(byText("Back"))
            click(byText("Back"))
            requireNode(byText("Sign in to Vivian"))
            check(gateway.signIns.get() == 0)
            runOnMainSync { gateway.finish() }
            passed()

            started("dock drag, cancel and repeated selection")
            val shell = launch("shell")
            val from = bounds(requireNode(byDesc("Chat")))
            val to = bounds(requireNode(byDesc("More")))
            check(from.centerX() < to.centerX() && from.centerY() == to.centerY()) {
                "Phone fixture expects the bottom dock."
            }
            drag(from, to, cancel = true)
            requireNode(byText("Fixture: CHAT"))
            check(shell.nav.get() == 0)
            drag(from, to, cancel = false)
            requireNode(byText("Hold to pin"))
            check(shell.nav.get() == 1)
            click(byDesc("More"))
            check(shell.nav.get() == 1)
            passed()

            started("More search empty, type, clear and re-enter")
            val search = byTag("vivian-more-search")
            requireNode(byText("Plugins"))
            check(find(byDesc("Clear search")) == null) { "Search not initially empty." }
            setText(search, "nothing-matches-qa")
            requireNode(byText("No matching features"))
            click(byDesc("Clear search"))
            requireNode(byText("Plugins"))
            check(find(byDesc("Clear search")) == null)
            val edit = requireNode(search)
            if (edit.isFocused) edit.performAction(AccessibilityNodeInfo.ACTION_CLEAR_FOCUS)
            click(byDesc("Companion"))
            requireNode(byText("Fixture: COMPANION"))
            click(byDesc("More"))
            requireNode(search)
            check(find(byDesc("Clear search")) == null)
            passed()

            started("More to Settings, theme and back")
            requireNode(byText("Plugins"))
            click(byDesc("Settings"))
            requireNode(byText("Appearance"))
            click(byText("Dark mode"))
            until("theme callback") { shell.themeChanges.get() == 1 }
            requireNode(byText("App language"))
            requireNode(byText("Reply language"))
            passed()

            started("Settings check busy, repeated tap, completion and reactivation")
            val checkUpdate = { n: AccessibilityNodeInfo ->
                n.viewIdResourceName == "vivian-check-updates" ||
                    n.viewIdResourceName?.endsWith("/vivian-check-updates") == true
            }
            var node = find(checkUpdate)
            repeat(12) {
                if (node == null) {
                    scrollSettings()
                    SystemClock.sleep(220)
                    node = find(checkUpdate)
                }
            }
            val button = requireNotNull(node) { "Check for updates unreachable by scrolling." }
            val where = bounds(button)
            tap(where)
            until("first check") { shell.checks.get() == 1 }
            requireNode(byText("Checking GitHub…"))
            until("checking must disable the real row") { find(checkUpdate)?.isEnabled == false }
            tap(where)
            check(shell.checks.get() == 1) { "Duplicate check while busy." }
            runOnMainSync { shell.checking = false }
            requireNode(byText("You're on the latest version"))
            until("check re-enabled") { find(checkUpdate)?.isEnabled == true }
            tap(bounds(requireNode(checkUpdate)))
            until("next independent check") { shell.checks.get() == 2 }
            runOnMainSync { shell.checking = false }
            passed()

            started("Settings blank instructions measure, type and clear")
            val field = { n: AccessibilityNodeInfo -> n.isEditable }
            until("instructions field reachable") {
                if (find(field) != null) true else {
                    scrollSettings()
                    SystemClock.sleep(170)
                    false
                }
            }
            setText(field, "synthetic style")
            until("instructions character count") { find(byText("15 / 2000")) != null }
            setText(field, "")
            until("blank instructions character count") { find(byText("0 / 2000")) != null }
            requireNode(field).performAction(AccessibilityNodeInfo.ACTION_CLEAR_FOCUS)
            click(byDesc("Back"))
            requireNode(byText("Hold to pin"))
            passed()

            runOnMainSync { shell.finish() }
            started("focused Chat one-tap send, settled outgoing bubble and retry")
            val chat = launch("chat")
            val composer = { n: AccessibilityNodeInfo -> n.isEditable }
            setText(composer, "QA bubble")
            click(byDesc("Send"))
            until("one submit") { chat.sends.get() == 1 }
            // The animated proxy is intentionally hidden from accessibility. Check the final real row.
            val visibleBubble = requireNode(byText("QA bubble"))
            val finalComposer = requireNode(composer)
            check(bounds(visibleBubble).centerY() < bounds(finalComposer).centerY()) { "No bubble above composer." }
            check(finalComposer.text?.toString() != "QA bubble") { "Draft not cleared." }
            check(find(byDesc("Send")) == null) { "Send action still available for empty draft." }
            runOnMainSync { chat.failChat = true }
            click(byText("Retry"))
            until("one retry action") { chat.retries.get() == 1 }
            requireNode(byText("QA bubble"))
            check(chat.sends.get() == 1)
            passed()

            result = Activity.RESULT_OK
            summary.putString("result", "PASS")
        } catch (e: Exception) {
            // Only fixture names / our fixed assertion messages; no trees, credentials or payloads.
            summary.putString("result", "FAIL: " + stage + " (" + e.javaClass.simpleName + ": " +
                (e.message ?: "unknown").take(160) + ")")
        } finally {
            host?.let { runOnMainSync { it.finish() } }
            summary.putInt("passed", count)
            finish(result, summary)
        }
    }

    private fun started(name: String) {
        stage = name
        publish("START", statusCode = 1)
    }
    private fun passed() {
        count++
        publish("PASS", statusCode = 0)
    }
    private fun publish(phase: String, statusCode: Int) {
        // A stage marker is immediately available even if the Compose host process crashes.
        // Only fixed case names, never visible text, credentials or payloads.
        val marker = "$phase $stage"
        Log.i("VivianSyntheticQA", marker)
        sendStatus(statusCode, Bundle().apply {
            putString("case", stage)
            putString("marker", marker)
            putInt("passed", count)
        })
    }
    private fun launch(surface: String): SyntheticUiHost {
        val value = startActivitySync(Intent(targetContext, SyntheticUiHost::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("surface", surface).putExtra("allowQaPhone", allowWired)) as SyntheticUiHost
        host = value
        return value
    }

    private fun byTag(tag: String): (AccessibilityNodeInfo) -> Boolean = {
        it.viewIdResourceName == tag || it.viewIdResourceName?.endsWith("/" + tag) == true
    }
    private fun setText(match: (AccessibilityNodeInfo) -> Boolean, value: String) {
        val node = requireNode(match)
        if (!node.isFocused) click(match)
        val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value) }
        check(requireNode(match).performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) { "Field rejected edit." }
    }
    private fun byText(value: String): (AccessibilityNodeInfo) -> Boolean = {
        it.text?.toString() == value || it.contentDescription?.toString() == value
    }
    private fun scrollSettings() {
        val list = requireNode(byTag("vivian-settings-list"))
        if (list.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) ||
            list.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_DOWN.id)) return
        // Compose versions expose different directional accessibility actions.
        // Swipe strictly inside the synthetic Settings list, never screen coordinates guessed from another app.
        val box = bounds(list)
        val x = box.centerX()
        val fromY = box.top + (box.height() * .74f).roundToInt()
        val toY = box.top + (box.height() * .32f).roundToInt()
        drag(Rect(x - 1, fromY - 1, x + 1, fromY + 1), Rect(x - 1, toY - 1, x + 1, toY + 1), false)
    }

    private fun byDesc(value: String): (AccessibilityNodeInfo) -> Boolean = {
        it.contentDescription?.toString() == value
    }
    private fun find(match: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        val root = uiAutomation.rootInActiveWindow ?: return null
        // Never inspect another app's tree.
        if (root.packageName?.toString() != QA_ID) return null
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        pending.add(root)
        var seen = 0
        while (pending.isNotEmpty() && seen++ < 700) {
            val item = pending.removeFirst()
            if (item.isVisibleToUser && match(item) && !bounds(item).isEmpty) return item
            repeat(item.childCount) { item.getChild(it)?.let(pending::addLast) }
        }
        return null
    }
    private fun requireNode(match: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo {
        var found: AccessibilityNodeInfo? = null
        until("expected control in " + stage) { found = find(match); found != null }
        return requireNotNull(found)
    }
    private fun until(label: String, predicate: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 4200
        while (SystemClock.uptimeMillis() < deadline) {
            if (predicate()) return
            SystemClock.sleep(45)
        }
        error("Timed out: " + label)
    }
    private fun bounds(node: AccessibilityNodeInfo) = Rect().also(node::getBoundsInScreen)
    private fun click(match: (AccessibilityNodeInfo) -> Boolean) = tap(bounds(requireNode(match)))
    private fun tap(rect: Rect) {
        requireForeground()
        val t = SystemClock.uptimeMillis()
        inject(t, MotionEvent.ACTION_DOWN, rect.centerX(), rect.centerY())
        SystemClock.sleep(32)
        inject(t, MotionEvent.ACTION_UP, rect.centerX(), rect.centerY())
    }
    private fun drag(from: Rect, to: Rect, cancel: Boolean) {
        requireForeground()
        val t = SystemClock.uptimeMillis()
        inject(t, MotionEvent.ACTION_DOWN, from.centerX(), from.centerY())
        for (i in 1..12) {
            SystemClock.sleep(17)
            val x = from.centerX() + ((to.centerX() - from.centerX()) * i / 12f).roundToInt()
            val y = from.centerY() + ((to.centerY() - from.centerY()) * i / 12f).roundToInt()
            inject(t, MotionEvent.ACTION_MOVE, x, y)
        }
        inject(t, if (cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP, to.centerX(), to.centerY())
    }
    private fun requireForeground() {
        check(uiAutomation.rootInActiveWindow?.packageName?.toString() == QA_ID) {
            "Fixture not foreground; refusing input."
        }
    }
    private fun inject(t: Long, action: Int, x: Int, y: Int) {
        val event = MotionEvent.obtain(t, SystemClock.uptimeMillis(), action, x.toFloat(), y.toFloat(), 0)
        try {
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            check(uiAutomation.injectInputEvent(event, true)) { "Input injection failed." }
        } finally { event.recycle() }
    }
}
