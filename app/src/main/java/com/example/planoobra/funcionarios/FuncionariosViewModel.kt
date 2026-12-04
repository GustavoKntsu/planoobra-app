package com.example.planoobra.funcionarios

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.data.DemoObras
import com.example.planoobra.data.di.OfflineFirstContainer
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.firebase.HistoricoRepository
import com.example.planoobra.models.Obra
import com.example.planoobra.obras.MudancaFoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class ParticipanteItem(
    val funcionario: FuncionarioEntity,
    val foto: File? = null,
    val obraIds: Set<String> = emptySet(),
    val obraTitulos: List<String> = emptyList()
)

data class FuncionariosUiState(
    val carregando: Boolean = true,
    val participantes: List<ParticipanteItem> = emptyList(),
    val obras: List<Obra> = emptyList(),
    val erro: String? = null
)

data class SalvamentoFuncionario(
    val salvando: Boolean = false,
    // Diz qual formulário pode fechar: outro pode ter sido aberto enquanto este salvava
    val idConcluido: String? = null,
    val erro: String? = null
)

class FuncionariosViewModel(application: Application) : AndroidViewModel(application) {

    private val container = OfflineFirstContainer.getInstance(application)
    private val fotoStorage = container.fotoStorage

    private val vinculoDao = container.database.obraFuncionarioDao()

    private val gerenciador = GerenciadorFuncionarios(
        funcionarioRepository = container.funcionarioRepository,
        obraRepository = container.obraRepository,
        equipe = VinculosEquipe(vinculoDao, container.funcionarioRepository),
        fotoStorage = fotoStorage
    )

    private val pronto = MutableStateFlow(false)
    private val erroCarga = MutableStateFlow<String?>(null)

    val estado: StateFlow<FuncionariosUiState> = combine(
        container.funcionarioRepository.observarTodos(),
        container.obraRepository.observarTodas(),
        vinculoDao.observarTodos(),
        pronto,
        erroCarga
    ) { funcionarios, obras, vinculos, pronto, erro ->
        val obrasOrdenadas = obras.sortedBy { it.titulo.lowercase() }
        val obrasPorParticipante = vinculos.groupBy({ it.funcionarioId }, { it.obraId })
        FuncionariosUiState(
            // Sem isto a lista vazia aparece por um instante antes da carga inicial
            carregando = !pronto,
            participantes = funcionarios.sortedBy { it.nome.lowercase() }.map {
                val ids = obrasPorParticipante[it.id].orEmpty().toSet()
                ParticipanteItem(
                    funcionario = it,
                    foto = fotoStorage.arquivo(it.fotoUrl),
                    obraIds = ids,
                    obraTitulos = obrasOrdenadas.filter { obra -> obra.id in ids }.map { obra -> obra.titulo }
                )
            },
            obras = obrasOrdenadas,
            erro = erro
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FuncionariosUiState())

    private val _salvamento = MutableStateFlow(SalvamentoFuncionario())
    val salvamento: StateFlow<SalvamentoFuncionario> = _salvamento.asStateFlow()

    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    init {
        viewModelScope.launch {
            tentar(aoFalhar = { erroCarga.value = "Não foi possível carregar a equipe: $it" }) {
                DemoObras.gravarSeNecessario(application)
            }
            pronto.value = true
        }
    }

    fun salvar(id: String, novo: Boolean, dados: DadosFuncionario, fotoNova: String?, removerFoto: Boolean) {
        if (_salvamento.value.salvando) return
        _salvamento.value = SalvamentoFuncionario(salvando = true)
        val foto = when {
            fotoNova != null -> MudancaFoto.Nova {
                getApplication<Application>().contentResolver.openInputStream(Uri.parse(fotoNova))
            }
            removerFoto -> MudancaFoto.Remover
            else -> MudancaFoto.Manter
        }
        viewModelScope.launch {
            tentar(aoFalhar = { _salvamento.value = SalvamentoFuncionario(erro = it) }) {
                val salvo = gerenciador.salvar(id, novo, dados, foto)
                registrarHistorico(if (novo) "Participante adicionado" else "Participante atualizado", salvo)
                _salvamento.value = SalvamentoFuncionario(idConcluido = id)
                _aviso.value = "Participante salvo!"
            }
        }
    }

    fun limparSalvamento() {
        if (!_salvamento.value.salvando) _salvamento.value = SalvamentoFuncionario()
    }

    fun excluir(funcionario: FuncionarioEntity) {
        viewModelScope.launch {
            tentar(aoFalhar = { _aviso.value = it }) {
                gerenciador.excluir(funcionario.id)
                registrarHistorico("Participante removido", funcionario)
                _aviso.value = "Participante excluído."
            }
        }
    }

    fun avisoExibido() {
        _aviso.value = null
    }

    private fun registrarHistorico(acao: String, funcionario: FuncionarioEntity) {
        val participante = funcionario.toModel()
        HistoricoRepository.registrar(
            acao = acao,
            autor = AuthViewModel.currentUser?.displayName ?: "Usuário",
            detalhe = "${participante.nome} — ${participante.funcao}",
            tipo = "Equipe"
        )
    }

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
