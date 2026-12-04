package com.example.planoobra.components

import com.example.planoobra.models.Obra
import org.junit.Assert.assertEquals
import org.junit.Test

class SelecaoObraTest {

    private val obras = listOf(Obra(id = "a"), Obra(id = "b"))

    @Test
    fun registroNovo_usaAPrimeiraObraQuandoAListaChega() {
        assertEquals("", obraDoFormulario("", true, emptyList()))
        assertEquals("a", obraDoFormulario("", true, obras))
    }

    @Test
    fun escolhaFeita_naoETrocadaSozinha() {
        assertEquals("b", obraDoFormulario("b", true, obras))
        assertEquals("sumiu", obraDoFormulario("sumiu", true, obras))
    }

    @Test
    fun edicaoSemObra_continuaSemObra() {
        assertEquals("", obraDoFormulario("", false, obras))
    }
}
