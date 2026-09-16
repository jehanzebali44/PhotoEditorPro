package com.photo.editor.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.photo.editor.domain.repository.CreationsRepository
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CreationsRepositoryImpl(private val context: Context) : CreationsRepository {

    override fun saveImage(bitmap: Bitmap, format: Bitmap.CompressFormat, filename: String, mimeType: String, quality: Int): Uri? {
        val outputStream: OutputStream?
        var uri: Uri? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PhotoEditor")
            }
            val contentResolver = context.contentResolver
            uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            outputStream = uri?.let { contentResolver.openOutputStream(it) }
        } else {
            val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString()
            val directory = File(imagesDir, "PhotoEditor")
            if (!directory.exists()) directory.mkdirs()
            val file = File(directory, filename)
            uri = Uri.fromFile(file)
            outputStream = FileOutputStream(file)
        }

        outputStream?.use {
            bitmap.compress(format, quality, it)
        }

        return uri
    }

    override fun saveAsPdf(bitmap: Bitmap, filename: String): Uri? {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        
        val canvas = page.canvas
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdfDocument.finishPage(page)

        val outputStream: OutputStream?
        var uri: Uri? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/PhotoEditor")
            }
            val contentResolver = context.contentResolver
            uri = contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
            outputStream = uri?.let { contentResolver.openOutputStream(it) }
        } else {
            val docsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).toString()
            val directory = File(docsDir, "PhotoEditor")
            if (!directory.exists()) directory.mkdirs()
            val file = File(directory, filename)
            uri = Uri.fromFile(file)
            outputStream = FileOutputStream(file)
        }

        outputStream?.use {
            pdfDocument.writeTo(it)
        }
        pdfDocument.close()

        return uri
    }

    override fun saveAsBmp(bitmap: Bitmap, filename: String): Uri? {
        val outputStream: OutputStream?
        var uri: Uri? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/x-ms-bmp")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PhotoEditor")
            }
            val contentResolver = context.contentResolver
            uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            outputStream = uri?.let { contentResolver.openOutputStream(it) }
        } else {
            val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString()
            val directory = File(imagesDir, "PhotoEditor")
            if (!directory.exists()) directory.mkdirs()
            val file = File(directory, filename)
            uri = Uri.fromFile(file)
            outputStream = FileOutputStream(file)
        }

        outputStream?.use {
            writeBmp(bitmap, it)
        }

        return uri
    }

    private fun writeBmp(bitmap: Bitmap, outputStream: OutputStream) {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val headerSize = 54
        val imageSize = width * height * 3
        val fileSize = headerSize + imageSize

        val header = ByteBuffer.allocate(headerSize)
        header.order(ByteOrder.LITTLE_ENDIAN)
        header.put('B'.code.toByte())
        header.put('M'.code.toByte())
        header.putInt(fileSize)
        header.putInt(0)
        header.putInt(headerSize)
        header.putInt(40)
        header.putInt(width)
        header.putInt(height)
        header.putShort(1.toShort())
        header.putShort(24.toShort())
        header.putInt(0)
        header.putInt(imageSize)
        header.putInt(0)
        header.putInt(0)
        header.putInt(0)
        header.putInt(0)

        outputStream.write(header.array())

        val row = ByteArray(width * 3)
        for (y in height - 1 downTo 0) {
            for (x in 0 until width) {
                val pixel = pixels[y * width + x]
                row[x * 3] = (pixel and 0xFF).toByte()
                row[x * 3 + 1] = ((pixel shr 8) and 0xFF).toByte()
                row[x * 3 + 2] = ((pixel shr 16) and 0xFF).toByte()
            }
            outputStream.write(row)
        }
    }

    override fun saveBitmap(bitmap: Bitmap, filename: String): Uri? {
        return saveImage(bitmap, Bitmap.CompressFormat.JPEG, filename, "image/jpeg")
    }

    override fun savePng(bitmap: Bitmap, filename: String): Uri? {
        return saveImage(bitmap, Bitmap.CompressFormat.PNG, filename, "image/png")
    }

    override fun saveBitmapToCache(bitmap: Bitmap): Uri {
        val cachePath = File(context.cacheDir, "images")
        cachePath.mkdirs()
        val file = File(cachePath, "temp_image_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
        }
        return Uri.fromFile(file)
    }

    override fun getAllCreations(): List<Uri> {
        val creations = mutableListOf<Uri>()
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        } else {
            "${MediaStore.Images.Media.DATA} LIKE ?"
        }
        val selectionArgs = arrayOf("%/PhotoEditor%")
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                creations.add(Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString()))
            }
        }
        return creations
    }
}
