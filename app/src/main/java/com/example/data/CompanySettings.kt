package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

data class CompanySettings(
    val companyName: String = DEFAULT_COMPANY_NAME,
    val logoPath: String? = null,
    val watermarkEnabled: Boolean = true,
    val watermarkText: String = "",
    val useLogoAsWatermark: Boolean = true
) {
    val effectiveCompanyName: String
        get() = companyName.trim().ifBlank { DEFAULT_COMPANY_NAME }

    val effectiveWatermarkText: String
        get() = watermarkText.trim().ifBlank { effectiveCompanyName }

    companion object {
        const val DEFAULT_COMPANY_NAME = "ChaiKhata"
    }
}

object CompanySettingsStore {
    private const val PREFS_NAME = "chaikhata_prefs"
    private const val KEY_COMPANY_NAME = "company_name"
    private const val KEY_LOGO_PATH = "company_logo_path"
    private const val KEY_WATERMARK_ENABLED = "watermark_enabled"
    private const val KEY_WATERMARK_TEXT = "watermark_text"
    private const val KEY_USE_LOGO_WATERMARK = "use_logo_watermark"
    private const val LOGO_FILENAME = "company_logo.png"

    fun load(context: Context): CompanySettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawPath = prefs.getString(KEY_LOGO_PATH, null)
        val validLogoPath = rawPath?.takeIf { File(it).exists() }
        return CompanySettings(
            companyName = prefs.getString(KEY_COMPANY_NAME, CompanySettings.DEFAULT_COMPANY_NAME)
                ?.takeIf { it.isNotBlank() } ?: CompanySettings.DEFAULT_COMPANY_NAME,
            logoPath = validLogoPath,
            watermarkEnabled = prefs.getBoolean(KEY_WATERMARK_ENABLED, true),
            watermarkText = prefs.getString(KEY_WATERMARK_TEXT, "") ?: "",
            useLogoAsWatermark = prefs.getBoolean(KEY_USE_LOGO_WATERMARK, true)
        )
    }

    fun save(context: Context, settings: CompanySettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_COMPANY_NAME, settings.companyName.trim().ifBlank { CompanySettings.DEFAULT_COMPANY_NAME })
            .putString(KEY_LOGO_PATH, settings.logoPath)
            .putBoolean(KEY_WATERMARK_ENABLED, settings.watermarkEnabled)
            .putString(KEY_WATERMARK_TEXT, settings.watermarkText)
            .putBoolean(KEY_USE_LOGO_WATERMARK, settings.useLogoAsWatermark)
            .apply()
    }

    fun importLogoFromUri(context: Context, uri: Uri): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1024) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scaled = scaleBitmapDown(decoded, 512)
            val destFile = File(context.filesDir, LOGO_FILENAME)
            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (scaled !== decoded) {
                scaled.recycle()
            }
            decoded.recycle()

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_LOGO_PATH, destFile.absolutePath).apply()
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun clearLogo(context: Context) {
        val destFile = File(context.filesDir, LOGO_FILENAME)
        if (destFile.exists()) {
            destFile.delete()
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_LOGO_PATH).apply()
    }

    fun loadLogoBitmap(logoPath: String?): Bitmap? {
        if (logoPath.isNullOrBlank()) return null
        val file = File(logoPath)
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmapDown(source: Bitmap, maxSide: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxSide && h <= maxSide) return source
        val ratio = maxSide.toFloat() / max(w, h).toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
