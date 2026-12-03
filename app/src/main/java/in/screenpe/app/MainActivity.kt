package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import `in`.screenpe.app.ScreenPePrefs.hideMode
import `in`.screenpe.app.ScreenPePrefs.setupDone

/**
 * Launcher entry point. It never shows its own screen: it sends the user to
 * the Setup Wizard on first launch, then to the Hide screen when Hide Mode
 * is on, and to the Amount Pad otherwise.
 * KeyMapperService also launches this activity for the Open Button, so the
 * mapped remote button follows exactly the same rule.
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        route()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        route()
    }

    private fun route() {
        val target = when {
            !setupDone -> SetupWizardActivity::class.java
            hideMode -> HideActivity::class.java
            else -> AmountPadActivity::class.java
        }
        startActivity(
            Intent(this, target).addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        )
        finish()
    }
}
