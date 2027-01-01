package com.app.melodic.player.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.app.melodic.player.model.Track
import java.io.File
import java.io.FileOutputStream

object ShareCardGenerator {

    fun generateAndShare(
        context: Context,
        track: Track,
        accentColorInt: Int,
        portrait: Boolean = false
    ) {
        val width = 1080
        val height = if (portrait) 1920 else 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Obsidian gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF070708.toInt(), blendColor(0xFF10131C.toInt(), accentColorInt, 0.25f), 0xFF070708.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Glowing decorative orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentColorInt and 0x00FFFFFF) or 0x38000000
        }
        canvas.drawCircle(width * 0.8f, height * 0.22f, if (portrait) 360f else 260f, orbPaint)

        // Outer glass card
        val pad = 72f
        val cardTop = if (portrait) 360f else 130f
        val cardBottom = if (portrait) 1540f else 950f
        val cardRect = RectF(pad, cardTop, width - pad, cardBottom)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC12151D.toInt()
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = (accentColorInt and 0x00FFFFFF) or 0x80000000.toInt()
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)
        canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

        // Brand tag
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColorInt
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("MELODIC", pad + 64f, cardTop + 96f, brandPaint)

        // Stylized vinyl disc graphic
        val centerX = width / 2f
        val centerY = if (portrait) cardTop + 470f else cardTop + 320f
        val radius = if (portrait) 250f else 185f
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0B0F.toInt() }
        canvas.drawCircle(centerX, centerY, radius, discPaint)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = 0x33FFFFFF
        }
        canvas.drawCircle(centerX, centerY, radius * 0.82f, ringPaint)
        canvas.drawCircle(centerX, centerY, radius * 0.64f, ringPaint)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorInt }
        canvas.drawCircle(centerX, centerY, radius * 0.30f, labelPaint)
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF070708.toInt() }
        canvas.drawCircle(centerX, centerY, 22f, holePaint)

        // Track metadata
        val titleY = if (portrait) cardTop + 860f else cardTop + 610f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5F7FA.toInt()
            textSize = if (portrait) 66f else 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(track.title.take(26), centerX, titleY, titlePaint)

        val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA0A7B5.toInt()
            textSize = if (portrait) 44f else 38f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(track.artist.take(32), centerX, titleY + 68f, artistPaint)

        if (track.album.isNotBlank()) {
            val albumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF6B7280.toInt()
                textSize = 30f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(track.album.take(38), centerX, titleY + 124f, albumPaint)
        }

        // Save to cacheDir/share_cards
        val outDir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(outDir, "melodic_share_${if (portrait) "story" else "square"}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Listening to ${track.title} — ${track.artist} on Melodic")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share track card"))
    }

    private fun blendColor(base: Int, tint: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (((base shr 16) and 0xFF) * inv + ((tint shr 16) and 0xFF) * ratio).toInt()
        val g = (((base shr 8) and 0xFF) * inv + ((tint shr 8) and 0xFF) * ratio).toInt()
        val b = ((base and 0xFF) * inv + (tint and 0xFF) * ratio).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
