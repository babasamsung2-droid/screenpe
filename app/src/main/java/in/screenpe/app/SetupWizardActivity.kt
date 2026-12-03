package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.setupDone
import `in`.screenpe.app.ScreenPePrefs.shopName
import `in`.screenpe.app.ScreenPePrefs.upiId

/** First-launch setup: Shop Name -> UPI ID -> Confirm with a ₹1.00 test QR -> Save. */
class SetupWizardActivity : Activity() {

    private lateinit var stepLabel: TextView
    private lateinit var stepShop: View
    private lateinit var stepUpi: View
    private lateinit var stepConfirm: View
    private lateinit var shopNameInput: EditText
    private lateinit var upiIdInput: EditText
    private lateinit var shopError: TextView
    private lateinit var upiError: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup_wizard)

        stepLabel = findViewById(R.id.stepLabel)
        stepShop = findViewById(R.id.stepShop)
        stepUpi = findViewById(R.id.stepUpi)
        stepConfirm = findViewById(R.id.stepConfirm)
        shopNameInput = findViewById(R.id.shopNameInput)
        upiIdInput = findViewById(R.id.upiIdInput)
        shopError = findViewById(R.id.shopError)
        upiError = findViewById(R.id.upiError)

        // Prefill if the user is re-running setup after a partial attempt.
        if (shopName.isNotEmpty()) shopNameInput.setText(shopName)
        if (upiId.isNotEmpty()) upiIdInput.setText(upiId)

        findViewById<Button>(R.id.shopNextButton).setOnClickListener {
            val name = shopNameInput.text.toString().trim()
            if (name.length < 2) {
                showError(shopError, "Please enter your shop name.")
            } else {
                shopError.visibility = View.GONE
                showStep(2)
            }
        }

        findViewById<Button>(R.id.upiBackButton).setOnClickListener { showStep(1) }
        findViewById<Button>(R.id.upiNextButton).setOnClickListener {
            val id = upiIdInput.text.toString().trim()
            if (!ScreenPePrefs.isValidUpiId(id)) {
                showError(upiError, "This UPI ID does not look right. It must contain \"@\", for example yourname@okbank. Please check and try again.")
            } else {
                upiError.visibility = View.GONE
                showStep(3)
            }
        }

        findViewById<Button>(R.id.confirmBackButton).setOnClickListener { showStep(2) }
        findViewById<Button>(R.id.saveButton).setOnClickListener {
            shopName = shopNameInput.text.toString()
            upiId = upiIdInput.text.toString()
            setupDone = true
            startActivity(Intent(this, AmountPadActivity::class.java))
            finish()
        }

        showStep(1)
        shopNameInput.requestFocus()
    }

    private fun showError(view: TextView, message: String) {
        view.text = message
        view.visibility = View.VISIBLE
    }

    private fun showStep(step: Int) {
        stepShop.visibility = if (step == 1) View.VISIBLE else View.GONE
        stepUpi.visibility = if (step == 2) View.VISIBLE else View.GONE
        stepConfirm.visibility = if (step == 3) View.VISIBLE else View.GONE
        stepLabel.text = when (step) {
            1 -> "Step 1 of 3 — Your Shop"
            2 -> "Step 2 of 3 — Your UPI ID"
            else -> "Step 3 of 3 — Check and Save"
        }
        when (step) {
            1 -> shopNameInput.requestFocus()
            2 -> upiIdInput.requestFocus()
            3 -> {
                val name = shopNameInput.text.toString().trim()
                val id = upiIdInput.text.toString().trim()
                findViewById<TextView>(R.id.confirmShopName).text = name
                findViewById<TextView>(R.id.confirmUpiId).text = id
                val testQr = QrHelper.qrBitmap(QrHelper.upiUri(id, name, 1.0), 600)
                findViewById<ImageView>(R.id.testQrImage).setImageBitmap(testQr)
                findViewById<Button>(R.id.saveButton).requestFocus()
            }
        }
    }
}
