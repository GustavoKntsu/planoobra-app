package com.example.planoobra.materiais

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.components.formatarQuantidade
import com.example.planoobra.data.DemoMateriais
import com.example.planoobra.data.DemoObras
import com.example.planoobra.data.di.OfflineFirstContainer
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.firebase.HistoricoRepository
import com.example.planoobra.models.MOVIMENTACAO_ENTRADA
import com.example.planoobra.models.Obra
import com.example.planoobra.models.PedidoMaterial
import com.example.planoobra.models.STATUS_EM_ESTOQUE
import com.example.planoobra.models.ehItemDeEstoque
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MateriaisUiState(
    val carregando: Boolean = true,
    val pedidos: List<PedidoMaterial> = emptyList(),
    val estoque: List<MaterialEntity> = emptyList(),
    val movimentacoes: List<MovimentacaoEstoqueEntity> = emptyList(),
    val obras: List<Obra> = emptyList(),
    val erro: String? = null
)

/** Pedidos e estoque lidos do Room. Compartilhado por Painel, Materiais, Detalhe e Perfil. */
class MateriaisViewModel(application: Application) : AndroidViewModel(application) {

    private val container = OfflineFirstContainer.getInstance(application)
    private val repository = container.materialRepository
    private val obraRepository = container.obraRepository
    private val erro = MutableStateFlow<String?>(null)

    private val obras = obraRepository.observarTodas()
        .map { lista -> lista.sortedBy { it.titulo.lowercase() } }

    val estado: StateFlow<MateriaisUiState> = combine(
        repository.observarEntidades(),
        repository.observarMovimentacoes(),
        obras,
        erro
    ) { materiais, movimentacoes, obras, erro ->
        MateriaisUiState(
            carregando = false,
            pedidos = materiais.filterNot { it.ehItemDeEstoque }
                .sortedByDescending { it.atualizadoEm }
                .map { it.toModel() },
            estoque = materiais.filter { it.ehItemDeEstoque },
            movimentacoes = movimentacoes,
            obras = obras,
            erro = erro
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MateriaisUiState())

    init {
        viewModelScope.launch {
            try {
                // Antes dos materiais: eles dependem das obras já estarem no banco
                DemoObras.gravarSeNecessario(application)
                DemoMateriais.gravarSeNecessario(application, repository) { obraRepository.buscarPorId(it) != null }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                erro.value = "Não foi possível carregar os materiais: ${e.localizedMessage}"
            }
        }
    }

    fun salvarPedido(pedido: PedidoMaterial, concluir: (String?) -> Unit) = executar(concluir) {
        exigirObra(pedido.obraId)
        val anterior = estado.value.pedidos.firstOrNull { it.id == pedido.id }
        val ficouAtendido = pedido.status == "Atendido" && anterior?.status != "Atendido"
        // O próprio recebimento troca o status, para nunca haver "Atendido" sem entrada no estoque
        val paraSalvar = if (ficouAtendido) pedido.copy(status = "Aprovado") else pedido
        val salvo = repository.salvarPedido(paraSalvar).getOrThrow()
        if (ficouAtendido) {
            receber(salvo)
        } else if (anterior == null) {
            registrarHistorico(
                "Material pedido",
                "${salvo.item} — ${formatarQuantidade(salvo.quantidade)} ${salvo.unidade}"
            )
        }
    }

    fun receberPedido(pedidoId: String, concluir: (String?) -> Unit) = executar(concluir) {
        val pedido = estado.value.pedidos.firstOrNull { it.id == pedidoId }
            ?: error("Pedido não encontrado.")
        receber(pedido)
    }

    /** Cria ou edita um item. O saldo só muda por movimentação; [saldoInicial] vale só na criação. */
    fun salvarItem(item: MaterialEntity, saldoInicial: Double, concluir: (String?) -> Unit) =
        executar(concluir) {
            val repetido = estado.value.estoque.any {
                it.id != item.id && it.obraId == item.obraId &&
                    it.item.equals(item.item, ignoreCase = true) &&
                    it.unidade.equals(item.unidade, ignoreCase = true)
            }
            require(!repetido) { "Este material já está no estoque desta obra." }
            exigirObra(item.obraId)
            val novo = item.id.isBlank()
            val saldoAtual = estado.value.estoque.firstOrNull { it.id == item.id }?.quantidade ?: 0.0
            val salvo = repository.salvarMaterial(
                item.copy(status = STATUS_EM_ESTOQUE, quantidade = saldoAtual)
            ).getOrThrow()
            if (novo && saldoInicial > 0) {
                repository.registrarMovimentacao(
                    novaMovimentacao(salvo, MOVIMENTACAO_ENTRADA, saldoInicial, "Saldo inicial")
                ).getOrThrow()
            }
            if (novo) registrarHistorico("Item adicionado ao estoque", salvo.item)
        }

    fun movimentar(
        item: MaterialEntity,
        tipo: String,
        quantidade: Double,
        observacao: String,
        concluir: (String?) -> Unit
    ) = executar(concluir) {
        repository.registrarMovimentacao(
            novaMovimentacao(item, tipo, quantidade, observacao)
        ).getOrThrow()
        registrarHistorico(
            if (tipo == MOVIMENTACAO_ENTRADA) "Entrada no estoque" else "Saída do estoque",
            "${item.item} — ${formatarQuantidade(quantidade)} ${item.unidade}"
        )
    }

    fun excluir(materialId: String, concluir: (String?) -> Unit) = executar(concluir) {
        repository.excluirMaterial(materialId).getOrThrow()
    }

    private suspend fun receber(pedido: PedidoMaterial) {
        repository.receberPedido(pedido.id, responsavel()).getOrThrow()
        registrarHistorico(
            "Material recebido",
            "${pedido.item} — ${formatarQuantidade(pedido.quantidade)} ${pedido.unidade}"
        )
    }

    private fun novaMovimentacao(
        item: MaterialEntity,
        tipo: String,
        quantidade: Double,
        observacao: String
    ) = MovimentacaoEstoqueEntity(
        id = "",
        materialId = item.id,
        obraId = item.obraId,
        tipo = tipo,
        quantidade = quantidade,
        responsavel = responsavel(),
        observacao = observacao
    )

    // A tabela de materiais exige que a obra exista no Room (chave estrangeira)
    private suspend fun exigirObra(obraId: String) {
        checkNotNull(obraRepository.buscarPorId(obraId)) { "A obra deste material não existe mais." }
    }

    private fun responsavel() = AuthViewModel.currentUser?.displayName ?: "Usuário"

    private fun registrarHistorico(acao: String, detalhe: String) =
        HistoricoRepository.registrar(acao, responsavel(), detalhe, "Material")

    private fun executar(concluir: (String?) -> Unit, acao: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                acao()
                concluir(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                concluir(e.localizedMessage ?: "Não foi possível concluir. Tente novamente.")
            }
        }
    }
}
