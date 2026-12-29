package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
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
 * Sends requests ONLY to the owner's secure backend Cloud Function endpoint.
 * Meta WhatsApp Business Cloud API tokens and Phone Number IDs are NEVER stored in the APK.
 */
object WhatsappClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun buildPreview(
        template: WhatsappTemplate,
        gymName: String,
        memberName: String,
        planName: String,
        expiryDate: String,
        pendingAmount: String,
        paidAmount: String = "",
        customText: String = ""
    ): String = when (template) {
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
