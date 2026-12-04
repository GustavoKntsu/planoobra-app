package com.example.planoobra.components

import com.example.planoobra.models.Obra

/**
 * Obra que um formulário deve considerar escolhida. Um registro novo sem escolha usa a primeira
 * obra, mesmo que a lista só chegue depois de o formulário abrir. Uma escolha feita nunca é
 * trocada sozinha: se a obra sumir, o formulário pede outra.
 */
internal fun obraDoFormulario(escolhida: String, novo: Boolean, obras: List<Obra>): String = when {
    escolhida.isNotBlank() -> escolhida
    novo -> obras.firstOrNull()?.id.orEmpty()
    else -> ""
}
