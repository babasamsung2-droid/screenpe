package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.mappedKeyCode
import `in`.screenpe.app.ScreenPePrefs.shopName
import `in`.screenpe.app.ScreenPePrefs.upiId

/** Change shop name / UPI ID, open the Remote Mapper, open Accessibility Settings, About. */
class SettingsActivity : Activity() {

    private lateinit var shopNameInput: EditText
    private lateinit var upiIdInput: EditText
    private lateinit var errorView: TextView
    private lateinit var savedView: TextView
    private lateinit var mappedView: TextView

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

        findViewById<Button>(R.id.settingsSaveButton).setOnClickListener { save() }
        findViewById<Button>(R.id.settingsMapperButton).setOnClickListener {
            startActivity(Intent(this, RemoteMapperActivity::class.java))
        }
        findViewById<Button>(R.id.settingsAccessibilityButton).setOnClickListener {
            openAccessibilitySettings()
        }
    }

    override fun onResume() {
        super.onResume()
        mappedView.text = if (mappedKeyCode == ScreenPePrefs.NO_MAPPING) {
            "Your ScreenPe button: not set yet. Use the Remote Mapper above to choose one."
        } else {
            "Your ScreenPe button: ${ScreenPePrefs.keyName(mappedKeyCode)} (code $mappedKeyCode)"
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
