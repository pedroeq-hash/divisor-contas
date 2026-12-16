package br.divisorcontas.core

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NfceReaderTest {
    // A página da Sefaz-SE vem em ISO-8859-15, como o app Ruby assume
    private val html = String(javaClass.getResource("/nfce_se.html")!!.readBytes(), NfceReader.CHARSET)
    private val nota by lazy { NfceReader.parse(html) }

    @Test fun leLojaEData() {
        assertEquals("COMERCIAL RIO CLARO LTDA", nota.store)
        assertEquals(LocalDate.of(2026, 11, 26), nota.date)
    }

    @Test fun leItensComValorTotalDaLinha() = assertEquals(
        listOf(
            "LAVA ROUPAS CONCENTRADO TIXAN YPE 1,6KG" to Money(1899),
            "SABONETE LIQUIDO PREMISSE 2,5 LT TANGERINA E CHA VERDE" to Money(3500),
            "LEITE NATIVILLE DESNATADO 1L" to Money(649),
        ),
        nota.items.map { it.description to it.amount })

    @Test fun leValorAPagar() = assertEquals(Money(6048), nota.total)

    @Test fun quantidadeDiferenteDeUmEntraNaDescricao() {
        val linha = html.replaceFirst(
            "<strong>Qtde.:</strong>1</span><span class=\"RUN\"><strong>UN: </strong>UN",
            "<strong>Qtde.:</strong>0,535</span><span class=\"RUN\"><strong>UN: </strong>KG")
        assertEquals("LAVA ROUPAS CONCENTRADO TIXAN YPE 1,6KG (0,535 KG)", NfceReader.parse(linha).items.first().description)
    }

    @Test fun decodificaAcentos() {
        val comAcento = html.replaceFirst("LEITE NATIVILLE", "P&Atilde;O DE A&Ccedil;&Uacute;CAR")
        assertEquals("PÃO DE AÇÚCAR DESNATADO 1L", NfceReader.parse(comAcento).items.last().description)
    }

    @Test fun htmlSemItensLevanta() {
        val erro = assertFailsWith<NfceReader.Erro> { NfceReader.parse("<html><body>Nota não encontrada</body></html>") }
        assertEquals("Não achei itens nesta página.", erro.message)
    }

    @Test fun paginaDeAvisoMostraOAvisoDaSefaz() {
        val html = "<BODY oncontextmenu=\"return false;\">\n<div class=\"avisoErro\">QR Code INV&Aacute;LIDO!</div>\n</BODY>"
        val erro = assertFailsWith<NfceReader.Erro> { NfceReader.parse(html) }
        assertEquals("A Sefaz diz: QR Code INVÁLIDO!", erro.message)
    }

    @Test fun aceitaSoUrlsDaSefazSe() {
        assertTrue(NfceReader.urlPermitida("https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=123|2|1|1|ABC"))
        assertTrue(NfceReader.urlPermitida("http://www.nfce.se.gov.br/portal/consultarNFCe.jsp?p=123"))
        assertFalse(NfceReader.urlPermitida("https://exemplo.com/portal/consultarNFCe.jsp?p=123"))
        assertFalse(NfceReader.urlPermitida("https://nfce.sefaz.se.gov.br.exemplo.com/x"))
        assertFalse(NfceReader.urlPermitida("file:///c:/windows/win.ini"))
        assertFalse(NfceReader.urlPermitida("lixo"))
    }

    // www.nfce.se.gov.br passou a servir HTTPS com certificado autoassinado antes de
    // redirecionar; o Android recusa (SSLHandshake). Vai direto ao host final.
    @Test fun enderecoDiretoVaiParaOHostComCertificadoValido() {
        assertEquals("https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=28%7C2%7C1",
            NfceReader.enderecoDireto("http://www.nfce.se.gov.br/portal/consultarNFCe.jsp?p=28|2|1"))
        assertEquals("https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=1",
            NfceReader.enderecoDireto("http://nfce.se.gov.br/portal/consultarNFCe.jsp?p=1"))
        assertEquals("https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=1",
            NfceReader.enderecoDireto(" http://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=1 "))
    }

    @Test fun fetchRecusaOutroSiteSemConectar() {
        assertFailsWith<NfceReader.Erro> { NfceReader.fetch("https://exemplo.com/x") }
    }
}
