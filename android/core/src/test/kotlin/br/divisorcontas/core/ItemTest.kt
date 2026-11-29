package br.divisorcontas.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ItemTest {
    private val a = Person("p1", "A")
    private val b = Person("p2", "B")
    private val c = Person("p3", "C")

    @Test fun criaValido() {
        val item = Item(description = "Arroz", amount = Money(1000), participants = listOf(a, b))
        assertEquals("Arroz", item.description)
        assertEquals(Money(1000), item.amount)
        assertEquals(listOf(a, b), item.participants)
    }

    @Test fun amountZeroOuNegativoLevanta() {
        assertFailsWith<IllegalArgumentException> { Item("X", Money.ZERO, listOf(a)) }
        assertFailsWith<IllegalArgumentException> { Item("X", -Money(100), listOf(a)) }
    }

    @Test fun participantsVazioLevanta() {
        assertFailsWith<IllegalArgumentException> { Item("X", Money(100), emptyList()) }
    }

    @Test fun sharesDivisaoExata() =
        assertEquals(mapOf(a to Money(100), b to Money(100)), Item("X", Money(200), listOf(a, b)).shares())

    @Test fun sharesComResto() =
        assertEquals(mapOf(a to Money(334), b to Money(333), c to Money(333)), Item("X", Money(1000), listOf(a, b, c)).shares())

    @Test fun sharesParaUmaPessoa() =
        assertEquals(mapOf(a to Money(1500)), Item("Cerveja do A", Money(1500), listOf(a)).shares())
}
