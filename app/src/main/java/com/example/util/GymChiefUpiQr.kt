package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URLEncoder
import java.util.EnumMap

object GymChiefUpiQr {

    fun buildUpiPayload(
        upiId: String,
        payeeName: String,
        amount: Double? = null,
        note: String = "Gym membership fee"
    ): String {
        val cleanUpi = upiId.trim()
        val encodedName = URLEncoder.encode(payeeName.ifBlank { "GymChief" }, "UTF-8")
        val encodedNote = URLEncoder.encode(note, "UTF-8")
        val base = "upi://pay?pa=$cleanUpi&pn=$encodedName&cu=INR&tn=$encodedNote"
        return if (amount != null && amount > 0.0) {
            "$base&am=${String.format(java.util.Locale.US, "%.2f", amount)}"
        } else base
    }

    fun generateBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M)
                put(EncodeHintType.MARGIN, 1)
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
            }
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val dark = Color.rgb(16, 18, 10)
            val light = Color.rgb(245, 246, 238)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) dark else light)
                }
            }
            bmp
        }.getOrNull()
    }
}
