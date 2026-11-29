package br.divisorcontas.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TransferTest {
    private val a = Person("p1", "Pedro")
    private val b = Person("p2", "João")
    private val c = Person("p3", "José")

    @Test fun criaELeFromToAmount() {
        val t = Transfer(from = a, to = b, amount = Money(1000))
        assertEquals(a, t.from)
        assertEquals(b, t.to)
        assertEquals(Money(1000), t.amount)
    }

    @Test fun toStringLegivel() = assertEquals("Pedro → João: R$ 10,00", Transfer(a, b, Money(1000)).toString())
    @Test fun iguaisQuandoTudoBate() = assertEquals(Transfer(a, b, Money(450)), Transfer(a, b, Money(450)))
    @Test fun diferentesNoAmount() = assertNotEquals(Transfer(a, b, Money(450)), Transfer(a, b, Money(350)))
    @Test fun diferentesNoFrom() = assertNotEquals(Transfer(a, b, Money(450)), Transfer(c, b, Money(450)))
    @Test fun diferentesNoTo() = assertNotEquals(Transfer(a, c, Money(450)), Transfer(a, b, Money(450)))
    @Test fun doisIguaisViramUmaChaveSo() = assertEquals(1, mapOf(Transfer(a, b, Money(450)) to 1)[Transfer(a, b, Money(450))])
}
