package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.TextView
import `in`.screenpe.app.ScreenPePrefs.mappedKeyCode

/**
 * "Teach Your Button": the shopkeeper presses any remote button and ScreenPe
 * learns its Android keycode. Because the code is learned (not hard-coded),
 * the mapper works with any TV brand's remote.
 *
 * Listening works through dispatchKeyEvent, which sees every key delivered to
 * this activity — including Home on some TVs. Home and vendor streaming
 * buttons are still intercepted by the system / vendor apps system-wide, so
 * the mapper warns about them instead of pretending they will work.
 */
class RemoteMapperActivity : Activity() {

    private var listening = false
    private var detectedKeyCode: Int = ScreenPePrefs.NO_MAPPING

    private lateinit var currentView: TextView
    private lateinit var statusView: TextView
    private lateinit var warningView: TextView
    private lateinit var saveButton: Button
    private lateinit var teachButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_remote_mapper)

        currentView = findViewById(R.id.mapperCurrent)
        statusView = findViewById(R.id.mapperStatus)
        warningView = findViewById(R.id.mapperWarning)
        saveButton = findViewById(R.id.mapperSaveButton)
        teachButton = findViewById(R.id.teachButton)

        teachButton.setOnClickListener {
            listening = true
            detectedKeyCode = ScreenPePrefs.NO_MAPPING
            saveButton.isEnabled = false
            warningView.visibility = View.GONE
            statusView.text = "Now press the remote button you want to use for ScreenPe…"
            // Keep focus on this screen so the next key press is captured here.
            teachButton.requestFocus()
        }

        saveButton.setOnClickListener {
            if (detectedKeyCode != ScreenPePrefs.NO_MAPPING) {
                mappedKeyCode = detectedKeyCode
                statusView.text =
                    "Saved. Your ScreenPe button is now: ${ScreenPePrefs.keyName(detectedKeyCode)} (code $detectedKeyCode).\n" +
                        "Turn On the ScreenPe Button Listener in Accessibility Settings, then test your button from the TV home screen."
                refreshCurrent()
            }
        }

        findViewById<Button>(R.id.mapperClearButton).setOnClickListener {
            mappedKeyCode = ScreenPePrefs.NO_MAPPING
            detectedKeyCode = ScreenPePrefs.NO_MAPPING
            saveButton.isEnabled = false
            warningView.visibility = View.GONE
            statusView.text = "Mapping cleared. No remote button will open ScreenPe until you teach one."
            refreshCurrent()
        }

        findViewById<Button>(R.id.mapperAccessibilityButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        statusView.text = "Press “Teach Your Button”, then press a button on your remote."
        refreshCurrent()
        teachButton.requestFocus()
    }

    private fun refreshCurrent() {
        currentView.text = if (mappedKeyCode == ScreenPePrefs.NO_MAPPING) {
            "Current ScreenPe button: none"
        } else {
            "Current ScreenPe button: ${ScreenPePrefs.keyName(mappedKeyCode)} (code $mappedKeyCode)"
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (listening && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val code = event.keyCode
            // The Teach button itself is operated with OK/Enter — never learn those,
            // nor the navigation keys ScreenPe needs for its own screens.
            if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER ||
                code == KeyEvent.KEYCODE_NUMPAD_ENTER
            ) {
                return super.dispatchKeyEvent(event)
            }
            listening = false
            if (ScreenPePrefs.isReservedForApp(code)) {
                detectedKeyCode = ScreenPePrefs.NO_MAPPING
                saveButton.isEnabled = false
                warningView.text =
                    "That button (${ScreenPePrefs.keyName(code)}) is needed to use ScreenPe's own screens, so it cannot be your ScreenPe button. Please teach a different button."
                warningView.visibility = View.VISIBLE
                statusView.text = "Please teach a different button."
                return true
            }
            detectedKeyCode = code
            saveButton.isEnabled = true
            statusView.text = "Detected button: ${ScreenPePrefs.keyName(code)} (code $code).\nPress “Save Button” to use it, or teach again."
            val warning = ScreenPePrefs.lockedKeyWarning(code)
            if (warning != null) {
                warningView.text = warning
                warningView.visibility = View.VISIBLE
            } else {
                warningView.visibility = View.GONE
            }
            saveButton.requestFocus()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
