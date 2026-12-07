package `in`.screenpe.app

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import java.net.URLEncoder
import java.util.EnumMap
import java.util.Locale

/** Builds UPI payment strings and renders QR bitmaps fully offline with ZXing. */
object QrHelper {

    /**
     * upi://pay?pa=<upiId>&am=<amount>&cu=INR
     * The amount is always formatted with exactly two decimal places.
     *
     * Deliberately NO "pn" (payee name) parameter: the name shown to the
     * customer must be the name registered against the UPI ID itself, which
     * the customer's UPI app fetches from the bank/NPCI. Sending the shop's
     * display name here caused "invalid" errors when it did not match the
     * name registered on the UPI ID. The shop name is only shown on the TV
     * screen, never inside the QR.
     */
    fun upiUri(upiId: String, amount: Double): String {
        val pa = URLEncoder.encode(upiId.trim(), "UTF-8")
        val am = String.format(Locale.US, "%.2f", amount)
        return "upi://pay?pa=$pa&am=$am&cu=INR"
    }

    /**
     * Static QR: upi://pay?pa=<upiId>&cu=INR — deliberately NO "am"
     * parameter, so the customer enters the amount in their own UPI app,
     * exactly like a printed QR stand. Also no "pn" — see [upiUri].
     */
    fun staticUpiUri(upiId: String): String {
        val pa = URLEncoder.encode(upiId.trim(), "UTF-8")
        return "upi://pay?pa=$pa&cu=INR"
    }

    /** Renders [content] as a square black-on-white QR bitmap. Runs fine on the UI thread for one QR. */
    fun qrBitmap(content: String, sizePx: Int = 880): Bitmap {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.MARGIN, 1)
        }
        val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    /**
     * Display formatting with Indian digit grouping: "₹250", "₹1,250",
     * "₹1,00,000". Whole rupees are shown with no decimal part; paise, when
     * present, are always shown as exactly two digits ("₹250.50").
     * (The QR itself still encodes the exact amount — see [upiUri].)
     */
    fun formatAmount(amount: Double): String {
        val totalPaise = Math.round(amount * 100)
        val rupees = totalPaise / 100
        val paise = totalPaise % 100
        val grouped = String.format(Locale("en", "IN"), "%,d", rupees)
        return if (paise == 0L) {
            "₹$grouped"
        } else {
            "₹$grouped." + String.format(Locale.US, "%02d", paise)
        }
    }
}
