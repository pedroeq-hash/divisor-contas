package br.divisorcontas.core

import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Porte dos testes web (test/web_test.rb): as regras que ficavam no app.rb
class DivisorTest {
    private val dir = Files.createTempDirectory("divisor").toFile()
    private val arquivo = File(dir, "state.json")
    private var contador = 0
    private val hoje = LocalDate.of(2026, 11, 28)
    private fun novo() = Divisor(JsonStore(arquivo), novoId = { "id${++contador}" }, hoje = { hoje })
    private val divisor = novo()

    @AfterTest fun limpar() { dir.deleteRecursively() }

    private fun form(payer: Person?, vararg itens: LinhaItem, date: LocalDate = hoje, store: String = "") =
        FormCompra(payerId = payer?.id, date = date, store = store, items = itens.toList())

    private fun linha(descricao: String, valor: String, vararg pessoas: Person) =
        LinhaItem(descricao, valor, pessoas.map { it.id }.toSet())

    private fun casaComAnaEBia(): Triple<Tab, Person, Person> {
        val ana = divisor.addPerson("Ana")
        val bia = divisor.addPerson("Bia")
        return Triple(divisor.createTab("Casa", listOf(ana.id, bia.id)), ana, bia)
    }

    @Test fun cadastraPessoaERejeitaNomeRepetido() {
        divisor.addPerson("Ana")
        val erro = assertFailsWith<EntradaInvalida> { divisor.addPerson(" ana ") }
        assertEquals("Nome vazio ou já cadastrado.", erro.message)
        assertFailsWith<EntradaInvalida> { divisor.addPerson("  ") }
        assertEquals(listOf("Ana"), divisor.estado.people.map { it.name })
    }

    @Test fun gravaNoArquivoEOutraInstanciaLe() {
        casaComAnaEBia()
        assertEquals(listOf("Ana", "Bia"), novo().estado.people.map { it.name })
        assertEquals("Casa", novo().abertas().single().name)
    }

    @Test fun renomearPessoaRefleteNaConta() {
        val (casa, ana, _) = casaComAnaEBia()
        divisor.renamePerson(ana.id, "Ana Paula")
        assertEquals(listOf("Ana Paula", "Bia"), divisor.estado.people.map { it.name })
        assertEquals("Ana Paula", divisor.tab(casa.id)!!.members.first().name)
    }

    @Test fun renomearParaNomeDeOutraPessoaDaErro() {
        val (_, ana, _) = casaComAnaEBia()
        assertFailsWith<EntradaInvalida> { divisor.renamePerson(ana.id, "bia") }
        assertEquals(listOf("Ana", "Bia"), divisor.estado.people.map { it.name })
    }

    @Test fun excluirPessoaSemConta() {
        divisor.addPerson("Ana")
        val bia = divisor.addPerson("Bia")
        divisor.deletePerson(bia.id)
        assertEquals(listOf("Ana"), divisor.estado.people.map { it.name })
    }

    @Test fun excluirMembroDeContaDaErro() {
        val (_, ana, _) = casaComAnaEBia()
        val erro = assertFailsWith<EntradaInvalida> { divisor.deletePerson(ana.id) }
        assertContains(erro.message!!, "Casa")
        assertEquals(2, divisor.estado.people.size)
    }

    @Test fun criaTabComOsMembrosEscolhidos() {
        val (casa, ana, bia) = casaComAnaEBia()
        assertEquals(listOf(ana, bia), casa.members)
        assertTrue(casa.isOpen)
    }

    @Test fun tabSemMembrosOuSemNomeDaErro() {
        val ana = divisor.addPerson("Ana")
        assertFailsWith<EntradaInvalida> { divisor.createTab("Casa", emptyList()) }
        assertFailsWith<EntradaInvalida> { divisor.createTab(" ", listOf(ana.id)) }
        assertTrue(divisor.estado.tabs.isEmpty())
    }

    @Test fun notaItemizadaGeraSaldosCertos() {
        val ana = divisor.addPerson("Ana")
        val bia = divisor.addPerson("Bia")
        val caio = divisor.addPerson("Caio")
        val casa = divisor.createTab("Casa", listOf(ana.id, bia.id, caio.id))
        divisor.addPurchase(casa.id, form(ana,
            linha("Cerveja", "6,00", ana),
            linha("Café", "14", ana, bia),
            linha("Sabão em Pó", "25.00", ana, bia, caio),
            linha("Placa de ovos", "R$ 17,00", bia, caio)))

        val salvo = novo().tab(casa.id)!!
        assertEquals(Money(6200), salvo.total)
        assertEquals(mapOf(ana to Money(4066), bia to Money(-2383), caio to Money(-1683)), salvo.balances())
    }

    @Test fun valorInvalidoDaErroENaoGrava() {
        val (casa, ana, _) = casaComAnaEBia()
        val erro = assertFailsWith<EntradaInvalida> { divisor.addPurchase(casa.id, form(ana, linha("X", "doze", ana))) }
        assertContains(erro.message!!, "Valor inválido")
        assertTrue(divisor.tab(casa.id)!!.purchases.isEmpty())
    }

    @Test fun semPagadorOuSemItemDaErro() {
        val (casa, ana, _) = casaComAnaEBia()
        assertEquals("Escolha quem pagou.",
            assertFailsWith<EntradaInvalida> { divisor.addPurchase(casa.id, form(null, linha("X", "10", ana))) }.message)
        assertEquals("Informe pelo menos um item com valor.",
            assertFailsWith<EntradaInvalida> { divisor.addPurchase(casa.id, form(ana, linha("X", " ", ana))) }.message)
    }

    @Test fun itemSemParticipanteDaErro() {
        val (casa, ana, _) = casaComAnaEBia()
        val erro = assertFailsWith<EntradaInvalida> { divisor.addPurchase(casa.id, form(ana, linha("Pão", "10"))) }
        assertEquals("Marque quem participa de \"Pão\".", erro.message)
    }

    @Test fun valorZeroDaErro() {
        val (casa, ana, _) = casaComAnaEBia()
        assertFailsWith<EntradaInvalida> { divisor.addPurchase(casa.id, form(ana, linha("X", "0,00", ana))) }
    }

    @Test fun linhaDeItemVaziaEIgnoradaEDescricaoVaziaViraItem() {
        val (casa, ana, bia) = casaComAnaEBia()
        divisor.addPurchase(casa.id, form(ana, linha("", "10", ana, bia), linha("", "", ana), store = "  "))
        val compra = divisor.tab(casa.id)!!.purchases.single()
        assertEquals(listOf("Item"), compra.items.map { it.description })
        assertNull(compra.store)
    }

    @Test fun editarCompraMudaOSaldoEAData() {
        val (casa, ana, bia) = casaComAnaEBia()
        val compra = divisor.addPurchase(casa.id, form(ana, linha("Pizza", "20", ana, bia)))
        divisor.replacePurchase(casa.id, compra.id, form(ana, linha("Pizza", "10", ana, bia), date = LocalDate.of(2026, 11, 27)))

        val salvo = novo().tab(casa.id)!!
        assertEquals(listOf(compra.id), salvo.purchases.map { it.id })
        assertEquals(LocalDate.of(2026, 11, 27), salvo.purchases.first().date)
        assertEquals(mapOf(ana to Money(500), bia to Money(-500)), salvo.balances())
    }

    @Test fun editarCompraComContaFechadaDaErro() {
        val (casa, ana, bia) = casaComAnaEBia()
        val compra = divisor.addPurchase(casa.id, form(ana, linha("Pizza", "10", ana, bia)))
        divisor.closeTab(casa.id)
        assertFailsWith<EntradaInvalida> { divisor.replacePurchase(casa.id, compra.id, form(ana, linha("Pizza", "99", ana))) }
        assertEquals(Money(1000), novo().tab(casa.id)!!.total)
    }

    @Test fun apagaCompra() {
        val (casa, ana, bia) = casaComAnaEBia()
        val compra = divisor.addPurchase(casa.id, form(ana, linha("Pizza", "10", ana, bia)))
        divisor.removePurchase(casa.id, compra.id)
        assertTrue(novo().tab(casa.id)!!.purchases.isEmpty())
    }

    @Test fun fecharTiraDasAbertasEBloqueiaCompras() {
        val (casa, ana, _) = casaComAnaEBia()
        divisor.closeTab(casa.id)
        assertTrue(divisor.abertas().isEmpty())
        assertEquals(listOf(casa.id), divisor.historico().map { it.id })
        assertFailsWith<EntradaInvalida> { divisor.addPurchase(casa.id, form(ana, linha("X", "10", ana))) }
    }

    @Test fun historicoMostraAbertasPrimeiro() {
        val (casa, ana, _) = casaComAnaEBia()
        val role = divisor.createTab("Rolê", listOf(ana.id))
        divisor.closeTab(casa.id)
        assertEquals(listOf(role.id, casa.id), divisor.historico().map { it.id })
    }

    @Test fun duasTabsAbertasNaoSeMisturam() {
        val (casa, ana, bia) = casaComAnaEBia()
        val role = divisor.createTab("Rolê", listOf(ana.id, bia.id))
        divisor.addPurchase(casa.id, form(ana, linha("Pizza", "10", ana, bia)))
        assertEquals(1, divisor.tab(casa.id)!!.purchases.size)
        assertTrue(divisor.tab(role.id)!!.purchases.isEmpty())
    }

    @Test fun parseValorAceitaOsFormatosDoForm() {
        assertEquals(Money(1200), Divisor.parseValor("12"))
        assertEquals(Money(1250), Divisor.parseValor("12,5"))
        assertEquals(Money(1250), Divisor.parseValor("12,50"))
        assertEquals(Money(1250), Divisor.parseValor("12.50"))
        assertEquals(Money(123456), Divisor.parseValor("R$ 1.234,56"))
        assertFailsWith<EntradaInvalida> { Divisor.parseValor("1,2,3") }
    }

    // Campo de valor preenche da direita para a esquerda: os dígitos são centavos
    @Test fun digitarValorTrataOsDigitosComoCentavos() {
        assertEquals("R$ 0,02", Divisor.digitarValor("2"))
        assertEquals("R$ 0,25", Divisor.digitarValor("R$ 0,025"))
        assertEquals("R$ 2,50", Divisor.digitarValor("R$ 0,250"))
        assertEquals("R$ 1234,56", Divisor.digitarValor("R$ 123,456"))
        assertEquals("R$ 0,02", Divisor.digitarValor("R$ 0,2"))  // apagou um dígito
        assertEquals("", Divisor.digitarValor("R$ 0,0"))
        assertEquals("", Divisor.digitarValor(""))
        assertEquals("R$ 99999999,99", Divisor.digitarValor("R$ 99999999,999"))  // ignora o 11º dígito
        assertEquals(Money(25), Divisor.parseValor(Divisor.digitarValor("25")))
    }

    @Test fun resumoDaConta() {
        val (casa, ana, bia) = casaComAnaEBia()
        assertEquals("Nenhuma compra ainda", Divisor.resumo(divisor.tab(casa.id)!!))
        divisor.addPurchase(casa.id, form(ana, linha("Pizza", "10", ana, bia)))
        assertEquals("Bia paga R$ 5,00 a Ana", Divisor.resumo(divisor.tab(casa.id)!!))
        divisor.addPurchase(casa.id, form(bia, linha("Pizza", "10", ana, bia)))
        assertEquals("Tudo quite", Divisor.resumo(divisor.tab(casa.id)!!))
    }

    @Test fun textoDasTransferenciasParaMandarNoGrupo() {
        val (casa, ana, bia) = casaComAnaEBia()
        divisor.addPurchase(casa.id, form(ana, linha("Pizza", "10", ana, bia)))
        assertEquals("Conta Casa: para quitar\n• Bia paga R$ 5,00 a Ana", Divisor.textoTransferencias(divisor.tab(casa.id)!!))
    }

    @Test fun rascunhoDaNotaPreencheItensEAvisaDesconto() {
        val (casa, ana, bia) = casaComAnaEBia()
        val nota = NfceReader.Nota(store = "Mercado", date = LocalDate.of(2026, 11, 26),
            items = listOf(NfceReader.ItemNota("Leite", Money(649)), NfceReader.ItemNota("Pão", Money(500))), total = Money(1000))

        val (rascunho, aviso) = Divisor.rascunhoDaNota(casa, nota, hoje)
        assertNull(rascunho.payerId)
        assertEquals(LocalDate.of(2026, 11, 26), rascunho.date)
        assertEquals("Mercado", rascunho.store)
        assertEquals(listOf(LinhaItem("Leite", "R$ 6,49", setOf(ana.id, bia.id)), LinhaItem("Pão", "R$ 5,00", setOf(ana.id, bia.id))), rascunho.items)
        assertEquals("Os itens somam R$ 11,49, mas o valor pago foi R$ 10,00 (desconto ou acréscimo). Ajuste algum item antes de lançar.", aviso)
        assertNull(Divisor.rascunhoDaNota(casa, nota.copy(total = Money(1149)), hoje).second)
    }

    @Test fun rascunhoDeCompraExistenteVoltaParaOForm() {
        val (casa, ana, bia) = casaComAnaEBia()
        val compra = divisor.addPurchase(casa.id, form(ana, linha("Pizza", "10,5", ana, bia), store = "Pizzaria"))
        assertEquals(form(ana, linha("Pizza", "R$ 10,50", ana, bia), store = "Pizzaria"), Divisor.rascunhoDe(compra))
    }

    @Test fun achaCompraParecidaComMesmaLojaDataETotal() {
        val (casa, ana, bia) = casaComAnaEBia()
        val lancada = divisor.addPurchase(casa.id, form(ana, linha("Leite", "6,49", ana, bia), linha("Pão", "5", ana), store = "Mercado"))
        val tab = divisor.tab(casa.id)!!

        // mesma nota lida de novo, com itens noutra ordem e outro pagador: conta como repetida
        val repetida = form(bia, linha("Pão", "5,00", ana), linha("Leite", "6.49", ana, bia), store = " mercado ")
        assertEquals(lancada.id, Divisor.compraParecida(tab, repetida)?.id)

        assertNull(Divisor.compraParecida(tab, repetida.copy(store = "Padaria")))
        assertNull(Divisor.compraParecida(tab, repetida.copy(date = hoje.minusDays(1))))
        assertNull(Divisor.compraParecida(tab, form(ana, linha("Leite", "6,49", ana), store = "Mercado")))
    }

    @Test fun compraParecidaSemLojaComparaDataETotal() {
        val (casa, ana, _) = casaComAnaEBia()
        divisor.addPurchase(casa.id, form(ana, linha("Pizza", "40", ana)))
        val tab = divisor.tab(casa.id)!!
        assertTrue(Divisor.compraParecida(tab, form(ana, linha("Pizza", "40", ana))) != null)
    }

    @Test fun compraParecidaIgnoraFormComValorInvalido() {
        val (casa, ana, _) = casaComAnaEBia()
        divisor.addPurchase(casa.id, form(ana, linha("Pizza", "40", ana)))
        assertNull(Divisor.compraParecida(divisor.tab(casa.id)!!, form(ana, linha("Pizza", "quarenta", ana))))
    }

    @Test fun exportarEImportar() {
        casaComAnaEBia()
        val backup = divisor.exportar()
        divisor.addPerson("Caio")
        divisor.importar(backup)
        assertEquals(listOf("Ana", "Bia"), novo().estado.people.map { it.name })
    }

    @Test fun importarLixoDaErroENaoMexeNosDados() {
        casaComAnaEBia()
        assertFailsWith<EntradaInvalida> { divisor.importar("{ isto não é backup") }
        assertEquals(listOf("Ana", "Bia"), novo().estado.people.map { it.name })
    }
}
