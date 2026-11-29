package br.divisorcontas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import br.divisorcontas.core.LeitorQr
import java.io.File

// Arquivo onde a câmera do sistema grava a foto do QR (ver res/xml/fotos.xml)
fun uriDaFoto(context: Context): Uri {
    val pasta = File(context.cacheDir, "fotos").apply { mkdirs() }
    return FileProvider.getUriForFile(context, "br.divisorcontas.fotos", File(pasta, "qr.jpg"))
}

// Tenta em alguns tamanhos, como o nova_compra.erb: foto grande demais costuma atrapalhar a leitura
fun lerQrDaFoto(context: Context, uri: Uri): String? {
    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
    if (limites.outWidth <= 0) return null

    // Reduz já na leitura, para não estourar a memória com fotos de 50 MP
    var amostra = 1
    while (maxOf(limites.outWidth, limites.outHeight) / (amostra * 2) >= 1600) amostra *= 2
    val opcoes = BitmapFactory.Options().apply { inSampleSize = amostra }
    val foto = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opcoes) } ?: return null

    try {
        for (tamanho in listOf(1600, 1000, 600)) {
            val escala = minOf(1f, tamanho.toFloat() / maxOf(foto.width, foto.height))
            val reduzida = if (escala < 1f) {
                Bitmap.createScaledBitmap(foto, (foto.width * escala).toInt(), (foto.height * escala).toInt(), true)
            } else foto
            val pixels = IntArray(reduzida.width * reduzida.height)
            reduzida.getPixels(pixels, 0, reduzida.width, 0, 0, reduzida.width, reduzida.height)
            if (reduzida !== foto) reduzida.recycle()
            LeitorQr.ler(pixels, reduzida.width, reduzida.height)?.let { return it }
        }
        return null
    } finally {
        foto.recycle()
    }
}
