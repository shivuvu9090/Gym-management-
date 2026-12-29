package com.example.util

import com.example.data.model.MemberStatus
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

object Formatters {
    private val inrFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }

    private val dateDisplay = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeDisplay = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
    private val dateTimeDisplay = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val monthLabelFormat = SimpleDateFormat("MMM", Locale.ENGLISH)
    private val monthYearKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)

    fun formatInr(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return inrFormat.format(safe)
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "—"
        return synchronized(dateDisplay) { dateDisplay.format(Date(millis)) }
    }

    fun formatDateKey(millis: Long = System.currentTimeMillis()): String =
        synchronized(dateKeyFormat) { dateKeyFormat.format(Date(millis)) }

    fun formatTime(millis: Long): String {
        if (millis <= 0L) return "—"
        return synchronized(timeDisplay) { timeDisplay.format(Date(millis)) }
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "—"
        return synchronized(dateTimeDisplay) { dateTimeDisplay.format(Date(millis)) }
    }

    fun formatMonthLabel(millis: Long): String =
        synchronized(monthLabelFormat) { monthLabelFormat.format(Date(millis)) }

    fun formatMonthYearKey(millis: Long): String =
        synchronized(monthYearKeyFormat) { monthYearKeyFormat.format(Date(millis)) }

    fun startOfTodayMillis(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun addDaysMillis(startMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.DAY_OF_YEAR, days.coerceAtLeast(1))
        }
        return cal.timeInMillis
    }

    fun daysUntil(expiryMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = expiryMillis - nowMillis
        return ceil(diff.toDouble() / 86_400_000.0).toInt()
    }

    fun computeMemberStatus(expiryMillis: Long, nowMillis: Long = System.currentTimeMillis()): MemberStatus {
        val daysLeft = daysUntil(expiryMillis, nowMillis)
        return when {
            daysLeft < 0 -> MemberStatus.EXPIRED
            daysLeft <= 7 -> MemberStatus.EXPIRING_SOON
            else -> MemberStatus.ACTIVE
        }
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateQrToken(memberKey: String): String {
        val randBytes = ByteArray(10)
        SecureRandom().nextBytes(randBytes)
        val suffix = randBytes.joinToString("") { "%02X".format(it) }
        val cleanKey = memberKey.filter { it.isLetterOrDigit() }.take(8).uppercase(Locale.US).ifBlank { "MBR" }
        return "GYMPRO-$cleanKey-$suffix"
    }

    fun generateReceiptNumber(sequenceHint: Int): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val rand = (100..999).random()
        return "GP-$year-${"%04d".format(sequenceHint.coerceAtLeast(1))}-$rand"
    }

    fun isBirthdayToday(dobString: String): Boolean {
        if (dobString.length < 10) return false
        val today = formatDateKey()
        return dobString.endsWith(today.substring(5))
    }

    fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }

    fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() || it == '+' }
        return digits.ifBlank { raw.trim() }
    }
}
