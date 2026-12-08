package `in`.screenpe.app

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent

/** All ScreenPe data is stored locally on the TV. Nothing is sent anywhere. */
object ScreenPePrefs {
    private const val FILE = "screenpe_prefs"
    private const val KEY_SHOP_NAME = "shop_name"
    private const val KEY_UPI_ID = "upi_id"
    private const val KEY_SETUP_DONE = "setup_done"
    private const val KEY_MAPPED_KEYCODE = "mapped_keycode"
    private const val KEY_SHOW_QR_KEYCODE = "show_qr_keycode"
    private const val KEY_STATIC_QR_KEYCODE = "static_qr_keycode"
    private const val KEY_DRAFT_AMOUNT = "draft_amount"
    private const val KEY_QR_AUTO_BACK_SECONDS = "qr_auto_back_seconds"
    private const val KEY_QR_TEMPLATE = "qr_template"
    private const val KEY_HIDE_MODE = "hide_mode"
    private const val KEY_MAPPER_ACTIVE = "mapper_active"
    const val NO_MAPPING = -1
    const val DEFAULT_QR_AUTO_BACK_SECONDS = 30

    /** QR screen layouts offered in Settings > Display > QR Template. */
    const val TEMPLATE_CLASSIC = 0
    const val TEMPLATE_FULL_SCREEN = 1
    const val TEMPLATE_CENTRE_BIG = 2
    const val TEMPLATE_FULL_SCREEN_LEFT = 3

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var Context.shopName: String
        get() = prefs(this).getString(KEY_SHOP_NAME, "") ?: ""
        set(value) = prefs(this).edit().putString(KEY_SHOP_NAME, value.trim()).apply()

    var Context.upiId: String
        get() = prefs(this).getString(KEY_UPI_ID, "") ?: ""
        set(value) = prefs(this).edit().putString(KEY_UPI_ID, value.trim()).apply()

    var Context.setupDone: Boolean
        get() = prefs(this).getBoolean(KEY_SETUP_DONE, false)
        set(value) = prefs(this).edit().putBoolean(KEY_SETUP_DONE, value).apply()

    var Context.mappedKeyCode: Int
        get() = prefs(this).getInt(KEY_MAPPED_KEYCODE, NO_MAPPING)
        set(value) = prefs(this).edit().putInt(KEY_MAPPED_KEYCODE, value).apply()

    /** The second taught button: pressing it shows the QR for the draft amount directly. */
    var Context.showQrKeyCode: Int
        get() = prefs(this).getInt(KEY_SHOW_QR_KEYCODE, NO_MAPPING)
        set(value) = prefs(this).edit().putInt(KEY_SHOW_QR_KEYCODE, value).apply()

    /** The third taught button: pressing it shows the static (no fixed amount) QR directly. */
    var Context.staticQrKeyCode: Int
        get() = prefs(this).getInt(KEY_STATIC_QR_KEYCODE, NO_MAPPING)
        set(value) = prefs(this).edit().putInt(KEY_STATIC_QR_KEYCODE, value).apply()

    /**
     * The amount currently being typed, stored as the raw input text
     * (for example "250.50"). The Amount Pad and the Hide screen keep this
     * updated on every key press, so the Show QR button can use it at any time.
     */
    var Context.draftAmount: String
        get() = prefs(this).getString(KEY_DRAFT_AMOUNT, "") ?: ""
        set(value) = prefs(this).edit().putString(KEY_DRAFT_AMOUNT, value).apply()

    /** Seconds before the QR screen goes back on its own. 0 means never. */
    var Context.qrAutoBackSeconds: Int
        get() = prefs(this).getInt(KEY_QR_AUTO_BACK_SECONDS, DEFAULT_QR_AUTO_BACK_SECONDS)
        set(value) = prefs(this).edit().putInt(KEY_QR_AUTO_BACK_SECONDS, value).apply()

    /** Which QR screen layout to use: [TEMPLATE_CLASSIC] or [TEMPLATE_FULL_SCREEN]. */
    var Context.qrTemplate: Int
        get() = prefs(this).getInt(KEY_QR_TEMPLATE, TEMPLATE_CLASSIC)
        set(value) = prefs(this).edit().putInt(KEY_QR_TEMPLATE, value).apply()

    /** Hide Mode: opening ScreenPe shows only the logo, no amount screen. */
    var Context.hideMode: Boolean
        get() = prefs(this).getBoolean(KEY_HIDE_MODE, false)
        set(value) = prefs(this).edit().putBoolean(KEY_HIDE_MODE, value).apply()

    /**
     * True while the Remote Mapper is on screen. KeyMapperService stays quiet
     * then, so a button press while teaching is captured by the Mapper instead
     * of triggering the already-saved mapping.
     */
    var Context.mapperActive: Boolean
        get() = prefs(this).getBoolean(KEY_MAPPER_ACTIVE, false)
        set(value) = prefs(this).edit().putBoolean(KEY_MAPPER_ACTIVE, value).apply()

    /** Basic UPI ID check: local part, "@", and a handle, with no spaces. */
    fun isValidUpiId(value: String): Boolean {
        val v = value.trim()
        if (v.contains(' ') || v.length < 5) return false
        val at = v.indexOf('@')
        return at >= 2 && at < v.length - 1 && v.indexOf('@', at + 1) == -1
    }

    fun keyName(keyCode: Int): String = KeyEvent.keyCodeToString(keyCode)

    /**
     * Keys that are system-owned or vendor-locked on most TVs. A normal app
     * cannot reliably take these over (Home is intercepted by the system, and
     * Netflix / YouTube / Prime / Assistant buttons are usually handled by
     * vendor-privileged apps), so the mapper warns instead of promising.
     */
    fun lockedKeyWarning(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_HOME ->
            "This is the Home button. Android TV reserves it for the system, so ScreenPe cannot use it. Please choose another button."
        KeyEvent.KEYCODE_ASSIST, KeyEvent.KEYCODE_VOICE_ASSIST ->
            "This is the Assistant button. It is controlled by the TV system and cannot be reassigned by a normal app. Please choose another button."
        KeyEvent.KEYCODE_TV, KeyEvent.KEYCODE_TV_INPUT, KeyEvent.KEYCODE_TV_POWER,
        KeyEvent.KEYCODE_STB_POWER, KeyEvent.KEYCODE_AVR_POWER ->
            "This looks like a TV / power / input system button. It is controlled by the TV itself and cannot be reassigned. Please choose another button."
        KeyEvent.KEYCODE_GUIDE, KeyEvent.KEYCODE_DVR, KeyEvent.KEYCODE_CHANNEL_UP,
        KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_LAST_CHANNEL ->
            "This is a live-TV function button. Many TVs handle it in the TV tuner app, so it may not reach ScreenPe reliably. It is saved, but please test it — if it does not open ScreenPe, choose another button, for example a colour button."
        else -> {
            // Many vendor streaming buttons (Netflix, YouTube, Prime Video...)
            // arrive as unknown / vendor-specific codes above KEYCODE_LAST.
            if (keyCode > 300) {
                "This button sent an unusual vendor code ($keyCode). Buttons like Netflix, YouTube and Prime Video are usually locked to their own apps by the TV maker, so this may open that app instead of ScreenPe. It is saved — please test it, and if it does not work, teach a different button, for example a colour button."
            } else {
                null
            }
        }
    }

    /** Buttons the amount pad itself needs — never allow these as the launch button. */
    fun isReservedForApp(keyCode: Int): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> true
        else -> keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ||
                keyCode in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9
    }
}
