package com.demo.miauto

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class DemoAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: DemoAccessibilityService? = null
            private set

        val isRunning: Boolean
            get() = instance != null
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not needed for active gesture/node testing
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun tap(x: Float, y: Float, onResult: (Boolean) -> Unit = {}) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                mainHandler.post { onResult(true) }
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                mainHandler.post { onResult(false) }
            }
        }, null)
    }

    fun swipe(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        durationMs: Long = 350L,
        onResult: (Boolean) -> Unit = {}
    ) {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                mainHandler.post { onResult(true) }
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                mainHandler.post { onResult(false) }
            }
        }, null)
    }

    fun inputText(text: String, onResult: (Boolean) -> Unit = {}) {
        val root = rootInActiveWindow
        if (root == null) {
            mainHandler.post { onResult(false) }
            return
        }
        val target = findEditableNode(root)
        if (target == null) {
            mainHandler.post { onResult(false) }
            return
        }
        target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        mainHandler.post { onResult(ok) }
    }

    fun clickByText(text: String, onResult: (Boolean) -> Unit = {}) {
        val root = rootInActiveWindow
        if (root == null) {
            mainHandler.post { onResult(false) }
            return
        }
        val nodes = root.findAccessibilityNodeInfosByText(text)
        val node = nodes?.firstOrNull()
        if (node == null) {
            mainHandler.post { onResult(false) }
            return
        }
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                val ok = current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                mainHandler.post { onResult(ok) }
                return
            }
            current = current.parent
        }
        val rect = Rect()
        node.getBoundsInScreen(rect)
        tap(rect.exactCenterX(), rect.exactCenterY(), onResult)
    }

    private fun findEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (focused != null && focused.isEditable) {
            return focused
        }
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isEditable && node.isVisibleToUser) {
                return node
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }
}
