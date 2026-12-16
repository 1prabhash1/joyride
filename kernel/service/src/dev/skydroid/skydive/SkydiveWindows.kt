package dev.skydroid.skydive

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.os.PowerManager
import android.view.accessibility.*
import dev.skydroid.MainActivity

class SkydiveWindows : AccessibilityService() {
    companion object {
        var instance: SkydiveWindows? = null
            private set
    }
    override fun onServiceConnected() {
        instance = this
        MainActivity.update()
    }
    override fun onUnbind(intent: Intent): Boolean {
        instance = null
        SkydiveForeground.active?.end()
        MainActivity.update()
        return super.onUnbind(intent)
    }
    override fun onInterrupt() { SkydiveForeground.active?.end() }
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val active = SkydiveForeground.active ?: return
        if (event.eventType == AccessibilityEvent.TYPE_TOUCH_INTERACTION_START) active.interruptInput()
        active.observe()
    }

    data class Target(val id: Int, val app: String, val keyboard: Int?, val editor: AccessibilityNodeInfo?)
    fun target(): Target? {
        if (instance !== this || getSystemService(KeyguardManager::class.java)!!.isKeyguardLocked ||
            !getSystemService(PowerManager::class.java)!!.isInteractive) return null
        val all = windows
        val focused = all.firstOrNull { it.isFocused } ?: return null
        if (focused.type != AccessibilityWindowInfo.TYPE_APPLICATION || focused.displayId != 0) return null
        val root = focused.root ?: return null
        val pkg = root.packageName?.toString() ?: return null
        if (pkg == packageName || pkg == packageManager.permissionControllerPackageName ||
            pkg in setOf("com.android.systemui", "com.android.settings", "com.google.android.packageinstaller",
                "com.android.packageinstaller", "com.google.android.permissioncontroller")) return null
        val field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (field != null && (field.isPassword || SkydiveEditor.sensitive(field.inputType))) return null
        return Target(focused.id, pkg, all.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }?.id,
            field?.takeIf { it.isEditable })
    }
}
