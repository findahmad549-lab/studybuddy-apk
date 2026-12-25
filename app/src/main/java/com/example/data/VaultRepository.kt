package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.model.VaultConfig
import com.example.model.VaultLink
import com.example.model.VaultNote
import com.example.model.VaultPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private const val PREFS_NAME = "study_hub_vault_prefs"
private const val KEY_REGISTERED = "vaultRegistered"
private const val KEY_USERNAME = "vaultUsername"
private const val KEY_SECRET_CODE = "vaultSecretCode"
private const val KEY_YOUTUBE_CODE = "vaultYoutubeCode"
private const val KEY_STUDY_WEB_URL = "vaultStudyWebUrl"
private const val KEY_LINKS = "vaultLinksJson"
private const val KEY_NOTES = "vaultNotesJson"
private const val KEY_PHOTOS = "vaultPhotosJson"

private const val MAX_IMAGE_DIMENSION_PX = 1600
private const val JPEG_COMPRESSION_QUALITY = 82

class VaultRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val photosDir: File by lazy {
        File(context.filesDir, "vault_photos").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getVaultConfig(): VaultConfig {
        val registered = runCatching { prefs.getBoolean(KEY_REGISTERED, false) }.getOrDefault(false)
        val username = runCatching { prefs.getString(KEY_USERNAME, "") }.getOrNull().orEmpty()
        val secretCode = runCatching {
            prefs.getString(KEY_SECRET_CODE, VaultConfig.DEFAULT_SECRET_CODE)
        }.getOrNull()
            .orEmpty()
            .ifBlank { VaultConfig.DEFAULT_SECRET_CODE }
        val youtubeCode = runCatching {
            prefs.getString(KEY_YOUTUBE_CODE, VaultConfig.DEFAULT_YOUTUBE_CODE)
        }.getOrNull()
            .orEmpty()
            .ifBlank { VaultConfig.DEFAULT_YOUTUBE_CODE }
        val studyWebUrl = runCatching {
            prefs.getString(KEY_STUDY_WEB_URL, VaultConfig.DEFAULT_STUDY_WEB_URL)
        }.getOrNull()
            .orEmpty()
            .ifBlank { VaultConfig.DEFAULT_STUDY_WEB_URL }
        return VaultConfig(
            registered = registered,
            username = username,
            secretCode = secretCode,
            youtubeCode = youtubeCode,
            studyWebUrl = studyWebUrl
        )
    }

    fun registerVault(
        username: String,
        secretCode: String,
        youtubeCode: String = VaultConfig.DEFAULT_YOUTUBE_CODE
    ): VaultConfig {
        val cleanUser = username.trim()
        val cleanCode = secretCode.trim().ifBlank { VaultConfig.DEFAULT_SECRET_CODE }
        val cleanYtCode = youtubeCode.trim().ifBlank { VaultConfig.DEFAULT_YOUTUBE_CODE }
        prefs.edit()
            .putBoolean(KEY_REGISTERED, true)
            .putString(KEY_USERNAME, cleanUser)
            .putString(KEY_SECRET_CODE, cleanCode)
            .putString(KEY_YOUTUBE_CODE, cleanYtCode)
            .apply()
        return getVaultConfig()
    }

    fun updateSecretCode(newCode: String): VaultConfig {
        val cleanCode = newCode.trim()
        prefs.edit()
            .putString(KEY_SECRET_CODE, cleanCode)
            .apply()
        return getVaultConfig()
    }

    fun updateYoutubeCode(newCode: String): VaultConfig {
        val cleanCode = newCode.trim()
        prefs.edit()
            .putString(KEY_YOUTUBE_CODE, cleanCode)
            .apply()
        return getVaultConfig()
    }

    fun updateStudyWebUrl(newUrl: String): VaultConfig {
        var cleanUrl = newUrl.trim()
        if (cleanUrl.isNotEmpty() &&
            !cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            cleanUrl = "https://$cleanUrl"
        }
        prefs.edit()
            .putString(
                KEY_STUDY_WEB_URL,
                cleanUrl.ifBlank { VaultConfig.DEFAULT_STUDY_WEB_URL }
            )
            .apply()
        return getVaultConfig()
    }

    fun resetRegistration(): VaultConfig {
        prefs.edit()
            .putBoolean(KEY_REGISTERED, false)
            .remove(KEY_USERNAME)
            .putString(KEY_SECRET_CODE, VaultConfig.DEFAULT_SECRET_CODE)
            .putString(KEY_YOUTUBE_CODE, VaultConfig.DEFAULT_YOUTUBE_CODE)
            .apply()
        return getVaultConfig()
    }

    fun getCustomLinks(): List<VaultLink> {
        val raw = prefs.getString(KEY_LINKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        VaultLink(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            url = obj.getString("url"),
                            subtitle = obj.optString("subtitle", ""),
                            isPinnedDefault = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomLinks(links: List<VaultLink>) {
        val arr = JSONArray()
        links.filter { !it.isPinnedDefault }.forEach { link ->
            arr.put(
                JSONObject().apply {
                    put("id", link.id)
                    put("title", link.title)
                    put("url", link.url)
                    put("subtitle", link.subtitle)
                }
            )
        }
        prefs.edit().putString(KEY_LINKS, arr.toString()).apply()
    }

    fun getNotes(): List<VaultNote> {
        val raw = prefs.getString(KEY_NOTES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        VaultNote(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            content = obj.getString("content"),
                            updatedAt = obj.getLong("updatedAt")
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun saveNotes(notes: List<VaultNote>) {
        val arr = JSONArray()
        notes.forEach { note ->
            arr.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("updatedAt", note.updatedAt)
                }
            )
        }
        prefs.edit().putString(KEY_NOTES, arr.toString()).apply()
    }

    fun getPhotos(): List<VaultPhoto> {
        val raw = prefs.getString(KEY_PHOTOS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.getString("filePath")
                    if (File(path).exists()) {
                        add(
                            VaultPhoto(
                                id = obj.getString("id"),
                                fileName = obj.getString("fileName"),
                                filePath = path,
                                width = obj.optInt("width", 0),
                                height = obj.optInt("height", 0),
                                sizeBytes = obj.optLong("sizeBytes", 0L),
                                createdAt = obj.optLong("createdAt", 0L)
                            )
                        )
                    }
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    private fun savePhotoMetadata(photos: List<VaultPhoto>) {
        val arr = JSONArray()
        photos.forEach { photo ->
            arr.put(
                JSONObject().apply {
                    put("id", photo.id)
                    put("fileName", photo.fileName)
                    put("filePath", photo.filePath)
                    put("width", photo.width)
                    put("height", photo.height)
                    put("sizeBytes", photo.sizeBytes)
                    put("createdAt", photo.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_PHOTOS, arr.toString()).apply()
    }

    suspend fun importCompressedPhoto(uri: Uri): Result<VaultPhoto> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = decodeScaledBitmap(uri)
            val scaledBitmap = scaleBitmapIfNeeded(decoded, MAX_IMAGE_DIMENSION_PX)
            if (scaledBitmap !== decoded) {
                decoded.recycle()
            }

            val id = UUID.randomUUID().toString()
            val fileName = "vault_${System.currentTimeMillis()}.jpg"
            val outFile = File(photosDir, "$id.jpg")

            FileOutputStream(outFile).use { fos ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_COMPRESSION_QUALITY, fos)
            }
            val outW = scaledBitmap.width
            val outH = scaledBitmap.height
            scaledBitmap.recycle()

            val newPhoto = VaultPhoto(
                id = id,
                fileName = fileName,
                filePath = outFile.absolutePath,
                width = outW,
                height = outH,
                sizeBytes = outFile.length(),
                createdAt = System.currentTimeMillis()
            )
            val updated = listOf(newPhoto) + getPhotos()
            savePhotoMetadata(updated)
            newPhoto
        }
    }

    suspend fun deletePhoto(photo: VaultPhoto): List<VaultPhoto> = withContext(Dispatchers.IO) {
        runCatching { File(photo.filePath).delete() }
        val remaining = getPhotos().filterNot { it.id == photo.id }
        savePhotoMetadata(remaining)
        remaining
    }

    suspend fun exportPhotoToDevice(photo: VaultPhoto): Result<String> =
        exportImageFileToDevice(photo.filePath, photo.fileName)

    suspend fun exportImageFileToDevice(
        sourcePath: String,
        fileName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists()) {
                throw IllegalStateException("Image file is no longer available.")
            }

            val mimeType = if (fileName.endsWith(".png", ignoreCase = true)) {
                "image/png"
            } else {
                "image/jpeg"
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/StudyHubExports"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val destUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create export file.")

                resolver.openOutputStream(destUri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("Could not write exported image.")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
                "Saved to Pictures/StudyHubExports"
            } else {
                val exportDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: context.filesDir
                val exportFile = File(exportDir, fileName)
                sourceFile.copyTo(exportFile, overwrite = true)
                "Exported as ${exportFile.name}"
            }
        }
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decodedViaImageDecoder = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val srcW = info.size.width
                    val srcH = info.size.height
                    val maxOrig = max(srcW, srcH)
                    if (maxOrig > MAX_IMAGE_DIMENSION_PX) {
                        val ratio = MAX_IMAGE_DIMENSION_PX.toFloat() / maxOrig.toFloat()
                        decoder.setTargetSize(
                            max(1, (srcW * ratio).roundToInt()),
                            max(1, (srcH * ratio).roundToInt())
                        )
                    }
                }
            }.onFailure { err ->
                Log.w("VaultRepository", "ImageDecoder failed for $uri, falling back", err)
            }.getOrNull()
            if (decodedViaImageDecoder != null) {
                return decodedViaImageDecoder
            }
        }

        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read selected image.")
        if (bytes.isEmpty()) {
            throw IllegalStateException("Selected image is empty.")
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) {
            throw IllegalStateException("Unsupported or invalid image format.")
        }

        var inSampleSize = 1
        val maxOrig = max(srcW, srcH)
        while (maxOrig / inSampleSize > MAX_IMAGE_DIMENSION_PX * 2) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            ?: throw IllegalStateException("Failed to decode image.")
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / max(w, h).toFloat()
        val newW = max(1, (w * ratio).roundToInt())
        val newH = max(1, (h * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
