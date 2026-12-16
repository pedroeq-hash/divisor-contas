package br.divisorcontas.core

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.nio.charset.Charset
import java.text.Normalizer
import java.time.LocalDate

// Lê a página pública da NFC-e (Sefaz-SE) que o QR code da nota aponta.
// A página segue o layout nacional do DANFE NFC-e: cada item é um <tr id="Item + N">.
object NfceReader {
    class Erro(mensagem: String) : Exception(mensagem)

    data class ItemNota(val description: String, val amount: Money)
    data class Nota(val store: String?, val date: LocalDate?, val items: List<ItemNota>, val total: Money?)

    val CHARSET: Charset = Charset.forName("ISO-8859-15")
    private val HOSTS = setOf("nfce.sefaz.se.gov.br", "www.nfce.se.gov.br", "nfce.se.gov.br")
    private val ACENTOS = mapOf("acute" to "\u0301", "grave" to "\u0300", "circ" to "\u0302",
        "tilde" to "\u0303", "uml" to "\u0308", "cedil" to "\u0327")

    private fun uri(url: String) = URI(url.trim().replace("|", "%7C"))

    fun urlPermitida(url: String?): Boolean = try {
        val u = uri(url.orEmpty())
        u.scheme in setOf("http", "https") && u.host?.lowercase() in HOSTS
    } catch (e: URISyntaxException) {
        false
    }

    // O QR aponta para http://www.nfce.se.gov.br, que redireciona para o mesmo host em
    // HTTPS com certificado autoassinado (o Android recusa) e só então para
    // nfce.sefaz.se.gov.br. Vai direto ao último, que tem certificado válido.
    fun enderecoDireto(url: String): String {
        val u = uri(url)
        return "https://nfce.sefaz.se.gov.br${u.rawPath.orEmpty()}" + (u.rawQuery?.let { "?$it" } ?: "")
    }

    // Busca a página; segue até 3 redirecionamentos, sempre dentro dos HOSTS
    fun fetch(url: String, redirecionamentos: Int = 3): String {
        if (!urlPermitida(url)) throw Erro("Este link não é de uma NFC-e de Sergipe.")
        val conexao = URI(enderecoDireto(url)).toURL().openConnection() as HttpURLConnection
        try {
            conexao.instanceFollowRedirects = false
            conexao.connectTimeout = 10_000
            conexao.readTimeout = 15_000
            conexao.setRequestProperty("User-Agent", "Mozilla/5.0 (divisor-contas)")
            val codigo = conexao.responseCode
            return when (codigo) {
                in 200..299 -> String(conexao.inputStream.use { it.readBytes() }, CHARSET)
                in 300..399 -> {
                    if (redirecionamentos == 0) throw Erro("A Sefaz redirecionou demais.")
                    val destino = conexao.getHeaderField("Location") ?: throw Erro("A Sefaz respondeu $codigo.")
                    fetch(uri(url).resolve(destino.replace("|", "%7C")).toString(), redirecionamentos - 1)
                }
                else -> throw Erro("A Sefaz respondeu $codigo.")
            }
        } catch (e: IOException) {
            throw Erro("Não consegui falar com a Sefaz (${e.javaClass.simpleName}).")
        } finally {
            conexao.disconnect()
        }
    }

    fun parse(html: String): Nota {
        val texto = decodificar(html)
        val itens = Regex("""<tr id="Item \+ \d+">(.*?)</tr>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(texto).map { itemDe(it.groupValues[1]) }.toList()
        if (itens.isEmpty()) {
            // Nota recém-emitida ou QR inválido: a Sefaz responde uma página só com o aviso
            val aviso = Regex("""<div class="avisoErro">(.*?)</div>""", RegexOption.DOT_MATCHES_ALL).find(texto)?.groupValues?.get(1)?.trim()
            throw Erro(if (aviso != null) "A Sefaz diz: $aviso" else "Não achei itens nesta página.")
        }

        return Nota(
            store = Regex("""class="txtTopo">([^<]*)<""").find(texto)?.groupValues?.get(1)?.trim(),
            date = dataDe(texto),
            items = itens,
            total = Regex("""Valor a pagar R\$:\s*</label>\s*<span[^>]*>([^<]*)<""").find(texto)?.groupValues?.get(1)?.let(::dinheiro),
        )
    }

    private fun itemDe(linha: String): ItemNota {
        fun pega(padrao: String) = Regex(padrao, RegexOption.DOT_MATCHES_ALL).find(linha)?.groupValues?.get(1)
        var descricao = pega("""<span class="txtTit">(.*?)</span>""").orEmpty().replace(Regex("""\s+"""), " ").trim()
        val quantidade = pega("""Qtde\.:</strong>\s*([^<]*)<""").orEmpty().trim()
        val unidade = pega("""UN:\s*</strong>\s*([^<]*)<""").orEmpty().trim()
        val valor = pega("""<span class="valor">([^<]*)<""") ?: throw Erro("Item sem valor: $descricao")

        if (quantidade.isNotEmpty() && quantidade != "1") descricao += " ($quantidade $unidade)"
        return ItemNota(descricao, dinheiro(valor))
    }

    private fun dataDe(texto: String): LocalDate? {
        val achado = Regex("""Data de Emiss[aã]o:\s*</strong>\s*(\d{2})/(\d{2})/(\d{4})""").find(texto) ?: return null
        val (dia, mes, ano) = achado.destructured
        return LocalDate.of(ano.toInt(), mes.toInt(), dia.toInt())
    }

    // "1.234,56" → Money(123456)
    private fun dinheiro(texto: String): Money {
        var limpo = texto.trim().replace(".", "")
        if (!limpo.contains(",")) limpo += ",00"
        return try {
            Money.parse(limpo)
        } catch (e: IllegalArgumentException) {
            throw Erro("Valor que não entendi: $texto")
        }
    }

    private fun decodificar(html: String): String {
        val acentuado = Regex("""&([A-Za-z])(acute|grave|circ|tilde|uml|cedil);""").replace(html) {
            Normalizer.normalize(it.groupValues[1] + ACENTOS.getValue(it.groupValues[2]), Normalizer.Form.NFC)
        }
        return Regex("""&(amp|lt|gt|quot|apos|#39|#\d+|#x[0-9a-fA-F]+);""").replace(acentuado.replace("&nbsp;", " ")) {
            when (val nome = it.groupValues[1]) {
                "amp" -> "&"
                "lt" -> "<"
                "gt" -> ">"
                "quot" -> "\""
                "apos", "#39" -> "'"
                else -> {
                    val codigo = if (nome.startsWith("#x")) nome.drop(2).toInt(16) else nome.drop(1).toInt()
                    String(Character.toChars(codigo))
                }
            }
        }
    }
}
