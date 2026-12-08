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
import `in`.screenpe.app.ScreenPePrefs.qrTemplate
import `in`.screenpe.app.ScreenPePrefs.shopName
import `in`.screenpe.app.ScreenPePrefs.showQrKeyCode
import `in`.screenpe.app.ScreenPePrefs.staticQrKeyCode
import `in`.screenpe.app.ScreenPePrefs.upiId

/**
 * Settings as a phone-style list of slim rows (name on the left, current
 * value on the right). Selecting the Shop Name or UPI ID row opens the
 * editor panel under the Shop Details rows; the other rows act at once
 * (toggle / cycle) or open their screen (Remote Mapper, Accessibility,
 * Static QR). All settings from the old card layout remain here.
 */
class SettingsActivity : Activity() {

    companion object {
        /** Choices for the QR auto-back row, in cycle order. 0 = Never. */
        private val QR_TIMER_CHOICES = intArrayOf(15, 30, 60, 0)

        /** QR templates, in the order the QR Template row cycles through them. */
        private val QR_TEMPLATE_CHOICES = intArrayOf(
            ScreenPePrefs.TEMPLATE_CLASSIC,
            ScreenPePrefs.TEMPLATE_FULL_SCREEN,
            ScreenPePrefs.TEMPLATE_CENTRE_BIG,
            ScreenPePrefs.TEMPLATE_FULL_SCREEN_LEFT
        )
        private val QR_TEMPLATE_NAMES = arrayOf(
            "Classic", "Full Screen", "Centre Big", "Full Screen Left"
        )
    }

    private lateinit var editorPanel: View
    private lateinit var shopNameInput: EditText
    private lateinit var upiIdInput: EditText
    private lateinit var errorView: TextView
    private lateinit var savedView: TextView
    private lateinit var shopNameValue: TextView
    private lateinit var upiIdValue: TextView
    private lateinit var mappedView: TextView
    private lateinit var qrTemplateValue: TextView
    private lateinit var hideModeValue: TextView
    private lateinit var qrTimerValue: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        editorPanel = findViewById(R.id.settingsEditorPanel)
        shopNameInput = findViewById(R.id.settingsShopName)
        upiIdInput = findViewById(R.id.settingsUpiId)
        errorView = findViewById(R.id.settingsError)
        savedView = findViewById(R.id.settingsSaved)
        shopNameValue = findViewById(R.id.settingsShopNameValue)
        upiIdValue = findViewById(R.id.settingsUpiIdValue)
        mappedView = findViewById(R.id.settingsMappedButton)
        qrTemplateValue = findViewById(R.id.settingsQrTemplateValue)
        hideModeValue = findViewById(R.id.settingsHideModeValue)
        qrTimerValue = findViewById(R.id.settingsQrTimerValue)

        shopNameInput.setText(shopName)
        upiIdInput.setText(upiId)

        findViewById<View>(R.id.settingsShopNameRow).setOnClickListener { openEditor(shopNameInput) }
        findViewById<View>(R.id.settingsUpiIdRow).setOnClickListener { openEditor(upiIdInput) }
        findViewById<Button>(R.id.settingsSaveButton).setOnClickListener { save() }
        findViewById<Button>(R.id.settingsDoneButton).setOnClickListener {
            editorPanel.visibility = View.GONE
            errorView.visibility = View.GONE
            savedView.visibility = View.GONE
        }
        findViewById<View>(R.id.settingsStaticQrRow).setOnClickListener {
            if (upiId.isEmpty()) {
                openEditor(upiIdInput)
                errorView.text = "Please save your shop name and UPI ID first."
                errorView.visibility = View.VISIBLE
                return@setOnClickListener
            }
            startActivity(
                Intent(this, QrActivity::class.java)
                    .putExtra(QrActivity.EXTRA_STATIC_QR, true)
            )
        }
        findViewById<View>(R.id.settingsMapperRow).setOnClickListener {
            startActivity(Intent(this, RemoteMapperActivity::class.java))
        }
        findViewById<View>(R.id.settingsAccessibilityRow).setOnClickListener {
            openAccessibilitySettings()
        }
        findViewById<View>(R.id.settingsQrTemplateRow).setOnClickListener {
            val current = QR_TEMPLATE_CHOICES.indexOf(qrTemplate)
            val next = QR_TEMPLATE_CHOICES[(current + 1) % QR_TEMPLATE_CHOICES.size]
            qrTemplate = next
            refreshValues()
        }
        findViewById<View>(R.id.settingsHideModeRow).setOnClickListener {
            hideMode = !hideMode
            refreshValues()
        }
        findViewById<View>(R.id.settingsQrTimerRow).setOnClickListener {
            val current = QR_TIMER_CHOICES.indexOf(qrAutoBackSeconds)
            val next = QR_TIMER_CHOICES[(current + 1) % QR_TIMER_CHOICES.size]
            qrAutoBackSeconds = next
            refreshValues()
        }
        refreshValues()
    }

    override fun onResume() {
        super.onResume()
        mappedView.text = buildString {
            append("Open Button: ")
            append(
                if (mappedKeyCode == ScreenPePrefs.NO_MAPPING) "not set yet"
                else "${ScreenPePrefs.keyName(mappedKeyCode)} (code $mappedKeyCode)"
            )
            append("\nShow QR Button: ")
            append(
                if (showQrKeyCode == ScreenPePrefs.NO_MAPPING) "not set yet"
                else "${ScreenPePrefs.keyName(showQrKeyCode)} (code $showQrKeyCode)"
            )
            append("\nStatic QR Button: ")
            append(
                if (staticQrKeyCode == ScreenPePrefs.NO_MAPPING) "not set yet"
                else "${ScreenPePrefs.keyName(staticQrKeyCode)} (code $staticQrKeyCode)"
            )
            append("\nPress to teach or change them in the Remote Mapper.")
        }
        refreshValues()
    }

    /** Shows the shop name / UPI ID editor and puts the cursor in [field]. */
    private fun openEditor(field: EditText) {
        shopNameInput.setText(shopName)
        upiIdInput.setText(upiId)
        errorView.visibility = View.GONE
        savedView.visibility = View.GONE
        editorPanel.visibility = View.VISIBLE
        field.requestFocus()
        field.setSelection(field.text.length)
    }

    private fun refreshValues() {
        shopNameValue.text = shopName.ifEmpty { "Not set" }
        upiIdValue.text = upiId.ifEmpty { "Not set" }
        val templateIndex = QR_TEMPLATE_CHOICES.indexOf(qrTemplate)
        qrTemplateValue.text =
            if (templateIndex >= 0) QR_TEMPLATE_NAMES[templateIndex] else "Classic"
        hideModeValue.text = if (hideMode) "On" else "Off"
        qrTimerValue.text = if (qrAutoBackSeconds <= 0) {
            "Never"
        } else {
            "$qrAutoBackSeconds seconds"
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
        refreshValues()
    }

    private fun openAccessibilitySettings() {
        // Android does not allow an app to enable its own accessibility
        // service; the user must switch it on here, once.
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
}
