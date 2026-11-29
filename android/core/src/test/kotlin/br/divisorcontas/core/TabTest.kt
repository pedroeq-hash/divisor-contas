package br.divisorcontas.core

import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TabTest {
    private val ana = Person("p1", "ana")
    private val bia = Person("p2", "bia")
    private val caio = Person("p3", "caio")
    private val tab = Tab(id = "t1", name = "Casa", members = listOf(ana, bia, caio))

    private fun compra(id: String = "c1", payer: Person = ana, valor: Long = 3000, participants: List<Person> = listOf(ana, bia, caio)) =
        Purchase(id, payer, LocalDate.of(2026, 11, 28), listOf(Item("Mercado", Money(valor), participants)))

    @Test fun inicializacao() {
        assertEquals("Casa", tab.name)
        assertEquals(listOf(ana, bia, caio), tab.members)
    }

    @Test fun recemCriadaEstaAberta() {
        assertEquals(TabStatus.OPEN, tab.status)
        assertTrue(tab.isOpen)
        assertFalse(tab.isClosed)
    }

    @Test fun membersVazioLevanta() {
        assertFailsWith<IllegalArgumentException> { Tab("t2", "Vazia", emptyList()) }
    }

    @Test fun addPurchaseAcumula() {
        tab.addPurchase(compra(id = "c1"))
        tab.addPurchase(compra(id = "c2"))
        assertEquals(listOf("c1", "c2"), tab.purchases.map { it.id })
        assertEquals(Money(6000), tab.total)
    }

    @Test fun addPurchaseDeQuemNaoEMembroLevanta() {
        val dani = Person("p4", "dani")
        assertFailsWith<IllegalArgumentException> { tab.addPurchase(compra(payer = dani)) }
        assertFailsWith<IllegalArgumentException> { tab.addPurchase(compra(participants = listOf(ana, dani))) }
    }

    @Test fun balancesIncluiMembroSemMovimento() {
        tab.addPurchase(compra(valor = 1000, participants = listOf(ana, bia)))
        assertEquals(mapOf(ana to Money(500), bia to Money(-500), caio to Money.ZERO), tab.balances())
    }

    @Test fun tabVaziaTemSaldosZeradosENenhumaTransferencia() {
        assertTrue(tab.balances().values.all { it.isZero })
        assertTrue(tab.transfers().isEmpty())
    }

    @Test fun settlementRefleteAsCompras() {
        tab.addPurchase(compra(valor = 3000))
        assertEquals(setOf(Transfer(bia, ana, Money(1000)), Transfer(caio, ana, Money(1000))), tab.transfers().toSet())
    }

    @Test fun removePurchase() {
        tab.addPurchase(compra(id = "c1"))
        tab.addPurchase(compra(id = "c2"))
        tab.removePurchase("c1")
        assertEquals(listOf("c2"), tab.purchases.map { it.id })
    }

    @Test fun replacePurchaseTrocaMantendoAPosicao() {
        tab.addPurchase(compra(id = "c1", valor = 1000))
        tab.addPurchase(compra(id = "c2", valor = 2000))
        tab.replacePurchase(compra(id = "c1", valor = 9000))
        assertEquals(listOf("c1", "c2"), tab.purchases.map { it.id })
        assertEquals(Money(11000), tab.total)
    }

    @Test fun replacePurchaseComIdDesconhecidoLevanta() {
        tab.addPurchase(compra(id = "c1"))
        assertFailsWith<IllegalArgumentException> { tab.replacePurchase(compra(id = "c9")) }
    }

    @Test fun replacePurchaseValidaMembros() {
        tab.addPurchase(compra(id = "c1"))
        assertFailsWith<IllegalArgumentException> { tab.replacePurchase(compra(id = "c1", payer = Person("p4", "dani"))) }
    }

    @Test fun replacePurchaseAposCloseLevanta() {
        tab.addPurchase(compra(id = "c1"))
        tab.close()
        assertFailsWith<IllegalArgumentException> { tab.replacePurchase(compra(id = "c1", valor = 500)) }
    }

    @Test fun closeMudaStatusEGravaClosedAt() {
        val momento = OffsetDateTime.of(2026, 11, 28, 20, 0, 0, 0, ZoneOffset.ofHours(-3))
        tab.close(at = momento)
        assertTrue(tab.isClosed)
        assertEquals(momento, tab.closedAt)
    }

    @Test fun addPurchaseAposCloseLevanta() {
        tab.close()
        assertFailsWith<IllegalArgumentException> { tab.addPurchase(compra()) }
    }

    @Test fun closeDuasVezesLevanta() {
        tab.close()
        assertFailsWith<IllegalArgumentException> { tab.close() }
    }

    @Test fun removePurchaseAposCloseLevanta() {
        tab.addPurchase(compra(id = "c1"))
        tab.close()
        assertFailsWith<IllegalArgumentException> { tab.removePurchase("c1") }
    }
}
