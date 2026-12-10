package com.example.passagenexpress.feature.room

import com.example.passagenexpress.core.domain.model.ComodoLivre
import com.example.passagenexpress.core.domain.model.TipoComodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomAutoSelecaoTest {

    private fun bucket(id: Long, nome: String, qtd: Int) =
        TipoComodoBucket(TipoComodo(id, nome), ComodoLivre(id, qtd))

    @Test
    fun `um unico tipo livre com vaga ja entra selecionado`() {
        assertEquals(mapOf(1L to 1), autoSelecaoTiposLivres(listOf(bucket(1, "Poltrona", 30))))
    }

    @Test
    fun `com varios tipos pre-seleciona o primeiro da ordem - rede antes`() {
        val tipos = listOf(bucket(1, "Poltrona", 10), bucket(2, "Rede", 5))
        assertEquals(mapOf(2L to 1), autoSelecaoTiposLivres(tipos))
    }

    @Test
    fun `ignora tipo esgotado, veiculo e camarote`() {
        val tipos = listOf(
            bucket(2, "Rede", 0),
            bucket(6, "Veículo", 3),
            bucket(4, "Camarote", 2),
            bucket(1, "Poltrona", 4),
        )
        assertEquals(mapOf(1L to 1), autoSelecaoTiposLivres(tipos))
    }

    @Test
    fun `sem vaga nenhuma nao seleciona nada`() {
        assertTrue(autoSelecaoTiposLivres(listOf(bucket(1, "Poltrona", 0))).isEmpty())
        assertTrue(autoSelecaoTiposLivres(emptyList()).isEmpty())
    }
}
