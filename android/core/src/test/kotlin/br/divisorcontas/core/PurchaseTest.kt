package br.divisorcontas.core

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PurchaseTest {
    private val a = Person("p1", "A")
    private val b = Person("p2", "B")
    private val hoje = LocalDate.of(2026, 11, 28)

    @Test fun criaValido() {
        val item = Item("Arroz", Money(1000), listOf(a))
        val compra = Purchase(id = "c1", payer = a, date = LocalDate.of(2026, 9, 18), items = listOf(item))
        assertEquals(a, compra.payer)
        assertEquals(LocalDate.of(2026, 9, 18), compra.date)
        assertEquals(listOf(item), compra.items)
    }

    @Test fun itemsVazioLevanta() {
        assertFailsWith<IllegalArgumentException> { Purchase("c1", a, hoje, emptyList()) }
    }

    @Test fun totalSomaOsItens() {
        val compra = Purchase("c1", a, hoje, listOf(Item("Arroz", Money(1000), listOf(a, b)), Item("Feijão", Money(500), listOf(a, b))))
        assertEquals(Money(1500), compra.total)
    }

    @Test fun sharesMesclaItensDaMesmaPessoa() {
        val compra = Purchase("c1", a, hoje, listOf(Item("Arroz", Money(1000), listOf(a, b)), Item("Cerveja do A", Money(300), listOf(a))))
        assertEquals(mapOf(a to Money(800), b to Money(500)), compra.shares())
    }

    @Test fun sharesValoresSomamOTotal() {
        val compra = Purchase("c1", a, hoje, listOf(Item("Arroz", Money(1000), listOf(a, b)), Item("Feijão", Money(700), listOf(a, b))))
        assertEquals(compra.total, compra.shares().values.fold(Money.ZERO, Money::plus))
    }

    @Test fun participantsSemDuplicatas() {
        val compra = Purchase("c1", a, hoje, listOf(Item("Arroz", Money(1000), listOf(a, b)), Item("Cerveja do A", Money(300), listOf(a))))
        assertEquals(listOf(a, b), compra.participants)
    }
}
