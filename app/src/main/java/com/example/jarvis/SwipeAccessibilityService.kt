package com.example.jarvis

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class SwipeAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        @Volatile private var instance: SwipeAccessibilityService? = null
        fun performUnlockSwipe() {
            val service = instance ?: return
            val dm = service.resources.displayMetrics
            val x = dm.widthPixels / 2f
            val yStart = dm.heightPixels * 0.88f
            val yEnd = dm.heightPixels * 0.30f
            val path = Path().apply { moveTo(x, yStart); lineTo(x, yEnd) }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 350))
                .build()
            service.dispatchGesture(gesture, null, null)
        }
    }
    override fun onServiceConnected() { super.onServiceConnected(); instance = this }
    override fun onDestroy() { instance = null; super.onDestroy() }
}
