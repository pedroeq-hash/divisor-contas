package br.divisorcontas.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SettlementTest {
    private val a = Person("p1", "Pedro")
    private val b = Person("p2", "João")
    private val c = Person("p3", "Carla")
    private val d = Person("p4", "José")
    private val quatro = linkedMapOf(a to Money(70), b to Money(30), c to Money(-60), d to Money(-40))

    @Test fun transfersVazio() =
        assertEquals(emptyList(), Settlement(mapOf(a to Money.ZERO, b to Money.ZERO, c to Money.ZERO)).transfers)

    @Test fun todoAmountPositivoETransferenciasZeramSaldo() {
        val settl = Settlement(quatro)
        val rec = quatro.toMutableMap()
        settl.transfers.forEach { t ->
            rec[t.from] = rec.getValue(t.from) + t.amount
            rec[t.to] = rec.getValue(t.to) - t.amount
        }
        assertTrue(settl.transfers.all { it.amount.isPositive })
        assertEquals(mapOf(a to Money(70), b to Money(30), c to Money(-60), d to Money(-40)), settl.balances)
        assertTrue(rec.values.all { it.isZero })
    }

    @Test fun noMaximoPessoasMenosUm() = assertTrue(Settlement(quatro).transfers.size <= 3)

    @Test fun pomboCorreio() =
        assertEquals(listOf(Transfer(c, a, Money(50))), Settlement(linkedMapOf(a to Money(50), b to Money(0), c to Money(-50))).transfers)

    @Test fun valorDeCadaTransfer() = assertEquals(
        listOf(Transfer(c, a, Money(60)), Transfer(d, b, Money(30)), Transfer(d, a, Money(10))),
        Settlement(quatro).transfers)

    @Test fun somaDiferenteDeZeroLevanta() {
        assertFailsWith<IllegalArgumentException> { Settlement(mapOf(a to Money(50), b to Money(0))) }
        assertFailsWith<IllegalArgumentException> { Settlement(mapOf(a to Money(80), b to Money(-30))) }
    }

    @Test fun balancesVazio() = assertEquals(emptyList(), Settlement(emptyMap()).transfers)
}
