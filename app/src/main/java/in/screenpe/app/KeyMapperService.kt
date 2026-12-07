package `in`.screenpe.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import `in`.screenpe.app.ScreenPePrefs.mappedKeyCode
import `in`.screenpe.app.ScreenPePrefs.mapperActive
import `in`.screenpe.app.ScreenPePrefs.showQrKeyCode
import `in`.screenpe.app.ScreenPePrefs.staticQrKeyCode

/**
 * Listens system-wide for the three remote buttons the shopkeeper taught in
 * the Remote Mapper:
 *  - the Open Button opens ScreenPe (through MainActivity, which routes to
 *    the Hide screen or the Amount Pad),
 *  - the Show QR Button opens the QR screen directly for the amount that is
 *    currently typed (the draft amount), and
 *  - the Static QR Button opens the QR screen with the shop's static QR
 *    (UPI ID only, no fixed amount).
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

        val code = event.keyCode
        val intent = when {
            code == mappedKeyCode && mappedKeyCode != ScreenPePrefs.NO_MAPPING ->
                Intent(this, MainActivity::class.java)
            code == showQrKeyCode && showQrKeyCode != ScreenPePrefs.NO_MAPPING ->
                Intent(this, QrActivity::class.java)
                    .putExtra(QrActivity.EXTRA_USE_DRAFT, true)
            code == staticQrKeyCode && staticQrKeyCode != ScreenPePrefs.NO_MAPPING ->
                Intent(this, QrActivity::class.java)
                    .putExtra(QrActivity.EXTRA_STATIC_QR, true)
            else -> return false
        }

        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        startActivity(intent)
        // Consume the press so the button does not also act in the app underneath.
        return true
    }
}
