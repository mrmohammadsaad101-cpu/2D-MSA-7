package com.example.msa7.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.msa7.core.ActionCategory
import com.example.msa7.core.ActionMotionKind
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BodyType
import com.example.msa7.core.ExpressionCategory
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.FacialHairStyle
import com.example.msa7.core.HairStyle
import com.example.msa7.core.JsonCodec
import com.example.msa7.core.StudioStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.util.UUID

sealed class MultiFormatImportResult {
    data class BackgroundImage(val asset: BackgroundAsset, val bitmap: Bitmap, val formatLabel: String) : MultiFormatImportResult()
    data class CharacterImage(val characterId: String, val name: String, val bitmap: Bitmap, val formatLabel: String) : MultiFormatImportResult()
    data class AudioFile(val uri: Uri, val displayName: String, val formatLabel: String) : MultiFormatImportResult()
    data class ExpressionJson(val preset: FacialExpressionPreset) : MultiFormatImportResult()
    data class ActionJson(val preset: ActionPreset) : MultiFormatImportResult()
    data class CharacterJson(val character: com.example.msa7.core.CharacterModel) : MultiFormatImportResult()
    data class ProjectArchiveJson(val rawJson: String, val fileName: String) : MultiFormatImportResult()
    data class ScriptText(val text: String, val fileName: String) : MultiFormatImportResult()
    data class Unsupported(val reason: String) : MultiFormatImportResult()
}

/**
 * Multi-format offline asset importer supporting PNG, JPG/JPEG, WebP, BMP, GIF,
 * SVG vector rasterization, JSON presets/characters/archives, TXT/Fountain scripts,
 * and multi-format audio (WAV/MP3/M4A/OGG/AAC/FLAC/OPUS/3GP).
 */
object MultiFormatAssetImporter {

    val SUPPORTED_MIME_TYPES = arrayOf(
        "image/*",
        "image/svg+xml",
        "application/json",
        "text/plain",
        "audio/*",
        "*/*"
    )

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        asCharacterCutout: Boolean = false,
        targetCharacterId: String? = null
    ): MultiFormatImportResult = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()

        // 1. Audio files
        if (mime.startsWith("audio/") || ext in setOf("wav", "mp3", "m4a", "ogg", "aac", "flac", "opus", "3gp", "amr")) {
            return@withContext MultiFormatImportResult.AudioFile(
                uri = uri,
                displayName = displayName.substringBeforeLast('.').ifBlank { "Imported Audio" },
                formatLabel = ext.uppercase().ifBlank { "AUDIO" }
            )
        }

        // 2. JSON files (Expression, Action, Character, or Project Archive)
        if (mime == "application/json" || ext == "json") {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull().orEmpty()
            if (raw.isBlank()) return@withContext MultiFormatImportResult.Unsupported("Empty JSON file")
            return@withContext parseJsonAsset(raw, displayName)
        }

        // 3. TXT / Fountain Screenplay
        if (mime == "text/plain" || ext in setOf("txt", "fountain", "md", "script")) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull().orEmpty()
            if (text.isBlank()) return@withContext MultiFormatImportResult.Unsupported("Empty script file")
            return@withContext MultiFormatImportResult.ScriptText(text, displayName)
        }

        // 4. SVG Vector -> ARGB_8888 Bitmap rasterizer
        if (mime.contains("svg") || ext == "svg") {
            val svgText = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull().orEmpty()
            val bmp = rasterizeSvg(svgText, 1024, 1024)
                ?: return@withContext MultiFormatImportResult.Unsupported("Could not parse SVG shapes")
            return@withContext persistBitmapResult(context, bmp, displayName, "SVG", asCharacterCutout, targetCharacterId)
        }

        // 5. Raster Images (PNG, JPG, JPEG, WebP, BMP, GIF)
        if (mime.startsWith("image/") || ext in setOf("png", "jpg", "jpeg", "webp", "bmp", "gif")) {
            val bmp = decodeRasterBitmap(context, uri, maxDimension = 1440)
                ?: return@withContext MultiFormatImportResult.Unsupported("Could not decode image ($ext)")
            val label = ext.uppercase().ifBlank { mime.substringAfter('/').uppercase().ifBlank { "IMG" } }
            return@withContext persistBitmapResult(context, bmp, displayName, label, asCharacterCutout, targetCharacterId)
        }

        MultiFormatImportResult.Unsupported(
            "Unsupported format (${displayName.ifBlank { mime.ifBlank { "unknown" } }}). Try PNG, JPG, WebP, BMP, GIF, SVG, JSON, WAV, MP3, M4A, OGG, FLAC, or TXT."
        )
    }

    private fun persistBitmapResult(
        context: Context,
        bmp: Bitmap,
        displayName: String,
        formatLabel: String,
        asCharacterCutout: Boolean,
        targetCharacterId: String?
    ): MultiFormatImportResult {
        val cleanName = displayName.substringBeforeLast('.').ifBlank { "Imported Asset" }.take(32)
        val key = if (asCharacterCutout && !targetCharacterId.isNullOrBlank()) {
            targetCharacterId
        } else {
            "${if (asCharacterCutout) "ch" else "bg"}_imp_${System.currentTimeMillis() % 1000000}"
        }
        val dest = File(ImportedAssetStore.assetDir(context), "${if (asCharacterCutout) "ch" else "bg"}_${key}.png")
        FileOutputStream(dest).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        context.getSharedPreferences("msa7_imported_assets", Context.MODE_PRIVATE)
            .edit()
            .putString("${if (asCharacterCutout) "ch" else "bg"}:$key", dest.absolutePath)
            .apply()

        return if (asCharacterCutout) {
            MultiFormatImportResult.CharacterImage(key, cleanName, bmp, formatLabel)
        } else {
            MultiFormatImportResult.BackgroundImage(
                asset = BackgroundAsset(
                    id = key,
                    name = "$cleanName ($formatLabel)",
                    importedUri = dest.toURI().toString(),
                    category = "Imported"
                ),
                bitmap = bmp,
                formatLabel = formatLabel
            )
        }
    }

    private fun decodeRasterBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        // Use ImageDecoder on API 28+ for crisp WebP/GIF/BMP/PNG/JPEG decoding with ARGB_8888 alpha
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val maxSide = maxOf(w, h)
                    if (maxSide > maxDimension) {
                        val scale = maxDimension.toFloat() / maxSide
                        decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded.copy(Bitmap.Config.ARGB_8888, false) ?: decoded
        }

        return runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > maxDimension) sample *= 2
            BitmapFactory.decodeByteArray(
                rawBytes, 0, rawBytes.size,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        }.getOrNull()
    }

    private fun parseJsonAsset(raw: String, fileName: String): MultiFormatImportResult = runCatching {
        val o = JSONObject(raw)
        val type = o.optString("type").lowercase()
        when {
            o.has("scenes") || o.has("project") || type == "project" || type == "archive" ->
                MultiFormatImportResult.ProjectArchiveJson(raw, fileName)

            type == "expression" || (o.has("params") && o.optJSONObject("params")?.has("ms") == true) || o.has("mouthShape") -> {
                val params = when {
                    o.has("params") -> JsonCodec.expressionParamsFromJson(o.getJSONObject("params").toString())
                    else -> JsonCodec.expressionParamsFromJson(raw)
                }
                val cat = runCatching { ExpressionCategory.valueOf(o.optString("category", "EXTRA")) }.getOrDefault(ExpressionCategory.EXTRA)
                MultiFormatImportResult.ExpressionJson(
                    FacialExpressionPreset(
                        id = "exp_imp_${UUID.randomUUID().toString().take(8)}",
                        name = o.optString("name", fileName.substringBeforeLast('.')).ifBlank { "Imported Expression" },
                        category = cat,
                        params = params,
                        isCustom = true
                    )
                )
            }

            type == "action" || o.has("motionKind") || o.has("basePose") -> {
                val cat = runCatching { ActionCategory.valueOf(o.optString("category", "GESTURES")) }.getOrDefault(ActionCategory.GESTURES)
                val kind = runCatching { ActionMotionKind.valueOf(o.optString("motionKind", "CUSTOM_KEYFRAME")) }.getOrDefault(ActionMotionKind.CUSTOM_KEYFRAME)
                val basePose = o.optJSONObject("basePose")?.let { JsonCodec.bonePoseFromJson(it.toString()) } ?: com.example.msa7.core.BonePose()
                val targetPose = o.optJSONObject("targetPose")?.let { JsonCodec.bonePoseFromJson(it.toString()) } ?: basePose
                MultiFormatImportResult.ActionJson(
                    ActionPreset(
                        id = "act_imp_${UUID.randomUUID().toString().take(8)}",
                        name = o.optString("name", fileName.substringBeforeLast('.')).ifBlank { "Imported Action" },
                        category = cat,
                        motionKind = kind,
                        defaultDurationMs = o.optLong("durationMs", 1400L).coerceIn(300L, 12000L),
                        speed = o.optDouble("speed", 1.0).toFloat(),
                        intensity = o.optDouble("intensity", 1.0).toFloat(),
                        looping = o.optBoolean("looping", true),
                        suggestedExpressionId = o.optString("expressionId", "exp_happy"),
                        basePose = basePose,
                        targetPose = targetPose,
                        isCustom = true
                    )
                )
            }

            type == "character" || o.has("skinColorHex") || o.has("hairStyle") -> {
                val charModel = com.example.msa7.core.CharacterModel(
                    id = "char_imp_${UUID.randomUUID().toString().take(8)}",
                    name = o.optString("name", fileName.substringBeforeLast('.')).ifBlank { "Imported Character" },
                    description = o.optString("description", "Imported from $fileName"),
                    style = runCatching { StudioStyle.valueOf(o.optString("style", "CARTOON_2D")) }.getOrDefault(StudioStyle.CARTOON_2D),
                    bodyType = runCatching { BodyType.valueOf(o.optString("bodyType", "CLASSIC")) }.getOrDefault(BodyType.CLASSIC),
                    skinColorHex = o.optLong("skinColorHex", 0xFFE8B896),
                    hairColorHex = o.optLong("hairColorHex", 0xFF1F1D24),
                    shirtColorHex = o.optLong("shirtColorHex", 0xFF2563EB),
                    pantsColorHex = o.optLong("pantsColorHex", 0xFF1E293B),
                    shoesColorHex = o.optLong("shoesColorHex", 0xFF472D20),
                    eyeColorHex = o.optLong("eyeColorHex", 0xFF2A1D17),
                    hairStyle = runCatching { HairStyle.valueOf(o.optString("hairStyle", "SHORT")) }.getOrDefault(HairStyle.SHORT),
                    facialHair = runCatching { FacialHairStyle.valueOf(o.optString("facialHair", "NONE")) }.getOrDefault(FacialHairStyle.NONE),
                    hasGlasses = o.optBoolean("hasGlasses", false),
                    folder = "Imported"
                )
                MultiFormatImportResult.CharacterJson(charModel)
            }

            else -> MultiFormatImportResult.Unsupported("Unrecognized JSON schema. Expected character, expression, action, or project archive.")
        }
    }.getOrElse {
        MultiFormatImportResult.Unsupported("Invalid JSON syntax: ${it.localizedMessage}")
    }

    /**
     * Lightweight offline SVG vector rasterizer supporting viewBox, rect, circle,
     * ellipse, line, polyline, polygon, and basic path (M/L/H/V/Q/C/Z) shapes.
     */
    fun rasterizeSvg(svgText: String, targetW: Int, targetH: Int): Bitmap? = runCatching {
        if (!svgText.contains("<svg", ignoreCase = true)) return null
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(StringReader(svgText)) }

        var vbW = 512f
        var vbH = 512f
        var vbMinX = 0f
        var vbMinY = 0f
        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        var event = parser.eventType
        var scaleApplied = false
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val tag = parser.name.lowercase()
                if (tag == "svg" && !scaleApplied) {
                    val vb = parser.getAttributeValue(null, "viewBox")
                    if (!vb.isNullOrBlank()) {
                        val nums = vb.trim().split(Regex("[\\s,]+")).mapNotNull { it.toFloatOrNull() }
                        if (nums.size == 4 && nums[2] > 0f && nums[3] > 0f) {
                            vbMinX = nums[0]; vbMinY = nums[1]; vbW = nums[2]; vbH = nums[3]
                        }
                    } else {
                        vbW = parseSvgLength(parser.getAttributeValue(null, "width")) ?: 512f
                        vbH = parseSvgLength(parser.getAttributeValue(null, "height")) ?: 512f
                    }
                    val s = minOf(targetW / vbW, targetH / vbH)
                    val dx = (targetW - vbW * s) / 2f - vbMinX * s
                    val dy = (targetH - vbH * s) / 2f - vbMinY * s
                    canvas.translate(dx, dy)
                    canvas.scale(s, s)
                    scaleApplied = true
                } else {
                    val fillCol = parseSvgColor(parser.getAttributeValue(null, "fill"), default = Color.BLACK)
                    val strokeCol = parseSvgColor(parser.getAttributeValue(null, "stroke"), default = null)
                    val sw = parser.getAttributeValue(null, "stroke-width")?.toFloatOrNull() ?: 2f
                    when (tag) {
                        "rect" -> {
                            val x = parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: 0f
                            val y = parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: 0f
                            val w = parser.getAttributeValue(null, "width")?.toFloatOrNull() ?: 0f
                            val h = parser.getAttributeValue(null, "height")?.toFloatOrNull() ?: 0f
                            val rx = parser.getAttributeValue(null, "rx")?.toFloatOrNull() ?: 0f
                            val r = RectF(x, y, x + w, y + h)
                            if (fillCol != null) { fillPaint.color = fillCol; canvas.drawRoundRect(r, rx, rx, fillPaint) }
                            if (strokeCol != null) { strokePaint.color = strokeCol; strokePaint.strokeWidth = sw; canvas.drawRoundRect(r, rx, rx, strokePaint) }
                        }
                        "circle" -> {
                            val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 0f
                            val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 0f
                            val cr = parser.getAttributeValue(null, "r")?.toFloatOrNull() ?: 0f
                            if (fillCol != null) { fillPaint.color = fillCol; canvas.drawCircle(cx, cy, cr, fillPaint) }
                            if (strokeCol != null) { strokePaint.color = strokeCol; strokePaint.strokeWidth = sw; canvas.drawCircle(cx, cy, cr, strokePaint) }
                        }
                        "ellipse" -> {
                            val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 0f
                            val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 0f
                            val rx = parser.getAttributeValue(null, "rx")?.toFloatOrNull() ?: 0f
                            val ry = parser.getAttributeValue(null, "ry")?.toFloatOrNull() ?: 0f
                            val r = RectF(cx - rx, cy - ry, cx + rx, cy + ry)
                            if (fillCol != null) { fillPaint.color = fillCol; canvas.drawOval(r, fillPaint) }
                            if (strokeCol != null) { strokePaint.color = strokeCol; strokePaint.strokeWidth = sw; canvas.drawOval(r, strokePaint) }
                        }
                        "line" -> {
                            val x1 = parser.getAttributeValue(null, "x1")?.toFloatOrNull() ?: 0f
                            val y1 = parser.getAttributeValue(null, "y1")?.toFloatOrNull() ?: 0f
                            val x2 = parser.getAttributeValue(null, "x2")?.toFloatOrNull() ?: 0f
                            val y2 = parser.getAttributeValue(null, "y2")?.toFloatOrNull() ?: 0f
                            strokePaint.color = strokeCol ?: Color.BLACK; strokePaint.strokeWidth = sw
                            canvas.drawLine(x1, y1, x2, y2, strokePaint)
                        }
                        "polygon", "polyline" -> {
                            val pts = parser.getAttributeValue(null, "points").orEmpty()
                                .trim().split(Regex("[\\s,]+")).mapNotNull { it.toFloatOrNull() }
                            if (pts.size >= 4) {
                                val p = Path().apply {
                                    moveTo(pts[0], pts[1])
                                    var i = 2
                                    while (i + 1 < pts.size) { lineTo(pts[i], pts[i + 1]); i += 2 }
                                    if (tag == "polygon") close()
                                }
                                if (fillCol != null && tag == "polygon") { fillPaint.color = fillCol; canvas.drawPath(p, fillPaint) }
                                if (strokeCol != null) { strokePaint.color = strokeCol; strokePaint.strokeWidth = sw; canvas.drawPath(p, strokePaint) }
                            }
                        }
                        "path" -> {
                            val d = parser.getAttributeValue(null, "d").orEmpty()
                            val p = parseSimpleSvgPath(d)
                            if (fillCol != null) { fillPaint.color = fillCol; canvas.drawPath(p, fillPaint) }
                            if (strokeCol != null) { strokePaint.color = strokeCol; strokePaint.strokeWidth = sw; canvas.drawPath(p, strokePaint) }
                        }
                    }
                }
            }
            event = parser.next()
        }
        bmp
    }.getOrNull()

    private fun parseSimpleSvgPath(d: String): Path {
        val path = Path()
        val tokens = Regex("[MmLlHhVvQqCcZz]|-?\\d*\\.?\\d+").findAll(d).map { it.value }.toList()
        var i = 0; var cmd = 'M'; var cx = 0f; var cy = 0f
        fun nextF(): Float? = tokens.getOrNull(i)?.toFloatOrNull()?.also { i++ }
        while (i < tokens.size) {
            val tk = tokens[i]
            if (tk.length == 1 && tk[0].isLetter()) { cmd = tk[0]; i++ }
            when (cmd) {
                'M' -> { val x = nextF() ?: break; val y = nextF() ?: break; path.moveTo(x, y); cx = x; cy = y; cmd = 'L' }
                'm' -> { val x = nextF() ?: break; val y = nextF() ?: break; cx += x; cy += y; path.moveTo(cx, cy); cmd = 'l' }
                'L' -> { val x = nextF() ?: break; val y = nextF() ?: break; path.lineTo(x, y); cx = x; cy = y }
                'l' -> { val x = nextF() ?: break; val y = nextF() ?: break; cx += x; cy += y; path.lineTo(cx, cy) }
                'H' -> { val x = nextF() ?: break; path.lineTo(x, cy); cx = x }
                'h' -> { val x = nextF() ?: break; cx += x; path.lineTo(cx, cy) }
                'V' -> { val y = nextF() ?: break; path.lineTo(cx, y); cy = y }
                'v' -> { val y = nextF() ?: break; cy += y; path.lineTo(cx, cy) }
                'Q' -> { val x1 = nextF() ?: break; val y1 = nextF() ?: break; val x = nextF() ?: break; val y = nextF() ?: break; path.quadTo(x1, y1, x, y); cx = x; cy = y }
                'q' -> { val x1 = nextF() ?: break; val y1 = nextF() ?: break; val x = nextF() ?: break; val y = nextF() ?: break; path.quadTo(cx + x1, cy + y1, cx + x, cy + y); cx += x; cy += y }
                'C' -> { val x1 = nextF() ?: break; val y1 = nextF() ?: break; val x2 = nextF() ?: break; val y2 = nextF() ?: break; val x = nextF() ?: break; val y = nextF() ?: break; path.cubicTo(x1, y1, x2, y2, x, y); cx = x; cy = y }
                'Z', 'z' -> path.close()
                else -> i++
            }
        }
        return path
    }

    private fun parseSvgLength(raw: String?): Float? =
        raw?.replace(Regex("[a-zA-Z%]"), "")?.trim()?.toFloatOrNull()

    private fun parseSvgColor(raw: String?, default: Int?): Int? {
        if (raw.isNullOrBlank()) return default
        val c = raw.trim().lowercase()
        if (c == "none" || c == "transparent") return null
        return runCatching {
            when {
                c.startsWith("#") && c.length == 4 -> {
                    val r = c[1]; val g = c[2]; val b = c[3]
                    Color.parseColor("#$r$r$g$g$b$b")
                }
                else -> Color.parseColor(c)
            }
        }.getOrDefault(default)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx).orEmpty()
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/').orEmpty()
    }
}
