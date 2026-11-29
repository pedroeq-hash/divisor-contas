package br.divisorcontas.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PersonTest {
    @Test fun criaELeIdEName() {
        val p = Person(id = "p1", name = "Pedro")
        assertEquals("p1", p.id)
        assertEquals("Pedro", p.name)
    }

    @Test fun iguaisQuandoOIdBateMesmoComNomesDiferentes() =
        assertEquals(Person(id = "p1", name = "José"), Person(id = "p1", name = "Pedro"))

    @Test fun diferentesQuandoOIdDifereMesmoComNomesIguais() =
        assertNotEquals(Person(id = "p1", name = "Pedro"), Person(id = "p2", name = "Pedro"))

    @Test fun toStringEONome() = assertEquals("Pedro", Person(id = "p1", name = "Pedro").toString())

    @Test fun serveDeChaveDeMapa() {
        val tabela = mapOf(Person(id = "p1", name = "Pedro") to "saldo")
        assertEquals("saldo", tabela[Person(id = "p1", name = "Pedro (apelido)")])
    }
}
