package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class WhatsappTemplate(
    val category: String,
    val label: String,
    val metaTemplateName: String,
    val group: String
) {
    EXPIRY_7_DAYS("EXPIRY_7_DAYS", "7 Days Before Expiry", "gym_expiry_7d_v1", "Expiry Reminders"),
    EXPIRY_3_DAYS("EXPIRY_3_DAYS", "3 Days Before Expiry", "gym_expiry_3d_v1", "Expiry Reminders"),
    EXPIRY_TODAY("EXPIRY_TODAY", "On Expiry Date", "gym_expiry_today_v1", "Expiry Reminders"),
    PENDING_FEE("PENDING_FEE", "Pending Fee Reminder", "gym_pending_fee_v1", "Payments"),
    PAYMENT_CONFIRMATION("PAYMENT_CONFIRMATION", "Payment Confirmation", "gym_payment_confirm_v1", "Payments"),
    PAYMENT_RECEIPT("PAYMENT_RECEIPT", "Payment Receipt", "gym_payment_receipt_v1", "Payments"),
    WELCOME("WELCOME", "Welcome Registration", "gym_welcome_v1", "Membership"),
    RENEWAL_CONFIRMATION("RENEWAL_CONFIRMATION", "Renewal Confirmation", "gym_renewal_v1", "Membership"),
    MEMBERSHIP_EXPIRED("MEMBERSHIP_EXPIRED", "Membership Expired", "gym_expired_v1", "Membership"),
    BIRTHDAY("BIRTHDAY", "Birthday Greeting", "gym_birthday_v1", "Other"),
    ANNOUNCEMENT("ANNOUNCEMENT", "Gym Announcement", "gym_announcement_v1", "Other"),
    CUSTOM("CUSTOM", "Owner Custom Message", "gym_custom_notice_v1", "Other");
}

sealed interface WhatsappDispatchResult {
    data class Simulated(val preview: String) : WhatsappDispatchResult
    data class Sent(val preview: String) : WhatsappDispatchResult
    data class PendingConfig(val reason: String, val preview: String) : WhatsappDispatchResult
    data class Failed(val error: String, val preview: String) : WhatsappDispatchResult
}

/**
 * Supports:
 * 1) Direct instant WhatsApp launch with formatted payment/receipt details & UPI pay link (no backend required).
 * 2) Direct PDF receipt sharing to WhatsApp via FileProvider.
 * 3) Official Meta WhatsApp Business Cloud API via owner's secure backend Cloud Function endpoint.
 */
object WhatsappClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    fun normalizeIndianWhatsappPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    /**
     * Generates a valid UPI deep link ONLY when the owner has configured a real UPI ID in Settings.
     */
    fun buildUpiPayLink(
        upiId: String,
        payeeName: String,
        amount: Double,
        note: String
    ): String {
        val cleanUpi = upiId.trim()
        if (cleanUpi.isBlank() || !cleanUpi.contains("@")) return ""
        val cleanName = payeeName.trim().ifBlank { "Golds Gym Sindagi" }
        val amtPart = if (amount > 0.0) "&am=${String.format(Locale.US, "%.2f", amount)}" else ""
        return "upi://pay?pa=${enc(cleanUpi)}&pn=${enc(cleanName)}$amtPart&cu=INR&tn=${enc(note.take(80))}"
    }

    fun buildPreview(
        template: WhatsappTemplate,
        gymName: String,
        memberName: String,
        planName: String,
        expiryDate: String,
        pendingAmount: String,
        paidAmount: String = "",
        customText: String = "",
        upiPayLink: String = "",
        upiId: String = ""
    ): String {
        val base = when (template) {
            WhatsappTemplate.EXPIRY_7_DAYS ->
                "Hi $memberName, your $planName membership at $gymName expires in 7 days ($expiryDate). Renew early to stay on track!"
            WhatsappTemplate.EXPIRY_3_DAYS ->
                "Reminder: $memberName, your $gymName membership expires in 3 days ($expiryDate). Please contact the front desk to renew."
            WhatsappTemplate.EXPIRY_TODAY ->
                "Hi $memberName, your $gymName membership expires today ($expiryDate). Renew today to continue uninterrupted access."
            WhatsappTemplate.PENDING_FEE ->
                "Hi $memberName, a balance of $pendingAmount is pending for your $planName plan at $gymName. Kindly clear it at your convenience."
            WhatsappTemplate.PAYMENT_CONFIRMATION ->
                "Thank you $memberName! We received $paidAmount at $gymName. Remaining balance: $pendingAmount."
            WhatsappTemplate.PAYMENT_RECEIPT ->
                "Receipt from $gymName: Payment of $paidAmount confirmed for $memberName ($planName). Balance due: $pendingAmount."
            WhatsappTemplate.WELCOME ->
                "Welcome to $gymName, $memberName! Your $planName membership is active until $expiryDate. Reply STOP anytime to opt out."
            WhatsappTemplate.RENEWAL_CONFIRMATION ->
                "Hi $memberName, your $gymName membership ($planName) has been renewed until $expiryDate. Let's crush your goals!"
            WhatsappTemplate.MEMBERSHIP_EXPIRED ->
                "Hi $memberName, your $gymName membership expired on $expiryDate. We'd love to welcome you back whenever you're ready."
            WhatsappTemplate.BIRTHDAY ->
                "Happy Birthday $memberName! Wishing you strength, health, and PRs all year from $gymName."
            WhatsappTemplate.ANNOUNCEMENT ->
                customText.ifBlank { "Important update from $gymName. Check with the front desk for schedule details." }
            WhatsappTemplate.CUSTOM ->
                customText.ifBlank { "Hello $memberName, message from $gymName." }
        }
        val includePay = template in setOf(
            WhatsappTemplate.PENDING_FEE,
            WhatsappTemplate.EXPIRY_7_DAYS,
            WhatsappTemplate.EXPIRY_3_DAYS,
            WhatsappTemplate.EXPIRY_TODAY,
            WhatsappTemplate.MEMBERSHIP_EXPIRED,
            WhatsappTemplate.PAYMENT_RECEIPT,
            WhatsappTemplate.PAYMENT_CONFIRMATION
        )
        return if (includePay && upiPayLink.isNotBlank()) {
            "$base\n\nPay via UPI (${upiId.trim()}):\n$upiPayLink"
        } else {
            base
        }
    }

    fun openDirectWhatsApp(context: Context, rawPhone: String, message: String): Boolean {
        val phone = normalizeIndianWhatsappPhone(rawPhone)
        val uri = Uri.parse("https://wa.me/$phone?text=${enc(message)}")
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
            }
        }
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sharePdfOnWhatsApp(context: Context, pdfFile: File, rawPhone: String, caption: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val phone = normalizeIndianWhatsappPhone(rawPhone)
        val jid = if (phone.length >= 10) "$phone@s.whatsapp.net" else null
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            try {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    if (jid != null) putExtra("jid", jid)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(fallback, "Share Payment Receipt"))
    }

    suspend fun dispatch(
        backendUrl: String,
        testMode: Boolean,
        idToken: String?,
        toPhone: String,
        template: WhatsappTemplate,
        messagePreview: String,
        dedupeKey: String
    ): WhatsappDispatchResult = withContext(Dispatchers.IO) {
        if (testMode) {
            return@withContext WhatsappDispatchResult.Simulated(messagePreview)
        }
        val trimmedUrl = backendUrl.trim()
        if (trimmedUrl.isBlank() || !trimmedUrl.startsWith("https://")) {
            return@withContext WhatsappDispatchResult.PendingConfig(
                reason = "Configure your HTTPS Firebase Cloud Function URL in Settings to send live WhatsApp messages.",
                preview = messagePreview
            )
        }
        try {
            val json = JSONObject().apply {
                put("to", toPhone)
                put("templateName", template.metaTemplateName)
                put("category", template.category)
                put("messageText", messagePreview)
                put("dedupeKey", dedupeKey)
            }
            val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val reqBuilder = Request.Builder()
                .url(trimmedUrl)
                .post(body)
            if (!idToken.isNullOrBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $idToken")
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    WhatsappDispatchResult.Sent(messagePreview)
                } else {
                    WhatsappDispatchResult.Failed(
                        error = "Backend HTTP ${resp.code}: ${resp.message}",
                        preview = messagePreview
                    )
                }
            }
        } catch (e: Exception) {
            WhatsappDispatchResult.Failed(
                error = e.localizedMessage ?: "Network error contacting WhatsApp backend",
                preview = messagePreview
            )
        }
    }
}
