package com.padel.management.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.LruCache
import android.view.View
import android.widget.ImageView
import androidx.core.graphics.createBitmap
import androidx.core.view.isVisible
import java.io.ByteArrayOutputStream
import java.net.URL
import java.util.concurrent.Executors
import kotlin.math.max

/**
 * Photos for categories and equipment. Firebase Storage needs a paid plan, so a
 * picked photo is shrunk to a small JPEG and saved as text ("data:image/jpeg;base64,...")
 * in the document's imageUrl field. Web links saved earlier still display.
 */
object Photos {

    private const val DATA_PREFIX = "data:image/jpeg;base64,"
    private const val MAX_SIDE_PX = 480
    /** Lists download every photo, so keep each one small (a Firestore document allows 1 MiB). */
    private const val MAX_BYTES = 60 * 1024

    private val background = Executors.newFixedThreadPool(3)
    private val mainThread = Handler(Looper.getMainLooper())
    private val cache = LruCache<String, Bitmap>(40)

    /** Converts a picked photo off the main thread. [onResult] gets null if it can't be read. */
    fun encode(context: Context, uri: Uri, onResult: (String?) -> Unit) {
        val appContext = context.applicationContext
        background.execute {
            val encoded = runCatching { encodeNow(appContext, uri) }.getOrNull()
            mainThread.post { onResult(encoded) }
        }
    }

    /** Shows [imageUrl] in [view], or [placeholder] when there is no photo or it can't be loaded. */
    fun show(imageUrl: String, view: ImageView, placeholder: View) {
        // List rows are reused: the tag tells a late result that the row now shows another photo.
        view.tag = imageUrl
        val cached = if (imageUrl.isBlank()) null else cache.get(imageUrl)
        display(cached, view, placeholder)
        if (imageUrl.isBlank() || cached != null) return
        background.execute {
            val bitmap = runCatching { decodeNow(imageUrl) }.getOrNull() ?: return@execute
            cache.put(imageUrl, bitmap)
            mainThread.post { if (view.tag == imageUrl) display(bitmap, view, placeholder) }
        }
    }

    private fun display(bitmap: Bitmap?, view: ImageView, placeholder: View) {
        view.setImageBitmap(bitmap)
        view.isVisible = bitmap != null
        placeholder.isVisible = bitmap == null
    }

    private fun decodeNow(imageUrl: String): Bitmap? {
        val bytes = if (imageUrl.startsWith("data:")) {
            Base64.decode(imageUrl.substringAfter(","), Base64.DEFAULT)
        } else {
            val connection = URL(imageUrl).openConnection().apply {
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            connection.getInputStream().use { it.readBytes() }
        }
        return decodeSampled(bytes)
    }

    private fun encodeNow(context: Context, uri: Uri): String? {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val photo = decodeSampled(bytes) ?: return null
        val small = shrinkAndRotate(photo, rotationOf(bytes))

        var quality = 85
        var jpeg = small.toJpeg(quality)
        while (jpeg.size > MAX_BYTES && quality > 25) {
            quality -= 15
            jpeg = small.toJpeg(quality)
        }
        return DATA_PREFIX + Base64.encodeToString(jpeg, Base64.NO_WRAP)
    }

    /** Reads a photo at reduced size, so a large camera picture can't run out of memory. */
    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        var sample = 1
        while (max(options.outWidth, options.outHeight) / (sample * 2) >= MAX_SIDE_PX) sample *= 2
        options.inJustDecodeBounds = false
        options.inSampleSize = sample
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun shrinkAndRotate(photo: Bitmap, degrees: Float): Bitmap {
        val scale = (MAX_SIDE_PX.toFloat() / max(photo.width, photo.height)).coerceAtMost(1f)
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(degrees)
        }
        val turned = Bitmap.createBitmap(photo, 0, 0, photo.width, photo.height, matrix, true)
        // JPEG has no transparency; without a white background, transparent PNGs turn black.
        return createBitmap(turned.width, turned.height).also {
            Canvas(it).apply {
                drawColor(Color.WHITE)
                drawBitmap(turned, 0f, 0f, null)
            }
        }
    }

    /** Cameras often save photos sideways and record the rotation separately. */
    private fun rotationOf(bytes: ByteArray): Float = runCatching {
        when (
            ExifInterface(bytes.inputStream())
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)

    private fun Bitmap.toJpeg(quality: Int): ByteArray =
        ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
}
