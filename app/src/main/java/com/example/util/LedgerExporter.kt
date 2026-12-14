package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.CompanySettings
import com.example.data.CompanySettingsStore
import com.example.data.CreditorSummary
import com.example.data.LedgerTransaction
import com.example.data.TeaBreakdown
import com.example.data.TransactionType
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object LedgerExporter {

    fun shareWhatsAppReminder(
        context: Context,
        summary: CreditorSummary,
        breakdown: List<TeaBreakdown>,
        companySettings: CompanySettings = CompanySettings()
    ) {
        val companyName = companySettings.effectiveCompanyName
        val teaLines = if (breakdown.isEmpty()) {
            "- Total Tea Assigned: ${formatKg(summary.totalAssignedKg)}"
        } else {
            breakdown.joinToString("\n") {
                "- ${it.teaName}: ${formatKg(it.totalKg)} (${formatNepaliRupees(it.totalAmount)})"
            }
        }

        val message = buildString {
            appendLine("Namaste ${summary.name},")
            appendLine("Here is your $companyName Tea Ledger summary:")
            appendLine()
            appendLine("*Assigned Tea Inventory:*")
            appendLine(teaLines)
            appendLine()
            appendLine("Total Billed: ${formatNepaliRupees(summary.totalBilledAmount)}")
            appendLine("Total Paid: ${formatNepaliRupees(summary.totalPaidAmount)}")
            appendLine("*Balance To Receive: ${formatNepaliRupees(summary.balanceDue)}*")
            appendLine()
            appendLine("Thank you — $companyName")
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
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Send Reminder via"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No messaging app found to share reminder.", Toast.LENGTH_SHORT).show()
        }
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
        transactions: List<LedgerTransaction>,
        companySettings: CompanySettings = CompanySettings()
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val companyName = companySettings.effectiveCompanyName
        val logoBitmap = CompanySettingsStore.loadLogoBitmap(companySettings.logoPath)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(9, 9, 11)
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(113, 113, 122)
            textSize = 10f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(228, 228, 231)
            strokeWidth = 1f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(140, 140, 150)
            textSize = 9f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        drawReceiptWatermark(canvas, pageWidth, pageHeight, companySettings, logoBitmap)
        drawPageFooter(canvas, pageWidth, pageHeight, companyName, pageNum, footerPaint)
        var y = 42f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 52) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                drawReceiptWatermark(canvas, pageWidth, pageHeight, companySettings, logoBitmap)
                drawPageFooter(canvas, pageWidth, pageHeight, companyName, pageNum, footerPaint)
                y = 45f
            }
        }

        // Header with optional company logo
        var headerTextX = 40f
        var headerBottomY = y + 18f
        if (logoBitmap != null) {
            val logoSize = 44f
            val dest = fitBitmapRect(logoBitmap.width, logoBitmap.height, 40f, 34f, logoSize, logoSize)
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(logoBitmap, Rect(0, 0, logoBitmap.width, logoBitmap.height), dest, logoPaint)
            headerTextX = 96f
            headerBottomY = 82f
        }

        canvas.drawText(companyName.uppercase(), headerTextX, y + 6f, titlePaint)
        canvas.drawText("TEA LEDGER & CREDIT RECEIPT", headerTextX, y + 22f, subtitlePaint)
        y = maxOf(y + 38f, headerBottomY + 8f)

        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 18f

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
        canvas.drawText("Total Billed: ${formatNepaliRupees(summary.totalBilledAmount)}", 265f, y, boldPaint)
        y += 16f
        canvas.drawText("Total Paid: ${formatNepaliRupees(summary.totalPaidAmount)}", 40f, y, boldPaint)
        canvas.drawText("Balance Due: ${formatNepaliRupees(summary.balanceDue)}", 265f, y, boldPaint)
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
        logoBitmap?.recycle()

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeCompany = companyName.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "Company" }
        val safeName = summary.name.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "creditor" }
        val file = File(exportDir, "${safeCompany}_${safeName}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, file, "application/pdf", "Share Statement PDF")
    }

    private fun drawReceiptWatermark(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        settings: CompanySettings,
        logoBitmap: Bitmap?
    ) {
        if (!settings.watermarkEnabled) return

        val centerX = pageWidth / 2f
        val centerY = pageHeight / 2f

        if (settings.useLogoAsWatermark && logoBitmap != null) {
            val maxWmSize = 240f
            val dest = fitBitmapRect(
                srcWidth = logoBitmap.width,
                srcHeight = logoBitmap.height,
                boxLeft = centerX - maxWmSize / 2f,
                boxTop = centerY - maxWmSize / 2f,
                boxWidth = maxWmSize,
                boxHeight = maxWmSize
            )
            val logoWmPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = 22
            }
            canvas.drawBitmap(logoBitmap, Rect(0, 0, logoBitmap.width, logoBitmap.height), dest, logoWmPaint)
        }

        val wmText = settings.effectiveWatermarkText.uppercase()
        if (wmText.isNotBlank()) {
            val fontSize = when {
                wmText.length > 22 -> 34f
                wmText.length > 14 -> 44f
                else -> 56f
            }
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(26, 24, 24, 27)
                textSize = fontSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.translate(centerX, centerY)
            canvas.rotate(-32f)
            val textOffsetY = if (settings.useLogoAsWatermark && logoBitmap != null) 145f else 18f
            canvas.drawText(wmText, 0f, textOffsetY, wmPaint)
            canvas.restore()
        }
    }

    private fun drawPageFooter(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        companyName: String,
        pageNum: Int,
        paint: Paint
    ) {
        canvas.drawText("Generated by $companyName", 40f, pageHeight - 24f, paint)
        val pageLabel = "Page $pageNum"
        val labelWidth = paint.measureText(pageLabel)
        canvas.drawText(pageLabel, pageWidth - 40f - labelWidth, pageHeight - 24f, paint)
    }

    private fun fitBitmapRect(
        srcWidth: Int,
        srcHeight: Int,
        boxLeft: Float,
        boxTop: Float,
        boxWidth: Float,
        boxHeight: Float
    ): RectF {
        if (srcWidth <= 0 || srcHeight <= 0) {
            return RectF(boxLeft, boxTop, boxLeft + boxWidth, boxTop + boxHeight)
        }
        val scale = min(boxWidth / srcWidth.toFloat(), boxHeight / srcHeight.toFloat())
        val drawW = srcWidth * scale
        val drawH = srcHeight * scale
        val left = boxLeft + (boxWidth - drawW) / 2f
        val top = boxTop + (boxHeight - drawH) / 2f
        return RectF(left, top, left + drawW, top + drawH)
    }

    fun shareCreditorCsv(
        context: Context,
        summary: CreditorSummary,
        transactions: List<LedgerTransaction>,
        companySettings: CompanySettings = CompanySettings()
    ) {
        val companyName = companySettings.effectiveCompanyName
        val csv = buildString {
            appendLine("Company,Creditor,Date,Type,Tea Name,Bags,Bag Size (kg),Loose (kg),Total Qty (kg),Rate (Rs/kg),Amount (Rs),Note")
            val companyClean = companyName.replace("\"", "\"\"")
            val nameClean = summary.name.replace("\"", "\"\"")
            transactions.reversed().forEach { tx ->
                val noteClean = tx.note.replace("\"", "\"\"")
                val teaClean = tx.teaNameSnapshot.replace("\"", "\"\"")
                appendLine(
                    "\"$companyClean\",\"$nameClean\",\"${formatTimestamp(tx.createdAt)}\",${tx.type},\"$teaClean\",${tx.bags},${tx.bagSizeKg},${tx.looseKg},${tx.quantityKg},${tx.ratePerKg},${tx.amount},\"$noteClean\""
                )
            }
            appendLine()
            appendLine("Total Assigned (kg),${summary.totalAssignedKg}")
            appendLine("Total Billed (Rs),${summary.totalBilledAmount}")
            appendLine("Total Paid (Rs),${summary.totalPaidAmount}")
            appendLine("Balance Due (Rs),${summary.balanceDue}")
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeCompany = companyName.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "Company" }
        val safeName = summary.name.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "creditor" }
        val file = File(exportDir, "${safeCompany}_${safeName}.csv")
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
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "No maps or browser app available.", Toast.LENGTH_SHORT).show()
            }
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
        try {
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No compatible app found to open this file.", Toast.LENGTH_SHORT).show()
        }
    }
}
