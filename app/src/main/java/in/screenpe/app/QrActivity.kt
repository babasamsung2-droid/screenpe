package `in`.screenpe.app

import android.app.Activity
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.shopName
import `in`.screenpe.app.ScreenPePrefs.upiId

/**
 * Full-screen payment QR. Back returns to the Amount Pad, which clears
 * itself in onResume, so the next customer starts from ₹0.
 */
class QrActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qr)

        val amount = intent.getDoubleExtra(AmountPadActivity.EXTRA_AMOUNT, 0.0)
        if (amount <= 0.0 || upiId.isEmpty()) {
            finish()
            return
        }

        findViewById<TextView>(R.id.qrShopName).text = shopName
        findViewById<TextView>(R.id.qrAmount).text = QrHelper.formatAmount(amount)
        findViewById<TextView>(R.id.qrUpiId).text = "Paying to: $upiId"
        val bitmap = QrHelper.qrBitmap(QrHelper.upiUri(upiId, shopName, amount))
        findViewById<ImageView>(R.id.qrImage).setImageBitmap(bitmap)
    }
}
