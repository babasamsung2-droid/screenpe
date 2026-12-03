package `in`.screenpe.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Boot handling — stated honestly:
 *
 * Android does NOT let an app start an AccessibilityService by itself, and
 * ScreenPe does not attempt any workaround. If the user enabled the
 * "ScreenPe Button Listener" in Accessibility Settings, Android itself
 * restarts that service after a reboot on most TVs, so the mapped remote
 * button keeps working with nothing for this receiver to do.
 *
 * This receiver therefore only logs the boot. On the minority of TVs where
 * the manufacturer stops accessibility services after a reboot, the user
 * must turn the listener off and on again once in Accessibility Settings —
 * the Settings screen inside ScreenPe explains this.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i("ScreenPe", "Boot completed. The Accessibility button listener, if enabled by the user, is restarted by Android itself.")
        }
    }
}
