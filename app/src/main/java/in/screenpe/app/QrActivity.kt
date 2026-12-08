package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.KeyEvent
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.draftAmount
import `in`.screenpe.app.ScreenPePrefs.qrAutoBackSeconds
import `in`.screenpe.app.ScreenPePrefs.qrTemplate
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
 * Settings (default 30, can be set to Never). When the timer expires, the
 * WHOLE ScreenPe task is moved to the background (moveTaskToBack), so
 * whatever was on the TV before ScreenPe opened comes back — the app does
 * not just navigate back to its own previous screen. Any remote key press
 * restarts the countdown, because the shopkeeper is still looking at the QR.
 *
 * With EXTRA_STATIC_QR it instead shows the static QR: the shop's UPI ID
 * with no fixed amount, so the customer enters the amount in their own app.
 *
 * The layout is the template chosen in Settings: Template 1 (Classic,
 * activity_qr), Template 2 (Full Screen, activity_qr_fullscreen — QR
 * full-height on the right, details on the left), Template 3 (Centre
 * Big, activity_qr_centre — QR as large as possible in the centre,
 * amount below it) or Template 4 (Full Screen Left,
 * activity_qr_fullscreen_left — mirror of Template 2). Templates 2–4
 * never show the UPI ID as text.
 */
class QrActivity : Activity() {

    companion object {
        const val EXTRA_USE_DRAFT = "extra_use_draft"
        const val EXTRA_STATIC_QR = "extra_static_qr"
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var countdownView: TextView
    private var secondsLeft = 0

    private val tick = object : Runnable {
        override fun run() {
            if (secondsLeft <= 0) {
                // Minimise the whole app: whatever was on the TV before
                // ScreenPe opened should come back, not a ScreenPe screen.
                if (!moveTaskToBack(true)) finish()
                return
            }
            countdownView.text = "Going back in ${secondsLeft}s"
            secondsLeft--
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val staticMode = intent.getBooleanExtra(EXTRA_STATIC_QR, false)
        val amount: Double
        if (staticMode) {
            if (upiId.isEmpty()) {
                finish()
                return
            }
            amount = 0.0
        } else if (intent.getBooleanExtra(EXTRA_USE_DRAFT, false)) {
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

        // Four layouts, chosen in Settings > Display > QR Template. All
        // use the same view ids, so the rest of this screen is shared.
        // Templates 2, 3 and 4 never show the UPI ID as text — it is
        // only inside the QR, exactly as on Template 1.
        val template = qrTemplate
        val fullScreenSide = template == ScreenPePrefs.TEMPLATE_FULL_SCREEN ||
            template == ScreenPePrefs.TEMPLATE_FULL_SCREEN_LEFT
        setContentView(
            when (template) {
                ScreenPePrefs.TEMPLATE_FULL_SCREEN -> R.layout.activity_qr_fullscreen
                ScreenPePrefs.TEMPLATE_FULL_SCREEN_LEFT -> R.layout.activity_qr_fullscreen_left
                ScreenPePrefs.TEMPLATE_CENTRE_BIG -> R.layout.activity_qr_centre
                else -> R.layout.activity_qr
            }
        )
        countdownView = findViewById(R.id.qrCountdown)

        findViewById<TextView>(R.id.qrShopName).text = shopName
        val amountView = findViewById<TextView>(R.id.qrAmount)
        if (staticMode) {
            if (template == ScreenPePrefs.TEMPLATE_CLASSIC) {
                // No fixed amount on a static QR — the customer types it.
                amountView.text = "Any Amount"
                amountView.textSize = 44f
            } else {
                // Templates 2–4 omit the amount area entirely on a
                // static QR; only the shop name and the scan line show.
                amountView.visibility = View.GONE
            }
        } else {
            amountView.text = QrHelper.formatAmount(amount)
        }

        val qrImage = findViewById<ImageView>(R.id.qrImage)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(metrics)
        val density = metrics.density
        val heightDp = metrics.heightPixels / density
        val widthDp = metrics.widthPixels / density
        when {
            fullScreenSide -> {
                // The QR is a square as tall as the whole screen, on the
                // right (Template 2) or the left (Template 4); the details
                // panel takes whatever width is left. The bitmap's own
                // ZXing quiet zone is the only white border.
                val sidePx = minOf(metrics.heightPixels, metrics.widthPixels)
                qrImage.layoutParams = qrImage.layoutParams.apply {
                    width = sidePx
                    height = sidePx
                }
            }
            template == ScreenPePrefs.TEMPLATE_CENTRE_BIG -> {
                // As large as fits in the centre: the screen height minus
                // the shop name line, the amount line and the scan line,
                // or the screen width minus the side padding.
                val qrSizeDp = minOf(heightDp - 260f, widthDp - 80f).coerceAtLeast(200f)
                val qrSizePx = (qrSizeDp * density).toInt()
                qrImage.layoutParams = qrImage.layoutParams.apply {
                    width = qrSizePx
                    height = qrSizePx
                }
            }
            else -> {
                // Template 1 (Classic): the height left between the shop
                // name line and the scan line, and the width left between
                // the UPI badge on the left and the amount area on the
                // right.
                val qrSizeDp = minOf(heightDp - 220f, widthDp - 560f, 560f).coerceAtLeast(200f)
                val qrSizePx = (qrSizeDp * density).toInt()
                qrImage.layoutParams = qrImage.layoutParams.apply {
                    width = qrSizePx
                    height = qrSizePx
                }
            }
        }

        val bitmap = if (staticMode) {
            QrHelper.qrBitmap(QrHelper.staticUpiUri(upiId))
        } else {
            QrHelper.qrBitmap(QrHelper.upiUri(upiId, amount))
        }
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
