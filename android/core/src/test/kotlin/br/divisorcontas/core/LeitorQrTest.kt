package br.divisorcontas.core

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LeitorQrTest {
    private val link = "https://www.nfce.se.gov.br/portal/consultarNFCe.jsp?p=28261100000000000000650010000000001000000001|2|1|1|ABC"

    // Desenha o QR em pixels ARGB, com margem branca, como uma foto bem enquadrada
    private fun pixelsDoQr(texto: String, tamanho: Int, invertido: Boolean = false): IntArray {
        val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, tamanho, tamanho)
        val preto = if (invertido) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        val branco = if (invertido) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        return IntArray(tamanho * tamanho) { i -> if (matriz[i % tamanho, i / tamanho]) preto else branco }
    }

    @Test fun leOLinkDoQr() = assertEquals(link, LeitorQr.ler(pixelsDoQr(link, 400), 400, 400))

    @Test fun leQrInvertido() = assertEquals(link, LeitorQr.ler(pixelsDoQr(link, 400, invertido = true), 400, 400))

    @Test fun imagemSemQrDevolveNull() = assertNull(LeitorQr.ler(IntArray(100 * 100) { 0xFFFFFFFF.toInt() }, 100, 100))
}
