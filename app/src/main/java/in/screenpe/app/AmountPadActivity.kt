package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.draftAmount
import `in`.screenpe.app.ScreenPePrefs.shopName
import `in`.screenpe.app.ScreenPePrefs.showQrKeyCode
import `in`.screenpe.app.ScreenPePrefs.staticQrKeyCode

/**
 * Home screen: big calculator-style amount pad.
 * Works with the on-screen pad (D-pad + OK) and with the remote's own
 * number keys, "." , Backspace/Delete and Enter.
 */
class AmountPadActivity : Activity() {

    companion object {
        const val EXTRA_AMOUNT = "extra_amount"
        const val MIN_AMOUNT = 1.0
        const val MAX_AMOUNT = 100000.0
        private const val MAX_INPUT_LENGTH = 9 // e.g. "100000.00"
    }

    private var input: String = ""
    private lateinit var amountDisplay: TextView
    private lateinit var amountError: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_amount_pad)

        amountDisplay = findViewById(R.id.amountDisplay)
        amountError = findViewById(R.id.amountError)
        findViewById<TextView>(R.id.padShopName).text = shopName

        val digitButtons = mapOf(
            R.id.key0 to "0", R.id.key1 to "1", R.id.key2 to "2", R.id.key3 to "3",
            R.id.key4 to "4", R.id.key5 to "5", R.id.key6 to "6", R.id.key7 to "7",
            R.id.key8 to "8", R.id.key9 to "9"
        )
        for ((id, digit) in digitButtons) {
            findViewById<Button>(id).setOnClickListener { appendDigit(digit) }
        }
        findViewById<Button>(R.id.keyDot).setOnClickListener { appendDot() }
        findViewById<Button>(R.id.keyBackspace).setOnClickListener { backspace() }
        findViewById<Button>(R.id.keyClear).setOnClickListener { clear() }
        findViewById<Button>(R.id.keySettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.showQrButton).setOnClickListener { showQr() }
        findViewById<Button>(R.id.staticQrButton).setOnClickListener { showStaticQr() }

        updateDisplay()
        findViewById<Button>(R.id.key5).requestFocus()
    }

    override fun onResume() {
        super.onResume()
        // Returning from the QR screen (or Settings) always starts fresh,
        // so a customer never sees the previous customer's amount.
        clear()
        findViewById<TextView>(R.id.padShopName).text = shopName
    }

    // ---- Remote hardware keys --------------------------------------------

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
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                // DPAD_CENTER / ENTER are delivered as click events on the
                // focused button, so only the numpad Enter needs handling here.
                showQr(); return true
            }
            else -> {
                // Fallback for when the Button Listener is off in
                // Accessibility Settings: the Show QR button press then
                // reaches this screen directly. (When the listener is on, it
                // consumes the press and opens the QR from the draft amount,
                // which this screen keeps updated — same result.)
                if (keyCode == showQrKeyCode && showQrKeyCode != ScreenPePrefs.NO_MAPPING) {
                    showQr(); return true
                }
                if (keyCode == staticQrKeyCode && staticQrKeyCode != ScreenPePrefs.NO_MAPPING) {
                    showStaticQr(); return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    // ---- Input logic ------------------------------------------------------

    private fun appendDigit(digit: String) {
        hideError()
        if (input == "0") input = ""
        val dotIndex = input.indexOf('.')
        if (dotIndex >= 0 && input.length - dotIndex > 2) return // max 2 paise digits
        if (input.length >= MAX_INPUT_LENGTH) return
        input += digit
        updateDisplay()
    }

    private fun appendDot() {
        hideError()
        if (input.contains('.')) return
        input = if (input.isEmpty()) "0." else input + "."
        updateDisplay()
    }

    private fun backspace() {
        hideError()
        if (input.isNotEmpty()) input = input.dropLast(1)
        updateDisplay()
    }

    private fun clear() {
        input = ""
        hideError()
        if (::amountDisplay.isInitialized) updateDisplay()
    }

    private fun updateDisplay() {
        amountDisplay.text = if (input.isEmpty()) "₹0" else "₹$input"
        // Keep the draft amount in step on every change, so the Show QR
        // remote button can show the QR for this amount at any moment.
        draftAmount = input
    }

    private fun hideError() {
        if (::amountError.isInitialized) amountError.visibility = View.GONE
    }

    private fun showQr() {
        val amount = input.toDoubleOrNull()
        if (amount == null || amount < MIN_AMOUNT) {
            showError("Please enter an amount of at least ₹1.")
            return
        }
        if (amount > MAX_AMOUNT) {
            showError("Amount is too large. ScreenPe supports up to ₹1,00,000 per QR.")
            return
        }
        hideError()
        startActivity(Intent(this, QrActivity::class.java).putExtra(EXTRA_AMOUNT, amount))
    }

    /** Static QR: no fixed amount — the customer enters it in their own app. */
    private fun showStaticQr() {
        hideError()
        startActivity(
            Intent(this, QrActivity::class.java)
                .putExtra(QrActivity.EXTRA_STATIC_QR, true)
        )
    }

    private fun showError(message: String) {
        amountError.text = message
        amountError.visibility = View.VISIBLE
    }
}
