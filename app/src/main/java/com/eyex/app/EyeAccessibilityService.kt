package com.eyex.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.graphics.Rect
import android.os.SystemClock

class EyeAccessibilityService : AccessibilityService() {

    private var lastClickTime = 0L
    private var lastTarget = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        log("EyeX 1.3 connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        val now = SystemClock.elapsedRealtime()

        if (now - lastClickTime < 1800) return

        val root = rootInActiveWindow ?: return

        if (findExplicitButton(root, 0)) {
            lastClickTime = now
            return
        }

        if (findPasswordField(root, 0)) {
            lastClickTime = now
        }
    }

    private fun findExplicitButton(
        node: AccessibilityNodeInfo,
        depth: Int
    ): Boolean {

        if (depth > 25) return false

        val description =
            node.contentDescription?.toString()?.lowercase() ?: ""

        val viewId =
            node.viewIdResourceName?.lowercase() ?: ""

        val labels = "$description $viewId"

        val keywords = listOf(
            "show password",
            "reveal password",
            "toggle password visibility",
            "password_visibility",
            "password_eye",
            "show passcode"
        )

        if (
            keywords.any { labels.contains(it) } &&
            node.isClickable &&
            node.isEnabled
        ) {
            return activate(node)
        }

        for (i in 0 until node.childCount) {

            val child = node.getChild(i) ?: continue

            val found = findExplicitButton(child, depth + 1)

            child.recycle()

            if (found) return true
        }

        return false
    }

    private fun findPasswordField(
        node: AccessibilityNodeInfo,
        depth: Int
    ): Boolean {

        if (depth > 25) return false

        if (node.isPassword && node.isVisibleToUser) {

            if (inspectPasswordContainer(node)) {
                return true
            }
        }

        for (i in 0 until node.childCount) {

            val child = node.getChild(i) ?: continue

            val found = findPasswordField(child, depth + 1)

            child.recycle()

            if (found) return true
        }

        return false
    }

    private fun inspectPasswordContainer(
        password: AccessibilityNodeInfo
    ): Boolean {

        val field = Rect()
        password.getBoundsInScreen(field)

        val density = resources.displayMetrics.density

        val verticalExtension = (24 * density).toInt()
        val horizontalExtension = (100 * density).toInt()

        val searchArea = Rect(
            field.left - horizontalExtension,
            field.top - verticalExtension,
            field.right + horizontalExtension,
            field.bottom + verticalExtension
        )

        var parent: AccessibilityNodeInfo? = password.parent

        var level = 0

        while (parent != null && level < 4) {

            for (i in 0 until parent.childCount) {

                val candidate = parent.getChild(i) ?: continue

                val bounds = Rect()
                candidate.getBoundsInScreen(bounds)

                val description =
                    candidate.contentDescription
                        ?.toString()?.lowercase() ?: ""

                val resource =
                    candidate.viewIdResourceName
                        ?.lowercase() ?: ""

                val className =
                    candidate.className
                        ?.toString()?.lowercase() ?: ""

                val labels = "$description $resource"

                val eyeHint = listOf(
                    "eye",
                    "visibility",
                    "password",
                    "show",
                    "reveal"
                ).any { labels.contains(it) }

                val buttonLike =
                    candidate.isClickable &&
                    candidate.isEnabled &&
                    (
                        className.contains("imagebutton") ||
                        className.contains("button")
                    )

                val insideSearchArea =
                    searchArea.contains(bounds.centerX(), bounds.centerY())

                val besideField =
                    bounds.right >= field.right - (8 * density).toInt() ||
                    bounds.left <= field.left + (8 * density).toInt()

                val verticallyRelated =
                    bounds.bottom >= field.top - verticalExtension &&
                    bounds.top <= field.bottom + verticalExtension

                val targetKey =
                    "${resource}_${bounds.flattenToString()}"

                if (
                    buttonLike &&
                    insideSearchArea &&
                    besideField &&
                    verticallyRelated &&
                    eyeHint &&
                    targetKey != lastTarget
                ) {

                    val success = activate(candidate)

                    candidate.recycle()

                    if (success) {
                        lastTarget = targetKey
                        parent.recycle()
                        return true
                    }

                    continue
                }

                candidate.recycle()
            }

            val next = parent.parent

            parent.recycle()

            parent = next
            level++
        }

        return false
    }

    private fun activate(
        node: AccessibilityNodeInfo
    ): Boolean {

        if (!node.isClickable || !node.isEnabled) {
            return false
        }

        val result = node.performAction(
            AccessibilityNodeInfo.ACTION_CLICK
        )

        if (result) {
            log("Password visibility control activated")
        }

        return result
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
