package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import `in`.screenpe.app.ScreenPePrefs.draftAmount
import `in`.screenpe.app.ScreenPePrefs.showQrKeyCode
import `in`.screenpe.app.ScreenPePrefs.staticQrKeyCode

/**
 * Hide Mode home screen: only the ScreenPe logo, nothing else.
 *
 * The shopkeeper types the amount on the remote's number keys — nothing is
 * shown on screen — and then presses the Show QR button, which opens the QR
 * directly (KeyMapperService reads the draft amount saved here). If the
 * Button Listener is not enabled in Accessibility Settings, this screen
 * itself also watches for the Show QR button as a fallback.
 *
 * Backspace/Delete corrects the amount, Back exits, and the remote's Menu
 * key or OK button opens Settings — the way back to the settings when Hide
 * Mode is on.
 */
class HideActivity : Activity() {

    companion object {
        private const val MAX_INPUT_LENGTH = 9 // e.g. "100000.00"
    }

    private var input: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hide)
    }

    override fun onResume() {
        super.onResume()
        // Always start fresh, so a previous customer's amount is never reused.
        input = ""
        draftAmount = ""
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
                appendDigit((keyCode - KeyEvent.KEYCODE_0).toString()); return true
            }
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> {
                appendDigit((keyCode - KeyEvent.KEYCODE_NUMPAD_0).toString()); return true
            }
            KeyEvent.KEYCODE_PERIOD, KeyEvent.KEYCODE_NUMPAD_DOT -> {
                appendDot(); return true
            }
            KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_FORWARD_DEL -> {
                backspace(); return true
            }
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                startActivity(Intent(this, SettingsActivity::class.java)); return true
            }
            else -> {
                // Fallback for when the Button Listener is off: the Show QR
                // button press reaches this screen directly.
                if (keyCode == showQrKeyCode && showQrKeyCode != ScreenPePrefs.NO_MAPPING) {
                    startActivity(
                        Intent(this, QrActivity::class.java)
                            .putExtra(QrActivity.EXTRA_USE_DRAFT, true)
                    )
                    return true
                }
                if (keyCode == staticQrKeyCode && staticQrKeyCode != ScreenPePrefs.NO_MAPPING) {
                    startActivity(
                        Intent(this, QrActivity::class.java)
                            .putExtra(QrActivity.EXTRA_STATIC_QR, true)
                    )
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun appendDigit(digit: String) {
        if (input == "0") input = ""
        val dotIndex = input.indexOf('.')
        if (dotIndex >= 0 && input.length - dotIndex > 2) return // max 2 paise digits
        if (input.length >= MAX_INPUT_LENGTH) return
        input += digit
        draftAmount = input
    }

    private fun appendDot() {
        if (input.contains('.')) return
        input = if (input.isEmpty()) "0." else input + "."
        draftAmount = input
    }

    private fun backspace() {
        if (input.isNotEmpty()) input = input.dropLast(1)
        draftAmount = input
    }
}
