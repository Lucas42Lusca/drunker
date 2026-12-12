package com.example.drunker.device

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

/** Ferramentas de fotografia: criar o ficheiro para a câmara e preparar a foto para envio. */
class PhotoTools(private val context: Context) {

    /** Cria um ficheiro vazio em cache/fotos e devolve o seu endereço content:// seguro. */
    fun newCameraUri(): Uri {
        val folder = File(context.cacheDir, "fotos").apply { mkdirs() }
        val file = File(folder, "foto_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /**
     * Lê a foto (da câmara ou da galeria), endireita-a, reduz para no máximo [spec].maxSize
     * píxeis e comprime em JPEG. Devolve os bytes, ou null se não conseguir ler.
     * Demora: chamar em Dispatchers.IO.
     */
    fun prepareForUpload(uri: Uri, spec: UploadSpec): ByteArray? {
        val resolver = context.contentResolver

        // 1) Só ler as dimensões (sem carregar a imagem inteira para a memória).
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri) ?: return null
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }   // devolve null de propósito
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // 2) Escolher um "salto" (1, 2, 4, 8...) para carregar já reduzida.
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= spec.maxSize ||
            bounds.outHeight / (sample * 2) >= spec.maxSize
        ) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null

        // 3) A câmara grava a rotação no EXIF; ao recomprimir perdíamos isso. Rodamos à mão.
        val rotation = resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
        val upright = if (rotation == 0) bitmap else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        // 4) Comprimir para JPEG.
        val output = ByteArrayOutputStream()
        upright.compress(Bitmap.CompressFormat.JPEG, spec.quality, output)
        return output.toByteArray()
    }
}