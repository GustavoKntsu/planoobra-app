package com.example.planoobra.ocorrencias

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.planoobra.data.DemoObras
import com.example.planoobra.data.DemoOcorrencias
import com.example.planoobra.data.di.OfflineFirstContainer
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.sync.SyncEntityType
import com.example.planoobra.models.Ocorrencia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class OcorrenciasUiState(
    val carregando: Boolean = true,
    val ocorrencias: List<Ocorrencia> = emptyList(),
    val erro: String? = null
)

/**
 * Ocorrências lidas do Room. Toda gravação passa pelo OcorrenciaRepository, que guarda no Room
 * e coloca a mudança na fila de sincronização para ser enviada ao Supabase.
 * Compartilhado pelas telas de Ocorrências, Painel e Perfil.
 */
class OcorrenciasViewModel(application: Application) : AndroidViewModel(application) {

    private val container = OfflineFirstContainer.getInstance(application)
    private val repository = container.ocorrenciaRepository
    private val obraRepository = container.obraRepository
    private val obraDao = container.database.obraDao()
    private val syncDao = container.database.syncOperationDao()

    private val pronto = MutableStateFlow(false)
    private val erroCarga = MutableStateFlow<String?>(null)

    val estado: StateFlow<OcorrenciasUiState> = combine(
        repository.observarTodas(),
        pronto,
        erroCarga
    ) { ocorrencias, pronto, erro ->
        OcorrenciasUiState(carregando = !pronto, ocorrencias = ocorrencias, erro = erro)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OcorrenciasUiState())

    init {
        viewModelScope.launch {
            try {
                // As ocorrências dependem das obras já estarem no banco (chave estrangeira)
                DemoObras.gravarSeNecessario(application)
                DemoOcorrencias.gravarSeNecessario(application)
                if (ApiConfig.isConfigured) {
                    container.syncManager.sincronizarTudo()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                erroCarga.value = "Não foi possível carregar as ocorrências: ${e.localizedMessage}"
            } finally {
                pronto.value = true
            }
        }
    }

    fun salvar(ocorrencia: Ocorrencia, concluir: (String?) -> Unit) = executar(concluir) {
        garantirObraNaNuvem(ocorrencia.obraId)
        // UUID completo: dois celulares offline nunca geram o mesmo id
        val id = ocorrencia.id.ifBlank { "oc_${UUID.randomUUID()}" }
        repository.salvar(ocorrencia.copy(id = id)).getOrThrow()
    }

    fun excluir(ocorrencia: Ocorrencia, concluir: (String?) -> Unit) = executar(concluir) {
        repository.excluir(ocorrencia.id).getOrThrow()
    }

    /**
     * As obras de exemplo (DemoObras) são gravadas só no aparelho, com atualizadoEm = 0, e nunca
     * entram na fila. Se a ocorrência for de uma delas, a obra é enviada antes pelo repositório;
     * caso a obra tenha sido criada offline e ainda esteja pendente, sincroniza as obras antes
     * para evitar que o Supabase recuse a ocorrência por chave estrangeira (obra inexistente).
     */
    private suspend fun garantirObraNaNuvem(obraId: String) {
        val obra = checkNotNull(obraDao.buscarPorId(obraId)) { "A obra desta ocorrência não existe mais." }
        if (obra.atualizadoEm == 0L) {
            obraRepository.salvar(obra.toModel()).getOrThrow()
        } else if (obraId in syncDao.listarRegistroIdsPendentes(SyncEntityType.OBRA.wireName)) {
            obraRepository.sincronizar()
        }
    }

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
