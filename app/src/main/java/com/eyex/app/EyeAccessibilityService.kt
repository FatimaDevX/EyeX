package com.eyex.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.graphics.Rect
import android.os.SystemClock

class EyeAccessibilityService : AccessibilityService() {

    private var lastClickTime = 0L

    private val clickDelay = 1500L

    override fun onServiceConnected() {
        super.onServiceConnected()
        log("EyeX 1.2 connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        val now = SystemClock.elapsedRealtime()

        if (now - lastClickTime < clickDelay) return

        val root = rootInActiveWindow ?: return

        if (findExplicitRevealButton(root, 0)) {
            lastClickTime = now
            log("Explicit password visibility button activated")
            return
        }

        if (findPasswordFields(root, 0)) {
            lastClickTime = now
            log("Password visibility candidate activated")
        }
    }

    private fun findExplicitRevealButton(
        node: AccessibilityNodeInfo,
        depth: Int
    ): Boolean {

        if (depth > 25) return false

        val description =
            node.contentDescription?.toString()?.lowercase() ?: ""

        val text =
            node.text?.toString()?.lowercase() ?: ""

        val labels = "$description $text"

        val revealLabels = listOf(
            "show password",
            "reveal password",
            "show passcode",
            "reveal password field",
            "toggle password visibility",
            "show text",
            "password visibility"
        )

        if (revealLabels.any { labels.contains(it) }) {

            if (clickNodeOrParent(node)) {
                return true
            }
        }

        for (i in 0 until node.childCount) {

            val child = node.getChild(i) ?: continue

            val found = findExplicitRevealButton(child, depth + 1)

            child.recycle()

            if (found) return true
        }

        return false
    }

    private fun findPasswordFields(
        node: AccessibilityNodeInfo,
        depth: Int
    ): Boolean {

        if (depth > 25) return false

        if (node.isPassword && node.isVisibleToUser) {

            if (findNearbyEyeButton(node)) {
                return true
            }
        }

        for (i in 0 until node.childCount) {

            val child = node.getChild(i) ?: continue

            val found = findPasswordFields(child, depth + 1)

            child.recycle()

            if (found) return true
        }

        return false
    }

    private fun findNearbyEyeButton(
        password: AccessibilityNodeInfo
    ): Boolean {

        val passwordBounds = Rect()

        password.getBoundsInScreen(passwordBounds)

        val density = resources.displayMetrics.density

        val maxDistance = (96 * density).toInt()

        var ancestor: AccessibilityNodeInfo? = password.parent

        var level = 0

        while (ancestor != null && level < 4) {

            for (i in 0 until ancestor.childCount) {

                val candidate = ancestor.getChild(i) ?: continue

                if (candidate == password) {
                    candidate.recycle()
                    continue
                }

                val bounds = Rect()

                candidate.getBoundsInScreen(bounds)

                val className =
                    candidate.className?.toString()?.lowercase() ?: ""

                val description =
                    candidate.contentDescription?.toString()?.lowercase() ?: ""

                val text =
                    candidate.text?.toString()?.lowercase() ?: ""

                val labels = "$description $text"

                val isButton =
                    candidate.isClickable ||
                    candidate.isFocusable

                val isButtonClass =
                    className.contains("button") ||
                    className.contains("imageview") ||
                    className.contains("imagebutton")

                val verticallyAligned =
                    bounds.bottom >= passwordBounds.top &&
                    bounds.top <= passwordBounds.bottom

                val isToRight =
                    bounds.left >= passwordBounds.right - (8 * density).toInt()

                val closeEnough =
                    bounds.left - passwordBounds.right <= maxDistance

                val hasVisibilityHint =
                    labels.contains("eye") ||
                    labels.contains("visibility") ||
                    labels.contains("visible") ||
                    labels.contains("show")

                val likelyEyeButton =
                    isButton &&
                    isButtonClass &&
                    verticallyAligned &&
                    isToRight &&
                    closeEnough

                if (
                    likelyEyeButton &&
                    (hasVisibilityHint || isButtonClass)
                ) {

                    if (clickNodeOrParent(candidate)) {

                        candidate.recycle()
                        ancestor.recycle()

                        return true
                    }
                }

                candidate.recycle()
            }

            val next = ancestor.parent

            ancestor.recycle()

            ancestor = next
            level++
        }

        return false
    }

    private fun clickNodeOrParent(
        node: AccessibilityNodeInfo
    ): Boolean {

        var current: AccessibilityNodeInfo? = node
        var level = 0

        while (current != null && level < 4) {

            if (
                current.isClickable &&
                current.isEnabled &&
                current.isVisibleToUser
            ) {

                val clicked = current.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK
                )

                if (clicked) {
                    current.recycle()
                    return true
                }
            }

            val next = current.parent

            current.recycle()

            current = next
            level++
        }

        return false
    }

    private fun log(message: String) {

        val prefs = getSharedPreferences(
            "eyex_diagnostics",
            MODE_PRIVATE
        )

        val old = prefs.getString("log", "") ?: ""

        prefs.edit()
            .putString(
                "log",
                (old + "\n" + message).takeLast(5000)
            )
            .apply()
    }

    override fun onInterrupt() {
        log("EyeX interrupted")
    }
}
