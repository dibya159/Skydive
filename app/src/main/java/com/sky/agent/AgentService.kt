package com.sky.agent

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo as Node
import android.widget.Button
import android.widget.Toast
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AgentService : AccessibilityService() {
    companion object { @Volatile var instance: AgentService? = null }
    private val main = Handler(Looper.getMainLooper())
    private var nodes = listOf<Node>()
    private var stopView: View? = null
    private val risky = Regex("\\b(send|pay|buy|delete|remove|order|confirm|post|submit|transfer|call|install)|भेज|हटा", RegexOption.IGNORE_CASE)

    override fun onServiceConnected() { instance = this }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun textOf(n: Node) =
        if (n.isPassword) "[password]" else (n.text ?: n.contentDescription)?.toString()?.take(120) ?: ""

    private fun deepText(n: Node): String =
        textOf(n) + (0 until n.childCount).joinToString("") { i -> n.getChild(i)?.let { " " + deepText(it) } ?: "" }

    fun screen(): String {
        nodes = emptyList()
        val root = rootInActiveWindow ?: return "(screen not readable)"
        // Never send our own settings screen (it has keys) to the model
        if (root.packageName?.toString() == packageName) return "(Sky's own screen. Use open.)"
        val found = mutableListOf<Node>()
        val out = StringBuilder("app=${root.packageName}\n")
        fun walk(n: Node) {
            val t = textOf(n)
            if (n.isVisibleToUser && found.size < 150 && (t.isNotEmpty() || n.isClickable || n.isEditable || n.isScrollable)) {
                out.append("${found.size}: \"$t\"")
                if (n.isClickable) out.append(" clickable")
                if (n.isEditable) out.append(" editable")
                if (n.isScrollable) out.append(" scrollable")
                out.append('\n')
                found.add(n)
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it) }
        }
        walk(root)
        nodes = found
        return out.toString()
    }

    fun tap(id: Int): String {
        val n = nodes.getOrNull(id) ?: return "bad id"
        var target: Node? = n
        while (target != null && !target.isClickable) target = target.parent
        val words = deepText(target ?: n).take(200)
        if (risky.containsMatchIn(words) && !confirm("Tap: $words")) return "user said no; do not retry"
        if (target?.performAction(Node.ACTION_CLICK) == true) return "tapped"
        val r = Rect()
        n.getBoundsInScreen(r)
        val path = Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 80)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        return "tap gesture sent"
    }

    fun type(id: Int, text: String): String {
        val n = nodes.getOrNull(id) ?: return "bad id"
        if (n.isPassword) return "the user must type passwords"
        val b = Bundle().apply { putCharSequence(Node.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
        return if (n.performAction(Node.ACTION_SET_TEXT, b)) "typed" else "not editable"
    }

    fun scroll(id: Int, down: Boolean): String {
        val n = nodes.getOrNull(id) ?: return "bad id"
        val action = if (down) Node.ACTION_SCROLL_FORWARD else Node.ACTION_SCROLL_BACKWARD
        return if (n.performAction(action)) "scrolled" else "cannot scroll"
    }

    fun open(name: String): String {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        val app = apps.firstOrNull { it.loadLabel(pm).toString().equals(name, true) }
            ?: apps.firstOrNull { it.loadLabel(pm).toString().contains(name, true) }
            ?: return "app not found"
        val intent = pm.getLaunchIntentForPackage(app.activityInfo.packageName) ?: return "cannot open"
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "opened"
    }

    private fun confirm(message: String): Boolean {
        val latch = CountDownLatch(1)
        var ok = false
        main.post {
            val d = AlertDialog.Builder(ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault_Dialog_Alert))
                .setTitle("Sky: allow?").setMessage(message)
                .setPositiveButton("Allow") { _, _ -> ok = true }
                .setNegativeButton("No", null)
                .setOnDismissListener { latch.countDown() }
                .create()
            d.window?.setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
            d.show()
        }
        val answered = latch.await(60, TimeUnit.SECONDS)
        Thread.sleep(500)
        return answered && ok
    }

    fun toast(message: String) = main.post { Toast.makeText(this, message, Toast.LENGTH_LONG).show() }

    fun showStop(onStop: () -> Unit) = main.post {
        val button = Button(this).apply { text = "STOP"; setOnClickListener { onStop() } }
        val lp = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        (getSystemService(WINDOW_SERVICE) as WindowManager).addView(button, lp)
        stopView = button
    }

    fun hideStop() = main.post {
        stopView?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        stopView = null
    }
}
