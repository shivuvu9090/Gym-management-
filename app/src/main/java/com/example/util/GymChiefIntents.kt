package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.R
import java.net.URLEncoder

object GymChiefIntents {

    const val SUPPORT_WHATSAPP_E164 = "916366675503"
    const val SUPPORT_PHONE_DISPLAY = "+91 63666 75503"
    const val SUPPORT_EMAIL = "shivarajbiradar656@gmail.com"

    fun openSupportWhatsApp(context: Context, message: String = "Hi GymChief team, I need help setting up my gym.") {
        val number = runCatching { context.getString(R.string.support_whatsapp_e164) }
            .getOrDefault(SUPPORT_WHATSAPP_E164)
        openWhatsApp(context, number, message)
    }

    fun openWhatsApp(context: Context, rawPhone: String, message: String, countryCode: String = "+91") {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isBlank()) {
            Toast.makeText(context, "Phone number not set", Toast.LENGTH_SHORT).show()
            return
        }
        val cleanCc = countryCode.filter { it.isDigit() }.ifBlank { "91" }
        val fullNumber = if (digits.length == 10) "$cleanCc$digits" else digits
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$fullNumber?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "WhatsApp is not installed on this phone", Toast.LENGTH_SHORT).show()
        }
    }

    fun openDialer(context: Context, phone: String) {
        if (phone.isBlank()) {
            Toast.makeText(context, "Phone number not set", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open phone dialer", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSupportEmail(context: Context, subject: String = "GymChief Support", body: String = "") {
        val email = runCatching { context.getString(R.string.support_email) }
            .getOrDefault(SUPPORT_EMAIL)
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            if (body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No email app found. Email: $email", Toast.LENGTH_LONG).show()
        }
    }

    fun shareText(context: Context, text: String, title: String = "Share") {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
