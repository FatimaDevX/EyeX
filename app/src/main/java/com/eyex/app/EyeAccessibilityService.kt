package com.eyex.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.graphics.Rect
import android.os.SystemClock

class EyeAccessibilityService : AccessibilityService() {

    private var lastScan = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        saveLog("EYEX CONNECTED SUCCESSFULLY")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        val now = SystemClock.elapsedRealtime()

        if (now - lastScan < 1200) return

        lastScan = now

        val root = rootInActiveWindow ?: return

        val results = StringBuilder()

        results.append("\n========== EYEX SCAN ==========\n")
        results.append("Package: ${event.packageName}\n")
        results.append("Event: ${event.eventType}\n")

        val found = scanTree(root, results, 0)

        if (found) {
            saveLog(results.toString())
        }
    }

    private fun scanTree(
        node: AccessibilityNodeInfo,
        output: StringBuilder,
        depth: Int
    ): Boolean {

        if (depth > 20) return false

        var foundPassword = false

        if (node.isPassword) {

            foundPassword = true

            output.append("\nPASSWORD FIELD FOUND\n")

            output.append("Class: ${node.className}\n")

            output.append("Resource ID: ${node.viewIdResourceName}\n")

            output.append("Bounds: ${getBounds(node)}\n")

            output.append("Clickable: ${node.isClickable}\n")

            output.append("Editable: ${node.isEditable}\n")

            output.append("Focused: ${node.isFocused}\n")

            output.append("Password contents: NOT READ\n")

            val parent = node.parent

            if (parent != null) {

                output.append("\n--- PARENT AND NEIGHBOURS ---\n")

                inspectChildren(parent, output)

                parent.recycle()
            }
        }

        for (i in 0 until node.childCount) {

            val child = node.getChild(i) ?: continue

            if (scanTree(child, output, depth + 1)) {
                foundPassword = true
            }

            child.recycle()
        }

        return foundPassword
    }

    private fun inspectChildren(
        parent: AccessibilityNodeInfo,
        output: StringBuilder
    ) {

        for (i in 0 until parent.childCount) {

            val child = parent.getChild(i) ?: continue

            output.append("\nElement $i\n")

            output.append("Class: ${child.className}\n")

            output.append("Description: ${child.contentDescription}\n")

            output.append("Resource ID: ${child.viewIdResourceName}\n")

            output.append("Clickable: ${child.isClickable}\n")

            output.append("Focusable: ${child.isFocusable}\n")

            output.append("Password: ${child.isPassword}\n")

            output.append("Bounds: ${getBounds(child)}\n")

            child.recycle()
        }
    }

    private fun getBounds(node: AccessibilityNodeInfo): String {

        val rect = Rect()

        node.getBoundsInScreen(rect)

        return "${rect.left},${rect.top},${rect.right},${rect.bottom}"
    }

    private fun saveLog(message: String) {

        val prefs = getSharedPreferences(
            "eyex_diagnostics",
            MODE_PRIVATE
        )

        val old = prefs.getString("log", "") ?: ""

        val updated = (old + "\n" + message).takeLast(18000)

        prefs.edit().putString("log", updated).apply()
    }

    override fun onInterrupt() {
        saveLog("ACCESSIBILITY SERVICE INTERRUPTED")
    }
}
