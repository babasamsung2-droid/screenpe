package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.KeyEvent
import android.widget.ImageView
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.draftAmount
import `in`.screenpe.app.ScreenPePrefs.qrAutoBackSeconds
import `in`.screenpe.app.ScreenPePrefs.shopName
import `in`.screenpe.app.ScreenPePrefs.upiId

/**
 * Full-screen payment QR.
 *
 * It is opened in two ways:
 *  - from the Amount Pad, with an explicit amount, or
 *  - by the Show QR remote button (KeyMapperService), with EXTRA_USE_DRAFT —
 *    then it reads the draft amount the shopkeeper is currently typing. If
 *    there is no valid draft amount, it opens the Amount Pad instead.
 *
 * The screen goes back on its own after the number of seconds set in
 * Settings (default 30, can be set to Never). Any remote key press restarts
 * the countdown, because the shopkeeper is still looking at the QR.
 */
class QrActivity : Activity() {

    companion object {
        const val EXTRA_USE_DRAFT = "extra_use_draft"
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var countdownView: TextView
    private var secondsLeft = 0

    private val tick = object : Runnable {
        override fun run() {
            if (secondsLeft <= 0) {
                finish()
                return
            }
            countdownView.text = "Going back in ${secondsLeft}s"
            secondsLeft--
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val amount: Double
        if (intent.getBooleanExtra(EXTRA_USE_DRAFT, false)) {
            val draft = draftAmount.toDoubleOrNull()
            if (draft == null || draft < AmountPadActivity.MIN_AMOUNT ||
                draft > AmountPadActivity.MAX_AMOUNT || upiId.isEmpty()
            ) {
                // No amount typed yet — let the shopkeeper type it first.
                startActivity(
                    Intent(this, AmountPadActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                )
                finish()
                return
            }
            amount = draft
            // The draft has been used; clear it so the same amount is never
            // shown twice by accident.
            draftAmount = ""
        } else {
            amount = intent.getDoubleExtra(AmountPadActivity.EXTRA_AMOUNT, 0.0)
            if (amount <= 0.0 || upiId.isEmpty()) {
                finish()
                return
            }
        }

        setContentView(R.layout.activity_qr)
        countdownView = findViewById(R.id.qrCountdown)

        findViewById<TextView>(R.id.qrShopName).text = shopName
        findViewById<TextView>(R.id.qrAmount).text = QrHelper.formatAmount(amount)

        // Make the QR as large as the TV allows: the height left between
        // the shop name line and the scan line, and the width left between
        // the UPI badge on the left and the amount area on the right.
        val qrImage = findViewById<ImageView>(R.id.qrImage)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(metrics)
        val density = metrics.density
        val heightDp = metrics.heightPixels / density
        val widthDp = metrics.widthPixels / density
        val qrSizeDp = minOf(heightDp - 220f, widthDp - 560f, 560f).coerceAtLeast(200f)
        val qrSizePx = (qrSizeDp * density).toInt()
        qrImage.layoutParams = qrImage.layoutParams.apply {
            width = qrSizePx
            height = qrSizePx
        }

        val bitmap = QrHelper.qrBitmap(QrHelper.upiUri(upiId, shopName, amount))
        qrImage.setImageBitmap(bitmap)

        startCountdown()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Already showing a QR (for example the Show QR button was pressed
        // again) — just keep this QR on screen for longer.
        if (::countdownView.isInitialized) startCountdown()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // Any key except Back means "I am still looking" — restart the timer.
        if (keyCode != KeyEvent.KEYCODE_BACK && ::countdownView.isInitialized) {
            startCountdown()
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun startCountdown() {
        handler.removeCallbacks(tick)
        val seconds = qrAutoBackSeconds
        if (seconds <= 0) {
            countdownView.text = "Press Back when done"
            return
        }
        secondsLeft = seconds
        tick.run()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }
}
