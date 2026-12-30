package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.net.URLEncoder

object GymChiefIntents {

    const val SUPPORT_WHATSAPP_E164 = "916366675503"
    const val SUPPORT_PHONE_DISPLAY = "+91 63666 75503"
    const val SUPPORT_EMAIL = "shivarajbiradar656@gmail.com"
    const val DEMO_PDF_NAME = "GymChief_Demo_Brochure.pdf"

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

    private fun extractDemoPdfUri(context: Context): Uri? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()
            val outFile = File(exportDir, DEMO_PDF_NAME)
            context.assets.open(DEMO_PDF_NAME).use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        } catch (_: Exception) {
            Toast.makeText(context, "Demo PDF could not be prepared", Toast.LENGTH_SHORT).show()
            null
        }
    }

    fun viewDemoPdf(context: Context) {
        val uri = extractDemoPdfUri(context) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No PDF viewer found. Opening share sheet instead.", Toast.LENGTH_SHORT).show()
            shareDemoPdf(context)
        }
    }

    fun shareDemoPdf(context: Context) {
        val uri = extractDemoPdfUri(context) ?: return
        val phone = runCatching { context.getString(R.string.support_phone_display) }
            .getOrDefault(SUPPORT_PHONE_DISPLAY)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "GymChief - Complete Gym Management App Demo Guide. Free trial & live demo: $phone"
            )
            clipData = ClipData.newUri(context.contentResolver, "GymChief Demo PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Share GymChief Demo PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to share Demo PDF", Toast.LENGTH_SHORT).show()
        }
    }
}
