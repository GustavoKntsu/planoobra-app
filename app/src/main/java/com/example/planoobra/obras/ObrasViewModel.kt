package com.example.planoobra.obras

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.data.DemoObras
import com.example.planoobra.data.di.OfflineFirstContainer
import com.example.planoobra.firebase.HistoricoRepository
import com.example.planoobra.funcionarios.VinculosEquipe
import com.example.planoobra.firebase.OcorrenciaRepository
import com.example.planoobra.firebase.TarefaRepository
import com.example.planoobra.models.Obra
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class ObraItem(
    val obra: Obra,
    val foto: File? = null,
    val equipe: Int = 0
)

data class ObrasUiState(
    val carregando: Boolean = true,
    val obras: List<ObraItem> = emptyList(),
    val erro: String? = null
)

data class SalvamentoObra(
    val salvando: Boolean = false,
    // Diz qual formulário pode fechar: outro pode ter sido aberto enquanto este salvava
    val idConcluido: String? = null,
    val erro: String? = null
)

data class ExclusaoObra(
    val obra: Obra,
    val vinculos: VinculosObra,
    val excluindo: Boolean = false,
    val erro: String? = null
)

class ObrasViewModel(application: Application) : AndroidViewModel(application) {

    private val container = OfflineFirstContainer.getInstance(application)
    private val fotoStorage = container.fotoStorage

    private val gerenciador = GerenciadorObras(
        obraRepository = container.obraRepository,
        equipe = VinculosEquipe(
            container.database.obraFuncionarioDao(),
            container.funcionarioRepository
        ),
        materialRepository = container.materialRepository,
        fotoDao = container.database.obraFotoDao(),
        fotoStorage = fotoStorage,
        pendencias = PendenciasDasListas
    )

    private val pronto = MutableStateFlow(false)
    private val erroCarga = MutableStateFlow<String?>(null)

    val estado: StateFlow<ObrasUiState> = combine(
        container.obraRepository.observarTodas(),
        container.database.obraFotoDao().observarTodas(),
        container.database.obraFuncionarioDao().observarTodos(),
        pronto,
        erroCarga
    ) { obras, fotos, vinculos, pronto, erro ->
        val fotoPorObra = fotos.associate { it.obraId to it.arquivo }
        val equipePorObra = vinculos.groupingBy { it.obraId }.eachCount()
        ObrasUiState(
            // Sem isto a lista vazia aparece por um instante antes da carga inicial
            carregando = !pronto,
            obras = obras.sortedBy { it.titulo.lowercase() }.map {
                ObraItem(
                    obra = it,
                    foto = fotoStorage.arquivo(fotoPorObra[it.id]),
                    equipe = equipePorObra[it.id] ?: 0
                )
            },
            erro = erro
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ObrasUiState())

    private val _salvamento = MutableStateFlow(SalvamentoObra())
    val salvamento: StateFlow<SalvamentoObra> = _salvamento.asStateFlow()

    private val _exclusao = MutableStateFlow<ExclusaoObra?>(null)
    val exclusao: StateFlow<ExclusaoObra?> = _exclusao.asStateFlow()

    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    init {
        viewModelScope.launch {
            tentar(aoFalhar = { erroCarga.value = "Não foi possível carregar as obras: $it" }) {
                DemoObras.gravarSeNecessario(application)
            }
            pronto.value = true
        }
    }

    fun salvar(
        id: String,
        nova: Boolean,
        dados: DadosObra,
        fotoNova: String?,
        removerFoto: Boolean,
        participantes: Set<String>
    ) {
        if (_salvamento.value.salvando) return
        _salvamento.value = SalvamentoObra(salvando = true)
        val foto = when {
            fotoNova != null -> MudancaFoto.Nova {
                getApplication<Application>().contentResolver.openInputStream(Uri.parse(fotoNova))
            }
            removerFoto -> MudancaFoto.Remover
            else -> MudancaFoto.Manter
        }
        viewModelScope.launch {
            tentar(aoFalhar = { _salvamento.value = SalvamentoObra(erro = it) }) {
                val salva = gerenciador.salvar(id, nova, dados, foto, participantes)
                registrarHistorico(if (nova) "Obra cadastrada" else "Obra atualizada", salva.titulo)
                _salvamento.value = SalvamentoObra(idConcluido = id)
                _aviso.value = "Obra salva!"
            }
        }
    }

    fun limparSalvamento() {
        if (!_salvamento.value.salvando) _salvamento.value = SalvamentoObra()
    }

    fun pedirExclusao(obra: Obra) {
        viewModelScope.launch {
            tentar(aoFalhar = { _aviso.value = it }) {
                _exclusao.value = ExclusaoObra(obra, gerenciador.contarVinculos(obra.id))
            }
        }
    }

    fun cancelarExclusao() {
        if (_exclusao.value?.excluindo != true) _exclusao.value = null
    }

    fun confirmarExclusao() {
        val pedido = _exclusao.value ?: return
        if (pedido.excluindo) return
        _exclusao.value = pedido.copy(excluindo = true, erro = null)
        viewModelScope.launch {
            tentar(aoFalhar = { _exclusao.value = pedido.copy(erro = it) }) {
                gerenciador.excluir(pedido.obra.id)
                registrarHistorico("Obra excluída", pedido.obra.titulo)
                _exclusao.value = null
                _aviso.value = "Obra excluída."
            }
        }
    }

    fun avisoExibido() {
        _aviso.value = null
    }

    private fun registrarHistorico(acao: String, detalhe: String) = HistoricoRepository.registrar(
        acao = acao,
        autor = AuthViewModel.currentUser?.displayName ?: "Usuário",
        detalhe = detalhe,
        tipo = "Obra"
    )

    private suspend fun tentar(aoFalhar: (String) -> Unit, acao: suspend () -> Unit) {
        try {
            acao()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            aoFalhar(e.message ?: MENSAGEM_PADRAO)
        } catch (e: IllegalArgumentException) {
            aoFalhar(e.message ?: MENSAGEM_PADRAO)
        } catch (e: Exception) {
            // Erros do banco vêm em inglês e não ajudam o usuário
            aoFalhar(MENSAGEM_PADRAO)
        }
    }

    private companion object {
        const val MENSAGEM_PADRAO = "Não foi possível concluir. Tente novamente."
    }
}

private object PendenciasDasListas : PendenciasEmMemoria {
    override fun contarTarefas(obraId: String) = TarefaRepository.tarefas.count { it.obraId == obraId }

    override fun contarOcorrencias(obraId: String) =
        OcorrenciaRepository.ocorrencias.count { it.obraId == obraId }

    override fun remover(obraId: String) {
        TarefaRepository.tarefas.filter { it.obraId == obraId }.forEach(TarefaRepository::excluir)
        OcorrenciaRepository.ocorrencias.filter { it.obraId == obraId }
            .forEach { OcorrenciaRepository.excluir(it) }
    }
}
