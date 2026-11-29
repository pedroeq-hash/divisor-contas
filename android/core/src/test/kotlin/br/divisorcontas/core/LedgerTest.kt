package br.divisorcontas.core

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LedgerTest {
    private val hoje = LocalDate.of(2026, 11, 28)
    private val a = Person("p1", "Pedro")
    private val b = Person("p2", "João")
    private val c = Person("p3", "José")
    private val d = Person("p4", "Victor")
    private val e = Person("p5", "Mateus")

    private fun soma(saldos: Map<Person, Money>) = saldos.values.fold(Money.ZERO, Money::plus)

    @Test fun ledgerVazio() = assertEquals(emptyMap(), Ledger(emptyList()).balances())

    @Test fun umaCompraUmItemDoisParticipantes() {
        val compra = Purchase("c1", a, hoje, listOf(Item("Arroz", Money(1000), listOf(a, b))))
        assertEquals(mapOf(a to Money(500), b to Money(-500)), Ledger(listOf(compra)).balances())
    }

    @Test fun tresComprasSeteItensVariosParticipantes() {
        val compra1 = Purchase("c1", c, hoje, listOf(
            Item("Carne", Money(3500), listOf(a, b, e)), Item("Feijão", Money(800), listOf(b, d)), Item("Arroz", Money(1000), listOf(c, a))))
        val compra2 = Purchase("c2", d, hoje, listOf(Item("Café", Money(1500), listOf(b, c, e))))
        val compra3 = Purchase("c3", a, hoje, listOf(
            Item("Pão", Money(600), listOf(a, d)), Item("Leite", Money(1200), listOf(c, d, e)), Item("Queijo", Money(2200), listOf(a, b, c, d))))
        assertEquals(Money.ZERO, soma(Ledger(listOf(compra1, compra2, compra3)).balances()))
    }

    @Test fun pomboCorreio() {
        val compra1 = Purchase("c1", a, hoje, listOf(Item("Apoio de pé", Money(10000), listOf(a, b))))
        val compra2 = Purchase("c2", b, hoje, listOf(Item("Mochila", Money(10000), listOf(b, c))))
        assertEquals(mapOf(a to Money(5000), b to Money.ZERO, c to Money(-5000)), Ledger(listOf(compra1, compra2)).balances())
    }

    private fun notaDeMercado() = Purchase("c1", a, hoje, listOf(
        Item("Cerveja", Money(600), listOf(a)),
        Item("Café", Money(1400), listOf(a, b)),
        Item("Sabão em Pó", Money(2500), listOf(a, b, c)),
        Item("Placa de ovos", Money(1700), listOf(b, c))))

    @Test fun notaDeMercadoItemizada() {
        val saldos = Ledger(listOf(notaDeMercado())).balances()
        assertEquals(mapOf(a to Money(4066), b to Money(-2383), c to Money(-1683)), saldos)
        assertEquals(Money.ZERO, soma(saldos))
    }

    @Test fun people() = assertEquals(listOf(a, b, c), Ledger(listOf(notaDeMercado())).people)
}
