package `in`.screenpe.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import `in`.screenpe.app.ScreenPePrefs.setupDone

/**
 * Launcher entry point. It never shows its own screen: it sends the user to
 * the Setup Wizard on first launch, and straight to the Amount Pad after that.
 * KeyMapperService also launches this activity, so the mapped remote button
 * follows exactly the same rule.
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
        val target = if (setupDone) AmountPadActivity::class.java else SetupWizardActivity::class.java
        startActivity(
            Intent(this, target).addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        )
        finish()
    }
}
