package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

object QrUtils {

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M)
            put(EncodeHintType.MARGIN, 1)
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val darkColor = Color.rgb(13, 17, 20)
        val lightColor = Color.WHITE
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) darkColor else lightColor)
            }
        }
        return bitmap
    }

    fun generateBrandedQrCard(
        gymName: String,
        memberName: String,
        planName: String,
        expiryText: String,
        qrPayload: String
    ): Bitmap {
        val width = 760
        val height = 1000
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Charcoal card background
        canvas.drawColor(Color.rgb(13, 17, 20))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(26, 34, 41)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.rgb(0, 212, 200)
        }
        val cardRect = RectF(32f, 32f, width - 32f, height - 32f)
        canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)
        canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 212, 200)
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(158, 176, 188)
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val passHeader = if (gymName.equals("God's Gym", ignoreCase = true)) "GOD'S GYM" else "GOD'S GYM · ${gymName.uppercase()}"
        canvas.drawText(passHeader, width / 2f, 125f, titlePaint)
        canvas.drawText("OFFICIAL MEMBER ACCESS PASS", width / 2f, 170f, subPaint)

        // White QR container
        val qrFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(130f, 220f, 630f, 720f), 28f, 28f, qrFramePaint)
        val qrBitmap = generateQrBitmap(qrPayload, 460)
        canvas.drawBitmap(qrBitmap, 150f, 240f, null)

        canvas.drawText(memberName, width / 2f, 800f, namePaint)
        canvas.drawText("Plan: $planName", width / 2f, 855f, subPaint)
        canvas.drawText("Valid until: $expiryText", width / 2f, 900f, subPaint)
        return bitmap
    }
}

class ZxingQrAnalyzer(
    private val onQrDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val reader = QRCodeReader()
    private val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
        put(DecodeHintType.TRY_HARDER, true)
    }

    @Volatile
    private var lastScanTime = 0L

    override fun analyze(image: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastScanTime < 1500L) {
            image.close()
            return
        }
        try {
            val plane = image.planes.firstOrNull()
            if (plane != null) {
                val buffer = plane.buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                val source = PlanarYUVLuminanceSource(
                    bytes,
                    image.width,
                    image.height,
                    0,
                    0,
                    image.width,
                    image.height,
                    false
                )
                val bitmap = BinaryBitmap(HybridBinarizer(source))
                val result = reader.decode(bitmap, hints)
                if (!result.text.isNullOrBlank()) {
                    lastScanTime = now
                    onQrDetected(result.text.trim())
                }
            }
        } catch (_: Exception) {
            // Frame did not contain a decodable QR code
        } finally {
            reader.reset()
            image.close()
        }
    }
}
