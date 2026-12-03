package `in`.screenpe.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import `in`.screenpe.app.ScreenPePrefs.mappedKeyCode
import `in`.screenpe.app.ScreenPePrefs.mapperActive
import `in`.screenpe.app.ScreenPePrefs.showQrKeyCode

/**
 * Listens system-wide for the two remote buttons the shopkeeper taught in
 * the Remote Mapper:
 *  - the Open Button opens ScreenPe (through MainActivity, which routes to
 *    the Hide screen or the Amount Pad), and
 *  - the Show QR Button opens the QR screen directly for the amount that is
 *    currently typed (the draft amount).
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
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount != 0) return false
        // While the Remote Mapper is teaching, let it capture every press —
        // a saved button must not trigger its own action during teaching.
        if (mapperActive) return false

        val target: Class<*> = when (event.keyCode) {
            mappedKeyCode -> {
                if (mappedKeyCode == ScreenPePrefs.NO_MAPPING) return false
                MainActivity::class.java
            }
            showQrKeyCode -> {
                if (showQrKeyCode == ScreenPePrefs.NO_MAPPING) return false
                QrActivity::class.java
            }
            else -> return false
        }

        val intent = Intent(this, target).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        if (target == QrActivity::class.java) {
            intent.putExtra(QrActivity.EXTRA_USE_DRAFT, true)
        }
        startActivity(intent)
        // Consume the press so the button does not also act in the app underneath.
        return true
    }
}
