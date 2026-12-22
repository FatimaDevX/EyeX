package com.eyex.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.os.SystemClock

class EyeAccessibilityService : AccessibilityService() {

    private var lastClickTime = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        val now = SystemClock.elapsedRealtime()

        if (now - lastClickTime < 2000) return

        val root = rootInActiveWindow ?: return

        if (findPasswordEye(root, 0)) {
            lastClickTime = now
        }
    }

    private fun findPasswordEye(
        node: AccessibilityNodeInfo,
        depth: Int
    ): Boolean {

        if (depth > 20) return false

        val description =
            node.contentDescription?.toString()?.lowercase() ?: ""

        val text =
            node.text?.toString()?.lowercase() ?: ""

        val labels = "$description $text"

        val isShowPassword =
            labels.contains("show password") ||
            labels.contains("reveal password") ||
            labels.contains("show passcode") ||
            labels.contains("reveal password field")

        if (isShowPassword && node.isEnabled) {

            var target: AccessibilityNodeInfo? = node

            while (target != null) {

                if (target.isClickable && target.isEnabled) {

                    val clicked = target.performAction(
                        AccessibilityNodeInfo.ACTION_CLICK
                    )

                    if (clicked) return true
                }

                target = target.parent
            }
        }

        for (i in 0 until node.childCount) {

            val child = node.getChild(i) ?: continue

            if (findPasswordEye(child, depth + 1)) {
                return true
            }
        }

        return false
    }

    override fun onInterrupt() {
        // Nothing to record or interrupt.
    }
}
