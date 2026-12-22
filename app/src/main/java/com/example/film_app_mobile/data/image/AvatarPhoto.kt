package com.example.film_app_mobile.data.image

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.AvatarCrop
import com.example.film_app_mobile.data.error.RequestFailure
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val MAX_AVATAR_BYTES = 65_536

internal suspend fun readPhoto(resolver: ContentResolver, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
    try {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inSampleSize = 1
        }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth > 0 && options.outHeight > 0)
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2048) {
            options.inSampleSize *= 2
        }
        options.inJustDecodeBounds = false
        val exif = resolver.openInputStream(uri)?.use { ExifInterface(it) }
        val source = requireNotNull(resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        })
        val transform = Matrix().apply {
            if (exif?.isFlipped == true) postScale(-1f, 1f)
            postRotate(exif?.rotationDegrees?.toFloat() ?: 0f)
        }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, transform, true)
    } catch (error: Exception) {
        throw RequestFailure(R.string.avatar_invalid, error)
    }
}

internal suspend fun encodeAvatar(photo: Bitmap, crop: AvatarCrop): ByteArray =
    withContext(Dispatchers.Default) {
        val frame = crop.frame(photo.width, photo.height)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val output = ByteArrayOutputStream()
        for (side in listOf(320, 256, 192)) {
            val square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(square)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(photo, frame, RectF(0f, 0f, side.toFloat(), side.toFloat()), paint)
                for (quality in 94 downTo 46 step 8) {
                    output.reset()
                    if (square.compress(Bitmap.CompressFormat.JPEG, quality, output) &&
                        output.size() in 1..MAX_AVATAR_BYTES
                    ) return@withContext output.toByteArray()
                }
            } finally {
                square.recycle()
            }
        }
        throw RequestFailure(R.string.avatar_too_large)
    }
