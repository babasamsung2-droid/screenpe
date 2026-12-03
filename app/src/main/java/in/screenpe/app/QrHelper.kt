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
     * upi://pay?pa=<upiId>&pn=<shopName>&am=<amount>&cu=INR
     * The amount is always formatted with exactly two decimal places.
     */
    fun upiUri(upiId: String, shopName: String, amount: Double): String {
        val pa = URLEncoder.encode(upiId.trim(), "UTF-8")
        val pn = URLEncoder.encode(shopName.trim(), "UTF-8")
        val am = String.format(Locale.US, "%.2f", amount)
        return "upi://pay?pa=$pa&pn=$pn&am=$am&cu=INR"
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

    /** "₹1,250.50" style formatting for display. */
    fun formatAmount(amount: Double): String =
        "₹" + String.format(Locale.US, "%,.2f", amount)
}
