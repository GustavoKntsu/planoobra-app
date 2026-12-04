package com.example.planoobra.models

import com.example.planoobra.data.local.entity.MaterialEntity

// Pedidos e itens de estoque dividem a tabela "materiais": o status separa os dois.
const val STATUS_EM_ESTOQUE = "Em estoque"

const val MOVIMENTACAO_ENTRADA = "ENTRADA"
const val MOVIMENTACAO_SAIDA = "SAIDA"

val MaterialEntity.ehItemDeEstoque: Boolean
    get() = status == STATUS_EM_ESTOQUE

val MaterialEntity.estoqueZerado: Boolean
    get() = quantidade <= 0.0

// Zerado também conta como baixo, mesmo sem mínimo definido
val MaterialEntity.estoqueBaixo: Boolean
    get() = estoqueZerado || quantidade < quantidadeMinima

// Aceita "2,5" e "2.5". Devolve null se não for um número (inclui NaN e infinito)
fun lerQuantidade(texto: String): Double? =
    texto.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
