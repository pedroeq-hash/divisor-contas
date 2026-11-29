package br.divisorcontas.core

import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class JsonStoreTest {
    private val dir = Files.createTempDirectory("divisor").toFile()
    private val store = JsonStore(File(dir, "data/state.json"))
    private val ana = Person("p1", "ana")
    private val bia = Person("p2", "bia")
    private val caio = Person("p3", "caio")

    @AfterTest fun limpar() { dir.deleteRecursively() }

    private fun recurso(nome: String) = javaClass.getResource("/$nome")!!.readText(Charsets.UTF_8)

    private fun notaItemizada() = Purchase("c1", ana, LocalDate.of(2026, 11, 28), listOf(
        Item("Cerveja", Money(600), listOf(ana)),
        Item("Café", Money(1400), listOf(ana, bia)),
        Item("Sabão em Pó", Money(2500), listOf(ana, bia, caio)),
        Item("Placa de ovos", Money(1700), listOf(bia, caio))), store = "Mercado")

    @Test fun arquivoInexistenteDevolveEstadoVazio() {
        val estado = store.load()
        assertTrue(estado.people.isEmpty())
        assertTrue(estado.tabs.isEmpty())
    }

    @Test fun roundTripDePessoas() {
        store.save(Estado(mutableListOf(ana, bia)))
        assertEquals(listOf("ana", "bia"), store.load().people.map { it.name })
    }

    @Test fun variasTabsAbertasEFechadas() {
        val casa = Tab("t1", "Casa", listOf(ana, bia, caio))
        val role = Tab("t2", "Rolê de sexta", listOf(ana, bia))
        val momento = OffsetDateTime.of(2026, 11, 28, 23, 0, 0, 0, ZoneOffset.ofHours(-3))
        role.close(at = momento)
        store.save(Estado(mutableListOf(ana, bia, caio), mutableListOf(casa, role)))

        val (casa2, role2) = store.load().tabs
        assertEquals(listOf("Casa", listOf(ana, bia, caio), TabStatus.OPEN), listOf(casa2.name, casa2.members, casa2.status))
        assertEquals(listOf("Rolê de sexta", listOf(ana, bia), TabStatus.CLOSED), listOf(role2.name, role2.members, role2.status))
        assertEquals(momento, role2.closedAt)
    }

    @Test fun notaItemizadaSobreviveAoRoundTrip() {
        val casa = Tab("t1", "Casa", listOf(ana, bia, caio))
        casa.addPurchase(notaItemizada())
        store.save(Estado(mutableListOf(ana, bia, caio), mutableListOf(casa)))

        val casa2 = store.load().tabs.first()
        val compra = casa2.purchases.first()
        assertEquals(listOf("c1", ana, LocalDate.of(2026, 11, 28), "Mercado"), listOf(compra.id, compra.payer, compra.date, compra.store))
        assertEquals(listOf("Cerveja", "Café", "Sabão em Pó", "Placa de ovos"), compra.items.map { it.description })
        assertEquals(casa.balances(), casa2.balances())
    }

    @Test fun saveGuardaBackupDoAnterior() {
        store.save(Estado(mutableListOf(ana)))
        store.save(Estado(mutableListOf(ana, bia)))
        assertEquals(listOf(ana), JsonStore(File(dir, "data/state.json.bak")).load().people)
    }

    @Test fun leOArquivoGravadoPeloAppRuby() {
        val estado = EstadoJson.decode(recurso("state_ruby.json"))
        val (casa, role) = estado.tabs
        assertEquals(mapOf(ana to Money(4066), bia to Money(-2383), caio to Money(-1683)), casa.balances())
        assertEquals(TabStatus.CLOSED, role.status)
        assertEquals(OffsetDateTime.of(2026, 11, 28, 23, 0, 0, 0, ZoneOffset.ofHours(-3)), role.closedAt)
        assertEquals(listOf(Transfer(ana, bia, Money(4000))), role.transfers())
    }

    @Test fun gravaNoMesmoFormatoDoAppRuby() {
        // O Ruby no Windows grava CRLF; o conteúdo tem de ser igual
        val ruby = recurso("state_ruby.json").replace("\r\n", "\n")
        assertEquals(ruby.trim(),EstadoJson.encode(EstadoJson.decode(ruby)).trim())
    }

    @Test fun jsonInvalidoLevanta() {
        assertFailsWith<IllegalArgumentException> { EstadoJson.decode("isto não é json") }
        assertFailsWith<IllegalArgumentException> { EstadoJson.decode("""{"people": [], "tabs": [{"id": "t1"}]}""") }
        // membro que não está em people
        assertFailsWith<IllegalArgumentException> {
            EstadoJson.decode("""{"people": [], "tabs": [{"id": "t1", "name": "X", "member_ids": ["p9"], "status": "open"}]}""")
        }
    }
}
