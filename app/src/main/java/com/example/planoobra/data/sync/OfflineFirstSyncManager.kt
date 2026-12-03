package com.example.planoobra.data.sync

import com.example.planoobra.data.local.dao.ObraDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.repository.FuncionarioRepository
import com.example.planoobra.data.repository.HistoricoRepository
import com.example.planoobra.data.repository.MaterialRepository
import com.example.planoobra.data.repository.ObraRepository
import com.example.planoobra.data.repository.OcorrenciaRepository
import com.example.planoobra.data.repository.TarefaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Orquestrador central da arquitetura Offline-First.
 *
 * Responsabilidades:
 * 1. Observar conectividade e quantidade de pendências na fila (`fila_sincronizacao`).
 * 2. Disparar sincronização automática quando o aparelho volta a ficar online.
 * 3. Sincronizar as 7 tabelas na ordem correta de chaves estrangeiras (Obras -> dependentes -> Movimentações).
 */
class OfflineFirstSyncManager(
    private val obraDao: ObraDao,
    private val syncDao: SyncOperationDao,
    private val obraRepository: ObraRepository,
    private val funcionarioRepository: FuncionarioRepository,
    private val materialRepository: MaterialRepository,
    private val tarefaRepository: TarefaRepository,
    private val ocorrenciaRepository: OcorrenciaRepository,
    private val historicoRepository: HistoricoRepository,
    private val connectivityMonitor: ConnectivityMonitor,
    private val scope: CoroutineScope,
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured }
) {
    private val syncMutex = Mutex()
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    private var monitorJob: Job? = null

    val syncState: StateFlow<SyncUiState> = combine(
        connectivityMonitor.isOnline,
        syncDao.observarQuantidadePendente(),
        _status
    ) { isOnline, pendingCount, status ->
        SyncUiState(
            isOnline = isOnline,
            isApiConfigured = apiConfiguredProvider(),
            pendingCount = pendingCount,
            status = status
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = SyncUiState(
            isOnline = connectivityMonitor.isCurrentlyOnline(),
            isApiConfigured = apiConfiguredProvider(),
            pendingCount = 0,
            status = SyncStatus.Idle
        )
    )

    /**
     * Inicia o monitoramento contínuo de rede para sincronizar pendências automaticamente
     * assim que a conexão for restabelecida.
     */
    fun iniciarMonitoramento() {
        if (monitorJob?.isActive == true) return
        monitorJob = scope.launch {
            connectivityMonitor.isOnline
                .filter { it }
                .collect {
                    sincronizarTudo()
                }
        }
    }

    /**
     * Executa uma sincronização completa (push da fila local + pull da nuvem)
     * respeitando a ordem referencial das tabelas no PostgreSQL / Room.
     */
    suspend fun sincronizarTudo(): Result<Unit> = syncMutex.withLock {
        if (!connectivityMonitor.isCurrentlyOnline() || !apiConfiguredProvider()) {
            return Result.success(Unit)
        }

        _status.value = SyncStatus.Syncing

        val passos = mutableListOf<Result<Unit>>()
        // 1. Tabela raiz (obras) primeiro para garantir FKs na nuvem e localmente
        passos += obraRepository.sincronizar()

        // 2. Tabelas dependentes globais
        passos += funcionarioRepository.sincronizar()
        passos += materialRepository.sincronizar()

        // 3. Tabelas filhas por obra (tarefas, ocorrências, histórico, movimentações)
        val obrasLocais = obraDao.listarTodas()
        if (obrasLocais.isEmpty()) {
            passos += tarefaRepository.sincronizar(null)
            passos += ocorrenciaRepository.sincronizar(null)
            passos += historicoRepository.sincronizar(null)
        } else {
            for (obra in obrasLocais) {
                passos += tarefaRepository.sincronizar(obra.id)
                passos += ocorrenciaRepository.sincronizar(obra.id)
                passos += historicoRepository.sincronizar(obra.id)
                passos += materialRepository.sincronizarMovimentacoes(obra.id)
            }
        }

        val falha = passos.firstOrNull { it.isFailure }?.exceptionOrNull()
        return if (falha == null) {
            _status.value = SyncStatus.Synced(System.currentTimeMillis())
            Result.success(Unit)
        } else {
            val pendentes = syncDao.listarTodas().size
            _status.value = SyncStatus.Error(
                message = falha.localizedMessage ?: "Falha na sincronização",
                pendingCount = pendentes
            )
            Result.failure(falha)
        }
    }
}
