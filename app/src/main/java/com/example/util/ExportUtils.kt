package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceRecord
import com.example.data.model.GymSettings
import com.example.data.model.Member
import com.example.data.model.Payment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExportUtils {

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun saveBitmapAndShare(context: Context, bitmap: Bitmap, filename: String): File {
        val file = File(exportDir(context), filename)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        shareFile(context, file, "image/png", "Share QR Pass")
        return file
    }

    fun createReceiptPdf(
        context: Context,
        settings: GymSettings,
        payment: Payment,
        member: Member?
    ): File {
        val file = File(exportDir(context), "receipt_${payment.receiptNumber}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 17, 20)
        }
        canvas.drawRect(0f, 0f, 595f, 128f, headerPaint)

        val tealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 212, 200)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 104, 114)
            textSize = 12f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 24, 29)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.rgb(220, 226, 232)
            strokeWidth = 1f
        }

        canvas.drawText("GYM PRO · ${settings.gymName}", 40f, 56f, tealPaint)
        canvas.drawText("Official Payment Receipt", 40f, 82f, whitePaint)
        if (settings.address.isNotBlank()) {
            canvas.drawText(settings.address, 40f, 102f, whitePaint)
        }

        var y = 175f
        val rows = listOf(
            "Receipt Number" to payment.receiptNumber,
            "Date" to Formatters.formatDateTime(payment.paymentDate),
            "Member Name" to payment.memberName,
            "Mobile" to (member?.phone ?: "—"),
            "Membership Plan" to (member?.planName ?: "—"),
            "Valid Until" to (member?.let { Formatters.formatDate(it.expiryDate) } ?: "—"),
            "Payment Method" to payment.method.replace("_", " "),
            "Amount Received" to Formatters.formatInr(payment.amount),
            "Remaining Balance" to Formatters.formatInr(payment.balanceAfter),
            "Notes" to payment.notes.ifBlank { "—" }
        )

        rows.forEach { (k, v) ->
            canvas.drawText(k, 40f, y, labelPaint)
            canvas.drawText(v, 230f, y, valuePaint)
            canvas.drawLine(40f, y + 12f, 555f, y + 12f, linePaint)
            y += 40f
        }

        canvas.drawText("Owner: ${settings.ownerName}  |  Contact: ${settings.phone.ifBlank { "—" }}", 40f, 756f, labelPaint)
        canvas.drawText("Thank you for training with ${settings.gymName}.", 40f, 778f, labelPaint)
        canvas.drawText("App Developer: Shivaraj Biradar  ·  GYM PRO", 40f, 800f, labelPaint)

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun createSummaryReportPdf(
        context: Context,
        settings: GymSettings,
        dateLabel: String,
        members: List<Member>,
        payments: List<Payment>,
        attendance: List<AttendanceRecord>
    ): File {
        val file = File(exportDir(context), "gympro_report_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(13, 17, 20) }
        canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 212, 200)
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 12f }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 17, 20)
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(40, 50, 58); textSize = 12f }

        canvas.drawText("GYM PRO REPORT · ${settings.gymName}", 40f, 50f, titlePaint)
        canvas.drawText("Period: $dateLabel  |  Generated: ${Formatters.formatDateTime(System.currentTimeMillis())}", 40f, 76f, subPaint)

        val active = members.count { Formatters.computeMemberStatus(it.expiryDate).name == "ACTIVE" }
        val expiring = members.count { Formatters.computeMemberStatus(it.expiryDate).name == "EXPIRING_SOON" }
        val expired = members.count { Formatters.computeMemberStatus(it.expiryDate).name == "EXPIRED" }
        val collected = payments.sumOf { it.amount }
        val pending = members.sumOf { it.pendingAmount }

        var y = 150f
        canvas.drawText("Summary Metrics", 40f, y, sectionPaint)
        y += 28f
        val lines = listOf(
            "Total Members: ${members.size}",
            "Active: $active   |   Expiring Soon: $expiring   |   Expired: $expired",
            "Total Fees Collected (period): ${Formatters.formatInr(collected)}",
            "Total Pending Dues: ${Formatters.formatInr(pending)}",
            "Attendance Entries (period): ${attendance.size}"
        )
        lines.forEach {
            canvas.drawText(it, 40f, y, bodyPaint)
            y += 22f
        }

        y += 18f
        canvas.drawText("Recent Payments", 40f, y, sectionPaint)
        y += 24f
        payments.take(12).forEach { p ->
            canvas.drawText("${Formatters.formatDate(p.paymentDate)}  ·  ${p.memberName}  ·  ${Formatters.formatInr(p.amount)} (${p.method})", 40f, y, bodyPaint)
            y += 20f
        }

        y += 16f
        canvas.drawText("Members Overview (up to 12)", 40f, y, sectionPaint)
        y += 24f
        members.take(12).forEach { m ->
            canvas.drawText("${m.fullName} (${m.phone})  ·  ${m.planName}  ·  Exp: ${Formatters.formatDate(m.expiryDate)}  ·  Due: ${Formatters.formatInr(m.pendingAmount)}", 40f, y, bodyPaint)
            y += 20f
        }

        canvas.drawText("App Developer: Shivaraj Biradar  ·  GYM PRO", 40f, 806f, bodyPaint)
        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun exportCsvAndShare(context: Context, filename: String, headers: List<String>, rows: List<List<String>>): File {
        val file = File(exportDir(context), filename)
        val sb = StringBuilder()
        sb.append(headers.joinToString(",") { Formatters.escapeCsv(it) }).append("\n")
        rows.forEach { row ->
            sb.append(row.joinToString(",") { Formatters.escapeCsv(it) }).append("\n")
        }
        file.writeText(sb.toString())
        shareFile(context, file, "text/csv", "Export CSV")
        return file
    }

    fun exportJsonAndShare(context: Context, filename: String, jsonContent: String): File {
        val file = File(exportDir(context), filename)
        file.writeText(jsonContent)
        shareFile(context, file, "application/json", "Export GYM PRO Backup")
        return file
    }
}
