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
import `in`.screenpe.app.ScreenPePrefs.mapperActive
import `in`.screenpe.app.ScreenPePrefs.showQrKeyCode

/**
 * "Teach Your Buttons": the shopkeeper teaches ScreenPe TWO remote buttons —
 *  - the Open Button, which opens ScreenPe from anywhere, and
 *  - the Show QR Button, which shows the payment QR for the amount being
 *    typed, without opening the amount screen first.
 *
 * The shopkeeper presses a remote button and ScreenPe learns its Android
 * keycode. Because the code is learned (not hard-coded), the mapper works
 * with any TV brand's remote. The two buttons must be different.
 *
 * Listening works through dispatchKeyEvent, which sees every key delivered
 * to this activity — including Home on some TVs. Home and vendor streaming
 * buttons are still intercepted by the system / vendor apps system-wide, so
 * the mapper warns about them instead of pretending they will work.
 */
class RemoteMapperActivity : Activity() {

    private enum class Target { OPEN, QR }

    /** The views of one teach section. */
    private class Section(
        val current: TextView,
        val status: TextView,
        val warning: TextView,
        val teach: Button,
        val save: Button
    )

    private var listeningFor: Target? = null
    private var detectedKeyCode: Int = ScreenPePrefs.NO_MAPPING

    private lateinit var openSection: Section
    private lateinit var qrSection: Section

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_remote_mapper)

        openSection = Section(
            current = findViewById(R.id.mapperOpenCurrent),
            status = findViewById(R.id.mapperOpenStatus),
            warning = findViewById(R.id.mapperOpenWarning),
            teach = findViewById(R.id.teachOpenButton),
            save = findViewById(R.id.mapperSaveOpenButton)
        )
        qrSection = Section(
            current = findViewById(R.id.mapperQrCurrent),
            status = findViewById(R.id.mapperQrStatus),
            warning = findViewById(R.id.mapperQrWarning),
            teach = findViewById(R.id.teachQrButton),
            save = findViewById(R.id.mapperSaveQrButton)
        )

        wireSection(Target.OPEN, openSection)
        wireSection(Target.QR, qrSection)

        findViewById<Button>(R.id.mapperClearOpenButton).setOnClickListener {
            mappedKeyCode = ScreenPePrefs.NO_MAPPING
            cancelDetection(Target.OPEN)
            openSection.status.text = "Open Button cleared. No remote button will open ScreenPe until you teach one."
            refreshCurrents()
        }
        findViewById<Button>(R.id.mapperClearQrButton).setOnClickListener {
            showQrKeyCode = ScreenPePrefs.NO_MAPPING
            cancelDetection(Target.QR)
            qrSection.status.text = "Show QR Button cleared. Teach a button here to show the QR directly."
            refreshCurrents()
        }
        findViewById<Button>(R.id.mapperAccessibilityButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        openSection.status.text = "Press “Teach Open Button”, then press a button on your remote."
        qrSection.status.text = "Press “Teach Show QR Button”, then press a button on your remote."
        refreshCurrents()
        openSection.teach.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        // While teaching, the Button Listener must not act on saved buttons.
        mapperActive = true
        refreshCurrents()
    }

    override fun onPause() {
        mapperActive = false
        listeningFor = null
        super.onPause()
    }

    private fun wireSection(target: Target, section: Section) {
        section.teach.setOnClickListener {
            listeningFor = target
            detectedKeyCode = ScreenPePrefs.NO_MAPPING
            section.save.isEnabled = false
            section.warning.visibility = View.GONE
            section.status.text = if (target == Target.OPEN) {
                "Now press the remote button you want to use to open ScreenPe…"
            } else {
                "Now press the remote button you want to use to show the QR…"
            }
            // Keep focus on this screen so the next key press is captured here.
            section.teach.requestFocus()
        }
        section.save.setOnClickListener {
            if (detectedKeyCode == ScreenPePrefs.NO_MAPPING) return@setOnClickListener
            val name = "${ScreenPePrefs.keyName(detectedKeyCode)} (code $detectedKeyCode)"
            if (target == Target.OPEN) {
                mappedKeyCode = detectedKeyCode
                section.status.text =
                    "Saved. Your Open Button is now: $name.\n" +
                        "Turn On the ScreenPe Button Listener in Accessibility Settings, then test your button from the TV home screen."
            } else {
                showQrKeyCode = detectedKeyCode
                section.status.text =
                    "Saved. Your Show QR Button is now: $name.\n" +
                        "Type an amount, press this button, and the QR opens directly."
            }
            detectedKeyCode = ScreenPePrefs.NO_MAPPING
            section.save.isEnabled = false
            refreshCurrents()
        }
    }

    private fun cancelDetection(target: Target) {
        if (listeningFor == target) listeningFor = null
        detectedKeyCode = ScreenPePrefs.NO_MAPPING
        val section = sectionFor(target)
        section.save.isEnabled = false
        section.warning.visibility = View.GONE
    }

    private fun sectionFor(target: Target): Section =
        if (target == Target.OPEN) openSection else qrSection

    private fun savedCodeFor(target: Target): Int =
        if (target == Target.OPEN) mappedKeyCode else showQrKeyCode

    private fun refreshCurrents() {
        openSection.current.text = if (mappedKeyCode == ScreenPePrefs.NO_MAPPING) {
            "Current Open Button: none"
        } else {
            "Current Open Button: ${ScreenPePrefs.keyName(mappedKeyCode)} (code $mappedKeyCode)"
        }
        qrSection.current.text = if (showQrKeyCode == ScreenPePrefs.NO_MAPPING) {
            "Current Show QR Button: none"
        } else {
            "Current Show QR Button: ${ScreenPePrefs.keyName(showQrKeyCode)} (code $showQrKeyCode)"
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val target = listeningFor
        if (target != null && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val code = event.keyCode
            // The Teach buttons themselves are operated with OK/Enter — never
            // learn those, nor the navigation keys ScreenPe needs itself.
            if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER ||
                code == KeyEvent.KEYCODE_NUMPAD_ENTER
            ) {
                return super.dispatchKeyEvent(event)
            }
            listeningFor = null
            val section = sectionFor(target)
            if (ScreenPePrefs.isReservedForApp(code)) {
                detectedKeyCode = ScreenPePrefs.NO_MAPPING
                section.save.isEnabled = false
                section.warning.text =
                    "That button (${ScreenPePrefs.keyName(code)}) is needed to use ScreenPe's own screens, so it cannot be used here. Please teach a different button."
                section.warning.visibility = View.VISIBLE
                section.status.text = "Please teach a different button."
                return true
            }
            // The two taught buttons must be different buttons.
            val other = if (target == Target.OPEN) Target.QR else Target.OPEN
            if (code == savedCodeFor(other)) {
                detectedKeyCode = ScreenPePrefs.NO_MAPPING
                section.save.isEnabled = false
                section.warning.text =
                    "That button is already your ${if (other == Target.OPEN) "Open Button" else "Show QR Button"}. " +
                        "The two buttons must be different — please teach a different button here."
                section.warning.visibility = View.VISIBLE
                section.status.text = "Please teach a different button."
                return true
            }
            detectedKeyCode = code
            section.save.isEnabled = true
            section.status.text = "Detected button: ${ScreenPePrefs.keyName(code)} (code $code).\nPress “Save Button” to use it, or teach again."
            val warning = ScreenPePrefs.lockedKeyWarning(code)
            if (warning != null) {
                section.warning.text = warning
                section.warning.visibility = View.VISIBLE
            } else {
                section.warning.visibility = View.GONE
            }
            section.save.requestFocus()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
