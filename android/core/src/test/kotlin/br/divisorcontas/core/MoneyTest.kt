package br.divisorcontas.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MoneyTest {
    @Test fun guardaOValorEmCentavos() = assertEquals(500L, Money(500).cents)
    @Test fun iguaisQuandoOsCentavosBatem() = assertEquals(Money(100), Money(100))
    @Test fun diferentesQuandoOsCentavosDiferem() = assertNotEquals(Money(100), Money(101))
    @Test fun zeroNaoTemCentavos() = assertEquals(Money(0), Money.ZERO)
    @Test fun somaDoisValores() = assertEquals(Money(300), Money(100) + Money(200))
    @Test fun subtraiDoisValores() = assertEquals(Money(200), Money(300) - Money(100))
    @Test fun negativoDeUmValor() = assertEquals(Money(-100), -Money(100))
    @Test fun multiplicaPorNumero() = assertEquals(Money(300), Money(100) * 3)

    @Test fun comparaValores() {
        assertTrue(Money(100) < Money(200))
        assertTrue(Money(200) > Money(100))
    }

    @Test fun ordenaUmaLista() =
        assertEquals(listOf(Money(100), Money(200), Money(300)), listOf(Money(300), Money(100), Money(200)).sorted())

    @Test fun sinal() {
        assertTrue(Money(1).isPositive)
        assertTrue(Money(-1).isNegative)
        assertTrue(Money.ZERO.isZero)
    }

    @Test fun parse() {
        assertEquals(Money(1234), Money.parse("12,34"))
        assertEquals(Money(1234), Money.parse("12.34"))
        assertEquals(Money(1200), Money.parse("12"))
        assertEquals(Money(5), Money.parse("0,05"))
        assertFailsWith<IllegalArgumentException> { Money.parse("12,345") }
        assertFailsWith<IllegalArgumentException> { Money.parse("abc") }
        assertFailsWith<IllegalArgumentException> { Money.parse("") }
    }

    @Test fun serveDeChaveDeMapa() {
        val tabela = mapOf(Money(100) to "encontrado")
        assertEquals("encontrado", tabela[Money(100)])
    }

    @Test fun toStringEmReais() {
        assertEquals("R$ 12,34", Money(1234).toString())
        assertEquals("R$ 0,05", Money(5).toString())
        assertEquals("R$ 100,00", Money(10000).toString())
        assertEquals("-R$ 1,50", Money(-150).toString())
    }

    @Test fun splitDivisaoExata() = assertEquals(List(3) { Money(100) }, Money(300).split(3))
    @Test fun splitComResto() = assertEquals(listOf(Money(334), Money(333), Money(333)), Money(1000).split(3))
    @Test fun splitSomaSempreBate() = assertEquals(Money(1001), Money(1001).split(7).fold(Money.ZERO, Money::plus))
    @Test fun splitTamanhoCerto() = assertEquals(4, Money(100).split(4).size)
    @Test fun splitPorUm() = assertEquals(listOf(Money(100)), Money(100).split(1))
}
