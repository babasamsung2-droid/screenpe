package `in`.screenpe.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import `in`.screenpe.app.ScreenPePrefs.mappedKeyCode

/**
 * Listens system-wide for the single remote button the shopkeeper taught in
 * the Remote Mapper, and opens ScreenPe when it is pressed.
 *
 * Android only delivers key events to this service after the user manually
 * enables "ScreenPe Button Listener" in Settings > Accessibility. There is
 * no way for an app to enable it itself, and ScreenPe does not try.
 * The service reads no screen content and collects no data.
 */
class KeyMapperService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: ScreenPe only needs key events, not screen events.
    }

    override fun onInterrupt() {
        // Nothing to interrupt; key listening simply stops with the service.
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val saved = mappedKeyCode
        if (saved == ScreenPePrefs.NO_MAPPING) return false
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount != 0) return false
        if (event.keyCode != saved) return false

        val intent = Intent(this, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        startActivity(intent)
        // Consume the press so the button does not also act in the app underneath.
        return true
    }
}
