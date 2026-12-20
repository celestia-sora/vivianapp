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
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt

/** Platform-only runner. Package/hardware checked before any activity, tree read or input. */
class SyntheticUiRunner : Instrumentation() {
    private var count = 0
    private var stage = "target guard"
    private var step = ""
    private var host: SyntheticUiHost? = null

    private var allowWired = false
    private var onlyChat = false

    override fun onCreate(arguments: Bundle?) {
        onlyChat = arguments?.getString("onlyChat") == "yes"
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
                flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                    android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            }
            if (!onlyChat) {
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
            checkpoint("waiting for Chat fixture")
            requireNode(byText("Fixture: CHAT"))
            val chatTab = byTag("vivian-dock-chat")
            val moreTab = byTag("vivian-dock-more")
            var from = Rect()
            var to = Rect()
            until("visible horizontal track") {
                val a = find(chatTab)?.let(::bounds) ?: return@until false
                val b = find(moreTab)?.let(::bounds) ?: return@until false
                val overlap = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
                if (a.centerX() >= b.centerX() || overlap < minOf(a.height(), b.height()) * .75) return@until false
                from = a
                to = b
                !coveredByIme(a) && !coveredByIme(b)
            }
            checkpoint("cancel horizontal drag")
            drag(from, to, cancel = true)
            checkpoint("waiting for Chat fixture")
            requireNode(byText("Fixture: CHAT"))
            check(shell.nav.get() == 0)
            checkpoint("commit horizontal drag")
            drag(from, to, cancel = false)
            checkpoint("verify More tab content")
            requireNode(byText("Hold to pin"))
            check(shell.nav.get() == 1)
            click(byDesc("More"))
            check(shell.nav.get() == 1)
            passed()

            started("More search empty, type, clear and re-enter")
            val searchTag = byTag("vivian-more-search")
            val search = { n: AccessibilityNodeInfo -> n.isEditable &&
                (searchTag(n) || n.contentDescription?.toString() == "Search") }
            checkpoint("initial Plugins card and empty Search")
            requireNode(byText("Plugins"))
            requireNode(search)
            check(find(byDesc("Clear search")) == null) { "Search not initially empty." }
            checkpoint("focus Search and type a no-match query")
            setText(search, "nothing-matches-qa")
            checkpoint("verify no-match feedback after accepted text")
            // Verify the results once the fixture window is back from the keyboard's accessibility window.
            dismissFixtureIme(shell)
            val emptyState = byTag("vivian-more-empty")
            requireNode { n -> emptyState(n) && byText("No matching features")(n) }
            check(find(byText("Plugins")) == null) { "Nonmatching cards still visible." }
            checkpoint("refocus Search and tap the Clear control")
            click(search)
            val clearTag = byTag("vivian-more-clear")
            click { n -> clearTag(n) || n.contentDescription?.toString() == "Clear search" }
            checkpoint("confirm query cleared by the first tap")
            until("clear query removed the Clear button") { find(clearTag) == null && find(byDesc("Clear search")) == null }
            checkpoint("dismiss IME before checking the full restored grid")
            dismissFixtureIme(shell)
            requireNode(byText("Plugins"))
            checkpoint("dismiss Search IME, then leave to Companion")
            dismissFixtureIme(shell)
            click(byDesc("Companion"))
            requireNode(byText("Fixture: COMPANION"))
            until("one Companion navigation") { shell.nav.get() == 2 }
            checkpoint("re-enter More and confirm empty Search")
            click(byDesc("More"))
            requireNode(search)
            requireNode(byText("Plugins"))
            until("one re-entry to More") { shell.nav.get() == 3 }
            check(find(byDesc("Clear search")) == null) { "Search survived leaving More." }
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
            checkpoint("scroll to Check for updates and start the check")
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
            requireNotNull(node) { "Check for updates unreachable by scrolling." }
            click(checkUpdate)
            until("first check") { shell.checks.get() == 1 }
            checkpoint("observe busy feedback and verify duplicate tap is ignored")
            requireNode(byText("Checking GitHub…"))
            until("checking must disable the real row") { find(checkUpdate)?.isEnabled == false }
            tap(bounds(requireNode(checkUpdate)))
            SystemClock.sleep(150)
            check(shell.checks.get() == 1) { "Duplicate check while busy." }
            checkpoint("observe completion and allow a second independent check")
            runOnMainSync { shell.checking = false }
            requireNode(byText("You're on the latest version"))
            until("check re-enabled") { find(checkUpdate)?.isEnabled == true }
            click(checkUpdate)
            until("next independent check") { shell.checks.get() == 2 }
            runOnMainSync { shell.checking = false }
            passed()

            started("Settings blank instructions measure, type and clear")
            val instructionsTag = byTag("vivian-personality-field")
            val field = { n: AccessibilityNodeInfo -> n.isEditable && instructionsTag(n) }
            checkpoint("scroll to the actual blank Instructions field")
            until("instructions field reachable") {
                if (find(field) != null) true else {
                    scrollSettings()
                    SystemClock.sleep(170)
                    false
                }
            }
            checkpoint("focus blank Instructions, type and clear")
            setText(field, "synthetic style")
            until("instructions character count") { find(byText("15 / 2000")) != null }
            setText(field, "")
            until("blank instructions character count") { find(byText("0 / 2000")) != null }
            checkpoint("dismiss Instructions IME and return to More")
            dismissFixtureIme(shell)
            click(byDesc("Back"))
            checkpoint("verify More tab content")
            requireNode(byText("Hold to pin"))
            passed()

            runOnMainSync { shell.finish() }
            }
            started("focused Chat one-tap send, settled outgoing bubble and retry")
            val chat = launch("chat")
            val composer = { n: AccessibilityNodeInfo -> n.isEditable }
            checkpoint("focus composer and enter draft")
            setText(composer, "QA bubble")
            until("composer stays focused before first send") { find(composer)?.isFocused == true }
            checkpoint("first actual tap on Send with composer still focused")
            click(byDesc("Send"))
            until("one submit") { chat.sends.get() == 1 }
            // Animated proxy is hidden from accessibility; don't match the editable draft.
            checkpoint("outgoing bubble settles and composer clears")
            val bubbleText = byText("QA bubble")
            val visibleBubble = requireNode { !it.isEditable && bubbleText(it) }
            val finalComposer = requireNode(composer)
            check(bounds(visibleBubble).centerY() < bounds(finalComposer).centerY()) { "No bubble above composer." }
            check(finalComposer.text?.toString() != "QA bubble") { "Draft not cleared." }
            check(find(byDesc("Send")) == null) { "Send action still available for empty draft." }
            checkpoint("show retry and confirm no additional send")
            runOnMainSync { chat.failChat = true }
            click(byText("Retry"))
            until("one retry action") { chat.retries.get() == 1 }
            requireNode(byText("QA bubble"))
            check(chat.sends.get() == 1)
            passed()

            result = Activity.RESULT_OK
            summary.putString("result", "PASS")
        } catch (e: Exception) {
            val currentHost = host
            runOnMainSync {
                summary.putBoolean("fixtureHostFocused", currentHost?.hasWindowFocus() == true)
                summary.putBoolean("fixtureHostFinishing", currentHost?.isFinishing == true)
                summary.putString("fixtureSurface", currentHost?.intent?.getStringExtra("surface").orEmpty())
            }
            summary.putBoolean("fixtureAccessibilityRoot", fixtureRoot() != null)
            // Only fixture names / our fixed assertion messages; no trees, credentials or payloads.
            summary.putString("result", "FAIL: " + stage + (if (step.isEmpty()) "" else " / " + step) +
                " (" + e.javaClass.simpleName + ": " +
                (e.message ?: "unknown").take(160) + ")")
        } finally {
            host?.let { runOnMainSync { it.finish() } }
            summary.putInt("passed", count)
            finish(result, summary)
        }
    }

    private fun started(name: String) {
        stage = name
        step = ""
        publish("START", statusCode = 1)
    }
    private fun checkpoint(name: String) {
        step = name
        publish("STEP", statusCode = 2)
    }
    private fun passed() {
        count++
        publish("PASS", statusCode = 0)
    }
    private fun publish(phase: String, statusCode: Int) {
        // A stage marker is immediately available even if the Compose host process crashes.
        // Only fixed case names, never visible text, credentials or payloads.
        val marker = "$phase $stage" + if (phase == "STEP") " / $step" else ""
        Log.i("VivianSyntheticQA", marker)
        sendStatus(statusCode, Bundle().apply {
            putString("case", stage)
            putString("marker", marker)
            putInt("passed", count)
        })
    }
    private fun launch(surface: String): SyntheticUiHost {
        val value = startActivitySync(Intent(targetContext, SyntheticUiHost::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK).putExtra("surface", surface).putExtra("allowQaPhone", allowWired)) as SyntheticUiHost
        host = value
        return value
    }

    private fun byTag(tag: String): (AccessibilityNodeInfo) -> Boolean = {
        it.viewIdResourceName == tag || it.viewIdResourceName?.endsWith("/" + tag) == true
    }
    private fun setText(match: (AccessibilityNodeInfo) -> Boolean, value: String) {
        val node = requireNode(match)
        if (!node.isFocused) {
            click(match)
            until("editable control receives input focus") { find(match)?.isFocused == true }
        }
        val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value) }
        // Retry only a rejected accessibility operation, not an accepted edit or a user tap.
        until("focused editable control accepts text") {
            val field = find(match)
            field?.isFocused == true && field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        }
        if (value.isNotEmpty()) until("edit is visible in the real control") {
            find(match)?.text?.toString() == value
        }
    }
    private fun dismissFixtureIme(activity: SyntheticUiHost) {
        // Target the fixture's own window. A delayed BACK might instead navigate the actual app.
        requireForeground()
        var hideRequested = false
        var clearSince: Long? = null
        until("fixture IME retracted") {
            var visible: Boolean? = null
            runOnMainSync {
                val decor = activity.window.decorView
                visible = ViewCompat.getRootWindowInsets(decor)?.isVisible(WindowInsetsCompat.Type.ime())
                if (visible == true && !hideRequested) {
                    WindowCompat.getInsetsController(activity.window, decor).hide(WindowInsetsCompat.Type.ime())
                    hideRequested = true
                }
            }
            val now = SystemClock.uptimeMillis()
            if (visible == false) {
                if (clearSince == null) clearSince = now
            } else {
                clearSince = null
            }
            clearSince?.let { now - it >= 200L && fixtureRoot() != null } == true
        }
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
        val root = fixtureRoot() ?: return null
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
        until("expected control in " + step.ifEmpty { stage }) { found = find(match); found != null }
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
    private fun click(match: (AccessibilityNodeInfo) -> Boolean) {
        // Wait for the same unobscured coordinates for two polls, then touch only once.
        // A keyboard or focus transition can move a matched Compose node between frames.
        var previous: Rect? = null
        var ready: Rect? = null
        var positionSince = SystemClock.uptimeMillis()
        until("stable touch location in " + step.ifEmpty { stage }) {
            val found = find(match)?.let(::bounds)?.takeUnless(::coveredByIme)
            val now = SystemClock.uptimeMillis()
            if (found != previous || found == null) positionSince = now
            val stable = found != null && now - positionSince >= 220L
            previous = found
            if (stable) ready = found
            stable
        }
        tap(requireNotNull(ready))
    }
    private fun coveredByIme(rect: Rect) = uiAutomation.windows.any { window ->
        window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD &&
            Rect().also(window::getBoundsInScreen).contains(rect.centerX(), rect.centerY())
    }
    private fun tap(rect: Rect) {
        requireForeground()
        check(!coveredByIme(rect)) { "Control center is covered by the IME; refusing input." }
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
    private fun fixtureRoot(): AccessibilityNodeInfo? {
        uiAutomation.rootInActiveWindow?.let { root ->
            if (root.packageName?.toString() == QA_ID) return root
        }
        val windows = uiAutomation.windows
        // Some Android versions treat the IME as active. In that case, get only the
        // focused fixture application tree; never traverse IME or another app's content.
        if (windows.none { it.isActive && it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }) return null
        return windows.asSequence().filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused }
            .mapNotNull { it.root }.firstOrNull { it.packageName?.toString() == QA_ID }
    }
    private fun requireForeground() {
        check(fixtureRoot() != null) { "Fixture not foreground; refusing input." }
    }
    private fun inject(t: Long, action: Int, x: Int, y: Int) {
        val event = MotionEvent.obtain(t, SystemClock.uptimeMillis(), action, x.toFloat(), y.toFloat(), 0)
        try {
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            check(uiAutomation.injectInputEvent(event, true)) { "Input injection failed." }
        } finally { event.recycle() }
    }
}
