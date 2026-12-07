package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.hideMode
import `in`.screenpe.app.ScreenPePrefs.mappedKeyCode
import `in`.screenpe.app.ScreenPePrefs.qrAutoBackSeconds
import `in`.screenpe.app.ScreenPePrefs.shopName
import `in`.screenpe.app.ScreenPePrefs.showQrKeyCode
import `in`.screenpe.app.ScreenPePrefs.staticQrKeyCode
import `in`.screenpe.app.ScreenPePrefs.upiId

/**
 * Change shop name / UPI ID, open the Remote Mapper, open Accessibility
 * Settings, set Hide Mode and the QR auto-back time, About.
 */
class SettingsActivity : Activity() {

    companion object {
        /** Choices for the QR auto-back button, in cycle order. 0 = Never. */
        private val QR_TIMER_CHOICES = intArrayOf(15, 30, 60, 0)
    }

    private lateinit var shopNameInput: EditText
    private lateinit var upiIdInput: EditText
    private lateinit var errorView: TextView
    private lateinit var savedView: TextView
    private lateinit var mappedView: TextView
    private lateinit var hideModeButton: Button
    private lateinit var qrTimerButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        shopNameInput = findViewById(R.id.settingsShopName)
        upiIdInput = findViewById(R.id.settingsUpiId)
        errorView = findViewById(R.id.settingsError)
        savedView = findViewById(R.id.settingsSaved)
        mappedView = findViewById(R.id.settingsMappedButton)

        shopNameInput.setText(shopName)
        upiIdInput.setText(upiId)

        hideModeButton = findViewById(R.id.settingsHideModeButton)
        qrTimerButton = findViewById(R.id.settingsQrTimerButton)

        findViewById<Button>(R.id.settingsSaveButton).setOnClickListener { save() }
        findViewById<Button>(R.id.settingsStaticQrButton).setOnClickListener {
            if (upiId.isEmpty()) {
                errorView.text = "Please save your shop name and UPI ID above first."
                errorView.visibility = View.VISIBLE
                return@setOnClickListener
            }
            errorView.visibility = View.GONE
            startActivity(
                Intent(this, QrActivity::class.java)
                    .putExtra(QrActivity.EXTRA_STATIC_QR, true)
            )
        }
        findViewById<Button>(R.id.settingsMapperButton).setOnClickListener {
            startActivity(Intent(this, RemoteMapperActivity::class.java))
        }
        findViewById<Button>(R.id.settingsAccessibilityButton).setOnClickListener {
            openAccessibilitySettings()
        }
        hideModeButton.setOnClickListener {
            hideMode = !hideMode
            refreshOptionButtons()
        }
        qrTimerButton.setOnClickListener {
            val current = QR_TIMER_CHOICES.indexOf(qrAutoBackSeconds)
            val next = QR_TIMER_CHOICES[(current + 1) % QR_TIMER_CHOICES.size]
            qrAutoBackSeconds = next
            refreshOptionButtons()
        }
        refreshOptionButtons()
    }

    override fun onResume() {
        super.onResume()
        mappedView.text = buildString {
            append("Your Open Button: ")
            append(
                if (mappedKeyCode == ScreenPePrefs.NO_MAPPING) "not set yet"
                else "${ScreenPePrefs.keyName(mappedKeyCode)} (code $mappedKeyCode)"
            )
            append("\nYour Show QR Button: ")
            append(
                if (showQrKeyCode == ScreenPePrefs.NO_MAPPING) "not set yet"
                else "${ScreenPePrefs.keyName(showQrKeyCode)} (code $showQrKeyCode)"
            )
            append("\nYour Static QR Button: ")
            append(
                if (staticQrKeyCode == ScreenPePrefs.NO_MAPPING) "not set yet"
                else "${ScreenPePrefs.keyName(staticQrKeyCode)} (code $staticQrKeyCode)"
            )
            append("\nUse the Remote Mapper above to teach or change them.")
        }
        refreshOptionButtons()
    }

    private fun refreshOptionButtons() {
        hideModeButton.text = if (hideMode) "Hide Mode: On" else "Hide Mode: Off"
        qrTimerButton.text = if (qrAutoBackSeconds <= 0) {
            "QR Screen Auto-Back: Never"
        } else {
            "QR Screen Auto-Back: $qrAutoBackSeconds seconds"
        }
    }

    private fun save() {
        val name = shopNameInput.text.toString().trim()
        val id = upiIdInput.text.toString().trim()
        savedView.visibility = View.GONE
        if (name.length < 2) {
            errorView.text = "Please enter your shop name."
            errorView.visibility = View.VISIBLE
            return
        }
        if (!ScreenPePrefs.isValidUpiId(id)) {
            errorView.text = "This UPI ID does not look right. It must contain \"@\", for example yourname@okbank."
            errorView.visibility = View.VISIBLE
            return
        }
        errorView.visibility = View.GONE
        shopName = name
        upiId = id
        savedView.visibility = View.VISIBLE
    }

    private fun openAccessibilitySettings() {
        // Android does not allow an app to enable its own accessibility
        // service; the user must switch it on here, once.
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
}
