package com.example.msa7.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "ImportedAssetStore"

/**
 * Persistent disk-backed store for user-imported PNG/JPG/WebP character and background assets.
 * Copies SAF stream bytes into app-private filesDir/imported_assets/ preserving PNG transparency,
 * stores key -> filePath in SharedPreferences, and reloads them automatically on app startup.
 */
object ImportedAssetStore {
    private const val PREF_NAME = "msa7_imported_assets"
    private const val DIR_NAME = "imported_assets"

    fun assetDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    suspend fun saveFromUri(
        context: Context,
        key: String,
        uri: Uri,
        isBackground: Boolean,
        maxDimension: Int = 1440
    ): Pair<String, Bitmap>? = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > maxDimension) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext null

            val dest = File(assetDir(context), "${if (isBackground) "bg" else "ch"}_${key}.png")
            FileOutputStream(dest).use { out ->
                // Preserve alpha channel for imported character cutouts & transparent overlays
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("${if (isBackground) "bg" else "ch"}:$key", dest.absolutePath)
                .apply()

            dest.absolutePath to bmp
        }.onFailure {
            Log.e(TAG, "Failed to persist imported image for $key", it)
        }.getOrNull()
    }

    suspend fun loadAll(context: Context): Pair<Map<String, Bitmap>, Map<String, Bitmap>> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val bgs = mutableMapOf<String, Bitmap>()
        val chars = mutableMapOf<String, Bitmap>()
        prefs.all.forEach { (prefKey, rawPath) ->
            val path = rawPath as? String ?: return@forEach
            val file = File(path)
            if (!file.exists()) return@forEach
            val bmp = runCatching {
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                )
            }.getOrNull() ?: return@forEach
            if (prefKey.startsWith("bg:")) {
                bgs[prefKey.removePrefix("bg:")] = bmp
            } else if (prefKey.startsWith("ch:")) {
                chars[prefKey.removePrefix("ch:")] = bmp
            }
        }
        bgs to chars
    }

    fun deleteAsset(context: Context, key: String, isBackground: Boolean) {
        val prefKey = "${if (isBackground) "bg" else "ch"}:$key"
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.getString(prefKey, null)?.let { path ->
            runCatching { File(path).delete() }
        }
        prefs.edit().remove(prefKey).apply()
    }

    fun totalSizeBytes(context: Context): Long {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
