package com.avyrenza.mobile.ui.ordens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

/** Utilitários do recurso de câmera: arquivo temporário e compressão antes do envio. */
object FotoUtil {

    /** Cria um arquivo no cache e devolve a Uri compartilhável com o app de câmera. */
    fun novaUriTemporaria(context: Context): Uri {
        val pasta = File(context.cacheDir, "fotos").apply { mkdirs() }
        val arquivo = File.createTempFile("os_", ".jpg", pasta)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
    }

    /**
     * Lê a imagem, corrige a rotação (EXIF), reduz para no máximo 1280 px e
     * comprime em JPEG 80% — fotos de celular têm vários MB e a API limita a 5 MB.
     */
    fun prepararBase64(context: Context, uri: Uri, ladoMaximo: Int = 1280): String {
        val resolver = context.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, limites) }
        var amostra = 1
        while (limites.outWidth / (amostra * 2) >= ladoMaximo || limites.outHeight / (amostra * 2) >= ladoMaximo) amostra *= 2

        var bmp = resolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = amostra })
        } ?: error("Imagem inválida")

        val rotacao = resolver.openInputStream(uri).use { input ->
            when (input?.let { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }
        val escala = minOf(1f, ladoMaximo.toFloat() / maxOf(bmp.width, bmp.height))
        if (rotacao != 0f || escala < 1f) {
            val m = Matrix().apply { postRotate(rotacao); postScale(escala, escala) }
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        val saida = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, saida)
        return Base64.encodeToString(saida.toByteArray(), Base64.NO_WRAP)
    }
}
