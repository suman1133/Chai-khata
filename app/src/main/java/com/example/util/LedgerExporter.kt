package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.CreditorSummary
import com.example.data.LedgerTransaction
import com.example.data.TeaBreakdown
import com.example.data.TransactionType
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream

object LedgerExporter {

    fun shareWhatsAppReminder(
        context: Context,
        summary: CreditorSummary,
        breakdown: List<TeaBreakdown>
    ) {
        val teaLines = if (breakdown.isEmpty()) {
            "- Total Tea Assigned: ${formatKg(summary.totalAssignedKg)}"
        } else {
            breakdown.joinToString("\n") {
                "- ${it.teaName}: ${formatKg(it.totalKg)} (${formatNepaliRupees(it.totalAmount)})"
            }
        }

        val message = buildString {
            appendLine("Namaste ${summary.name},")
            appendLine("Here is your ChaiKhata Tea Ledger summary:")
            appendLine()
            appendLine("*Assigned Tea Inventory:*")
            appendLine(teaLines)
            appendLine()
            appendLine("Total Billed: ${formatNepaliRupees(summary.totalBilledAmount)}")
            appendLine("Total Paid: ${formatNepaliRupees(summary.totalPaidAmount)}")
            appendLine("*Balance To Receive: ${formatNepaliRupees(summary.balanceDue)}*")
            appendLine()
            appendLine("Thank you!")
        }

        val cleanPhone = normalizePhoneForWhatsApp(summary.phone)
        if (cleanPhone != null) {
            val url = "https://wa.me/$cleanPhone?text=${Uri.encode(message)}"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Fall back to standard chooser
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Send Reminder via"))
    }

    private fun normalizePhoneForWhatsApp(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 7) return null
        return when {
            digits.startsWith("977") && digits.length >= 12 -> digits
            digits.length == 10 && digits.startsWith("9") -> "977$digits"
            else -> digits
        }
    }

    fun shareCreditorStatementPdf(
        context: Context,
        summary: CreditorSummary,
        breakdown: List<TeaBreakdown>,
        transactions: List<LedgerTransaction>
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val titlePaint = Paint().apply {
            color = Color.rgb(18, 60, 47)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 45f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 45f
            }
        }

        canvas.drawText("CHAIKHATA — TEA LEDGER STATEMENT", 40f, y, titlePaint)
        y += 22f
        canvas.drawText("Creditor: ${summary.name}", 40f, y, boldPaint)
        y += 15f
        val contact = listOf(summary.phone, summary.address).filter { it.isNotBlank() }.joinToString(" • ")
        if (contact.isNotBlank()) {
            canvas.drawText(contact.take(85), 40f, y, textPaint)
            y += 15f
        }
        canvas.drawText("Generated: ${formatTimestamp(Timestamp.now())}", 40f, y, textPaint)
        y += 14f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 20f

        canvas.drawText("Total Tea Assigned: ${formatKg(summary.totalAssignedKg)}", 40f, y, boldPaint)
        canvas.drawText("Total Billed: ${formatNepaliRupees(summary.totalBilledAmount)}", 250f, y, boldPaint)
        y += 16f
        canvas.drawText("Total Paid: ${formatNepaliRupees(summary.totalPaidAmount)}", 40f, y, boldPaint)
        canvas.drawText("Balance Due: ${formatNepaliRupees(summary.balanceDue)}", 250f, y, boldPaint)
        y += 22f

        if (breakdown.isNotEmpty()) {
            canvas.drawText("Assigned Tea Breakdown:", 40f, y, boldPaint)
            y += 15f
            breakdown.forEach { b ->
                ensureSpace(16f)
                canvas.drawText(
                    "• ${b.teaName}: ${formatKg(b.totalKg)} (${formatNepaliRupees(b.totalAmount)})",
                    50f,
                    y,
                    textPaint
                )
                y += 14f
            }
            y += 10f
        }

        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 16f
        canvas.drawText("Date", 40f, y, boldPaint)
        canvas.drawText("Particulars", 140f, y, boldPaint)
        canvas.drawText("Qty / Rate", 335f, y, boldPaint)
        canvas.drawText("Amount", 465f, y, boldPaint)
        y += 8f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 15f

        transactions.reversed().forEach { tx ->
            ensureSpace(20f)
            val isAssign = tx.transactionType == TransactionType.ASSIGN_TEA
            canvas.drawText(formatShortDate(tx.createdAt), 40f, y, textPaint)
            val particulars = if (isAssign) {
                tx.teaNameSnapshot
            } else {
                "Payment (${tx.note.ifBlank { "Cash" }})"
            }
            canvas.drawText(particulars.take(30), 140f, y, textPaint)
            val qtyRate = if (isAssign) {
                "${formatKg(tx.quantityKg)} @ ${formatCompactNumber(tx.ratePerKg)}"
            } else {
                "-"
            }
            canvas.drawText(qtyRate.take(20), 335f, y, textPaint)
            canvas.drawText(
                (if (isAssign) "+ " else "- ") + formatNepaliRupees(tx.amount),
                465f,
                y,
                textPaint
            )
            y += 16f
        }

        doc.finishPage(page)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = summary.name.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "creditor" }
        val file = File(exportDir, "ChaiKhata_${safeName}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, file, "application/pdf", "Share Statement PDF")
    }

    fun shareCreditorCsv(
        context: Context,
        summary: CreditorSummary,
        transactions: List<LedgerTransaction>
    ) {
        val csv = buildString {
            appendLine("Creditor,Date,Type,Tea Name,Bags,Bag Size (kg),Loose (kg),Total Qty (kg),Rate (Rs/kg),Amount (Rs),Note")
            transactions.reversed().forEach { tx ->
                val noteClean = tx.note.replace("\"", "\"\"")
                val teaClean = tx.teaNameSnapshot.replace("\"", "\"\"")
                val nameClean = summary.name.replace("\"", "\"\"")
                appendLine(
                    "\"$nameClean\",\"${formatTimestamp(tx.createdAt)}\",${tx.type},\"$teaClean\",${tx.bags},${tx.bagSizeKg},${tx.looseKg},${tx.quantityKg},${tx.ratePerKg},${tx.amount},\"$noteClean\""
                )
            }
            appendLine()
            appendLine("Total Assigned (kg),${summary.totalAssignedKg}")
            appendLine("Total Billed (Rs),${summary.totalBilledAmount}")
            appendLine("Total Paid (Rs),${summary.totalPaidAmount}")
            appendLine("Balance Due (Rs),${summary.balanceDue}")
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = summary.name.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "creditor" }
        val file = File(exportDir, "ChaiKhata_${safeName}.csv")
        file.writeText(csv)

        shareFile(context, file, "text/csv", "Share Ledger CSV")
    }

    fun launchGoogleMapsNavigation(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String
    ) {
        val navUri = Uri.parse("google.navigation:q=$latitude,$longitude")
        val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage("com.google.android.apps.maps")
        }
        try {
            context.startActivity(navIntent)
        } catch (_: ActivityNotFoundException) {
            val webUri = Uri.parse(
                "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude&query=${Uri.encode(label)}"
            )
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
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
        context.startActivity(Intent.createChooser(intent, title))
    }
}
