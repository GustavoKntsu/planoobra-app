package com.example.planoobra.data

import android.content.Context
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.repository.MaterialRepository
import com.example.planoobra.firebase.PedidoMaterialRepository
import com.example.planoobra.models.MOVIMENTACAO_ENTRADA
import com.example.planoobra.models.STATUS_EM_ESTOQUE
import kotlinx.coroutines.flow.first

/**
 * Dados de exemplo do módulo de materiais, gravados no Room uma única vez
 * e só enquanto a API não estiver configurada.
 */
object DemoMateriais {
    private const val CHAVE = "materiais_demo_gravados"

    private val itens = listOf(
        item("est_1", "obra_1", "Cimento CP-II 50kg", 35.0, 40.0, "sacos"),
        item("est_2", "obra_1", "Vergalhão CA-50 10mm", 90.0, 50.0, "barras"),
        item("est_3", "obra_1", "Areia média lavada", 12.0, 5.0, "m³"),
        item("est_4", "obra_2", "Bloco de concreto 14x19x39", 0.0, 500.0, "un"),
        item("est_5", "obra_3", "Tinta acrílica branca 18L", 7.0, 3.0, "latas")
    )

    suspend fun gravarSeNecessario(
        context: Context,
        repository: MaterialRepository,
        obraExiste: suspend (String) -> Boolean
    ) {
        val prefs = context.getSharedPreferences("planoobra", Context.MODE_PRIVATE)
        if (ApiConfig.isConfigured || prefs.getBoolean(CHAVE, false)) return

        if (repository.observarEntidades().first().isEmpty()) {
            // Exemplos de uma obra que o usuário excluiu ficam de fora, sem recriá-la
            PedidoMaterialRepository.pedidos.filter { obraExiste(it.obraId) }.forEach { pedido ->
                repository.salvarPedido(pedido).getOrThrow()
                if (pedido.status == "Atendido") {
                    repository.receberPedido(pedido.id, "Eng. Carlos Mendes").getOrThrow()
                }
            }
            itens.filter { obraExiste(it.obraId) }.forEach { item ->
                repository.salvarMaterial(item.copy(quantidade = 0.0)).getOrThrow()
                if (item.quantidade > 0) {
                    repository.registrarMovimentacao(
                        MovimentacaoEstoqueEntity(
                            id = "mov_${item.id}",
                            materialId = item.id,
                            obraId = item.obraId,
                            tipo = MOVIMENTACAO_ENTRADA,
                            quantidade = item.quantidade,
                            responsavel = "Eng. Carlos Mendes",
                            observacao = "Saldo inicial"
                        )
                    ).getOrThrow()
                }
            }
        }
        prefs.edit().putBoolean(CHAVE, true).apply()
    }

    private fun item(
        id: String,
        obraId: String,
        nome: String,
        quantidade: Double,
        minimo: Double,
        unidade: String
    ) = MaterialEntity(
        id = id,
        obraId = obraId,
        item = nome,
        quantidade = quantidade,
        quantidadeMinima = minimo,
        unidade = unidade,
        status = STATUS_EM_ESTOQUE
    )
}
