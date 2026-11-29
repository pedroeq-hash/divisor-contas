package br.divisorcontas.core

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer

// Acha o QR numa foto (pixels ARGB). O :app reduz a foto e chama em alguns tamanhos.
object LeitorQr {
    private val DICAS = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.ALSO_INVERTED to true,
    )

    fun ler(pixels: IntArray, largura: Int, altura: Int): String? {
        val fonte = RGBLuminanceSource(largura, altura, pixels)
        val leitor = MultiFormatReader().apply { setHints(DICAS) }
        for (binarizador in listOf(HybridBinarizer(fonte), GlobalHistogramBinarizer(fonte))) {
            try {
                return leitor.decodeWithState(BinaryBitmap(binarizador)).text
            } catch (e: NotFoundException) {
                leitor.reset()
            }
        }
        return null
    }
}
