package com.example.ui.camera

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Loads, saves, edits, deletes, and shares full-resolution photos and videos
 * stored by Yarolis Cam Pro in MediaStore (Pictures/YarolisCamPro & Movies/YarolisCamPro).
 */
object GalleryRepository {

    suspend fun loadSavedMedia(context: Context): List<GalleryItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<GalleryItem>()
        val resolver = context.contentResolver

        // Query saved photos
        runCatching {
            val imageCols = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED
            )
            val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            } else {
                "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?"
            }
            val args = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                arrayOf("%YarolisCamPro%")
            } else {
                arrayOf("YarolisCam%")
            }
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                imageCols,
                selection,
                args,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    items.add(
                        GalleryItem(
                            id = id,
                            uri = uri,
                            displayName = cursor.getString(nameIdx) ?: "Foto",
                            mediaType = MediaType.PHOTO,
                            dateAddedSeconds = cursor.getLong(dateIdx),
                            metaSummary = "Foto HD"
                        )
                    )
                }
            }
        }

        // Query saved videos
        runCatching {
            val videoCols = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.DURATION
            )
            val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
            } else {
                "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
            }
            val args = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                arrayOf("%YarolisCamPro%")
            } else {
                arrayOf("YarolisVid%")
            }
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                videoCols,
                selection,
                args,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val durIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx) + 1_000_000_000L
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idIdx))
                    items.add(
                        GalleryItem(
                            id = id,
                            uri = uri,
                            displayName = cursor.getString(nameIdx) ?: "Video",
                            mediaType = MediaType.VIDEO,
                            dateAddedSeconds = cursor.getLong(dateIdx),
                            durationMs = cursor.getLong(durIdx),
                            metaSummary = "Video MP4"
                        )
                    )
                }
            }
        }

        items.sortedByDescending { it.dateAddedSeconds }
    }

    suspend fun savePhotoWithUri(
        context: Context,
        bitmap: Bitmap,
        displayName: String = "YarolisCam_${System.currentTimeMillis()}.jpg",
        softwareLabel: String = "Yarolis Cam Pro",
        exifComment: String? = null
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/YarolisCamPro")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 96, stream)
            } ?: return@withContext null
            runCatching {
                resolver.openFileDescriptor(uri, "rw")?.use { pfd ->
                    val exif = ExifInterface(pfd.fileDescriptor)
                    exif.setAttribute(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL.toString()
                    )
                    exif.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, bitmap.width.toString())
                    exif.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, bitmap.height.toString())
                    exif.setAttribute(ExifInterface.TAG_SOFTWARE, softwareLabel)
                    if (!exifComment.isNullOrBlank()) {
                        exif.setAttribute(ExifInterface.TAG_USER_COMMENT, exifComment)
                    }
                    val nowFormatted = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(Date())
                    exif.setAttribute(ExifInterface.TAG_DATETIME, nowFormatted)
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, nowFormatted)
                    exif.saveAttributes()
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    suspend fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val matrix = exifOrientationMatrix(orientation)
            if (matrix.isIdentity) {
                raw
            } else {
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            }
        }.getOrNull()
    }

    suspend fun readExifSummary(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val parts = mutableListOf<String>()

                exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)?.let { iso ->
                    if (iso.isNotBlank()) parts.add("ISO $iso")
                }
                exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, -1.0).takeIf { it > 0.0 }?.let { exp ->
                    val label = if (exp < 1.0) "1/${(1.0 / exp).roundToInt().coerceAtLeast(1)}s" else "${String.format(Locale.US, "%.1f", exp)}s"
                    parts.add(label)
                }
                exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, -1.0).takeIf { it > 0.0 }?.let { f ->
                    parts.add("f/${String.format(Locale.US, "%.1f", f)}")
                }
                exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, -1.0).takeIf { it > 0.0 }?.let { mm ->
                    parts.add("${mm.roundToInt()}mm")
                }

                if (parts.isEmpty()) {
                    val w = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
                    val h = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
                    if (w > 0 && h > 0) parts.add("${w}×${h}")
                }

                if (parts.isEmpty()) null else parts.joinToString(" · ")
            }
        }.getOrNull()
    }

    private fun exifOrientationMatrix(orientation: Int): Matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                setRotate(180f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                setRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                setRotate(-90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
        }
    }

    suspend fun deleteMediaItem(context: Context, item: GalleryItem): Boolean = withContext(Dispatchers.IO) {
        val uri = item.uri ?: return@withContext true
        runCatching {
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    fun buildEditorColorMatrix(adj: EditorAdjustments): ColorMatrix {
        val result = ColorMatrix()

        // Filter preset
        val f = adj.filterPreset
        if (f.sepia > 0f) {
            val a = f.sepia
            val inv = 1f - a
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        inv + 0.393f * a, 0.769f * a, 0.189f * a, 0f, 0f,
                        0.349f * a, inv + 0.686f * a, 0.168f * a, 0f, 0f,
                        0.272f * a, 0.534f * a, inv + 0.131f * a, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val combinedSat = (f.saturation * adj.saturation).coerceIn(0f, 2.2f)
        if (combinedSat != 1f) {
            val satM = ColorMatrix()
            satM.setSaturation(combinedSat)
            result.postConcat(satM)
        }
        val combinedContrast = (f.contrast * adj.contrast).coerceIn(0.5f, 1.8f)
        val combinedBrightOffset = (f.brightness - 1f + adj.brightness) * 255f * 0.65f
        val t = (1f - combinedContrast) * 127.5f + combinedBrightOffset
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    combinedContrast, 0f, 0f, 0f, t,
                    0f, combinedContrast, 0f, 0f, t,
                    0f, 0f, combinedContrast, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        if (adj.warmth != 0f) {
            val w = adj.warmth
            val r = (1f + w * 0.16f).coerceIn(0.7f, 1.35f)
            val b = (1f - w * 0.16f).coerceIn(0.7f, 1.35f)
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        r, 0f, 0f, 0f, 0f,
                        0f, 1f, 0f, 0f, 0f,
                        0f, 0f, b, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        if (adj.appliedEraseTarget != null) {
            val c = 1.04f
            val pt = (1f - c) * 127.5f + 5f
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, pt,
                        0f, c, 0f, 0f, pt,
                        0f, 0f, c, 0f, pt,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        return result
    }

    fun renderEditedBitmap(source: Bitmap, adj: EditorAdjustments): Bitmap {
        val colorMatrix = buildEditorColorMatrix(adj)
        val matrix = Matrix().apply {
            if (adj.isMirrored) {
                postScale(-1f, 1f, source.width / 2f, source.height / 2f)
            }
            if (adj.rotationDegrees % 360f != 0f) {
                postRotate(adj.rotationDegrees, source.width / 2f, source.height / 2f)
            }
        }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        val output = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(rotated, 0f, 0f, paint)
        return output
    }

    fun shareMedia(context: Context, item: GalleryItem) {
        val uri = item.uri ?: return
        val mime = if (item.mediaType == MediaType.VIDEO) "video/mp4" else "image/jpeg"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Compartir"))
        }
    }
}
