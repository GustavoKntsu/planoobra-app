package com.example.planoobra.data.di

import android.content.Context
import androidx.room.withTransaction
import com.example.planoobra.data.FotoStorage
import com.example.planoobra.data.local.PlanoObraDatabase
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.RetrofitConstrutoraNetworkDataSource
import com.example.planoobra.data.repository.FuncionarioRepository
import com.example.planoobra.data.repository.HistoricoRepository
import com.example.planoobra.data.repository.MaterialRepository
import com.example.planoobra.data.repository.ObraRepository
import com.example.planoobra.data.repository.OcorrenciaRepository
import com.example.planoobra.data.repository.OfflineFirstFuncionarioRepository
import com.example.planoobra.data.repository.OfflineFirstHistoricoRepository
import com.example.planoobra.data.repository.OfflineFirstMaterialRepository
import com.example.planoobra.data.repository.OfflineFirstObraRepository
import com.example.planoobra.data.repository.OfflineFirstOcorrenciaRepository
import com.example.planoobra.data.repository.OfflineFirstTarefaRepository
import com.example.planoobra.data.repository.TarefaRepository
import com.example.planoobra.data.sync.AndroidConnectivityMonitor
import com.example.planoobra.data.sync.ConnectivityMonitor
import com.example.planoobra.data.sync.OfflineFirstSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/**
 * Container de injeção de dependências manual para a camada Offline-First.
 * Centraliza o Room ([PlanoObraDatabase]), a fonte remota ([ConstrutoraNetworkDataSource]),
 * o monitor de rede, os 6 repositórios Offline-First e o [OfflineFirstSyncManager].
 */
class OfflineFirstContainer private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: PlanoObraDatabase by lazy {
        PlanoObraDatabase.getInstance(appContext)
    }

    val fotoStorage: FotoStorage by lazy {
        FotoStorage(File(appContext.filesDir, "fotos"))
    }

    val networkDataSource: ConstrutoraNetworkDataSource by lazy {
        RetrofitConstrutoraNetworkDataSource()
    }

    val connectivityMonitor: ConnectivityMonitor by lazy {
        AndroidConnectivityMonitor(appContext)
    }

    val obraRepository: ObraRepository by lazy {
        OfflineFirstObraRepository(
            obraDao = database.obraDao(),
            syncDao = database.syncOperationDao(),
            network = networkDataSource,
            connectivityMonitor = connectivityMonitor
        )
    }

    val funcionarioRepository: FuncionarioRepository by lazy {
        OfflineFirstFuncionarioRepository(
            funcionarioDao = database.funcionarioDao(),
            syncDao = database.syncOperationDao(),
            network = networkDataSource,
            connectivityMonitor = connectivityMonitor
        )
    }

    val materialRepository: MaterialRepository by lazy {
        OfflineFirstMaterialRepository(
            materialDao = database.materialDao(),
            movimentacaoDao = database.movimentacaoEstoqueDao(),
            syncDao = database.syncOperationDao(),
            network = networkDataSource,
            connectivityMonitor = connectivityMonitor,
            emTransacao = { bloco -> database.withTransaction { bloco() } }
        )
    }

    val tarefaRepository: TarefaRepository by lazy {
        OfflineFirstTarefaRepository(
            tarefaDao = database.tarefaDao(),
            syncDao = database.syncOperationDao(),
            network = networkDataSource,
            connectivityMonitor = connectivityMonitor
        )
    }

    val ocorrenciaRepository: OcorrenciaRepository by lazy {
        OfflineFirstOcorrenciaRepository(
            ocorrenciaDao = database.ocorrenciaDao(),
            syncDao = database.syncOperationDao(),
            network = networkDataSource,
            connectivityMonitor = connectivityMonitor
        )
    }

    val historicoRepository: HistoricoRepository by lazy {
        OfflineFirstHistoricoRepository(
            historicoDao = database.eventoHistoricoDao(),
            syncDao = database.syncOperationDao(),
            network = networkDataSource,
            connectivityMonitor = connectivityMonitor
        )
    }

    val syncManager: OfflineFirstSyncManager by lazy {
        OfflineFirstSyncManager(
            obraDao = database.obraDao(),
            syncDao = database.syncOperationDao(),
            obraRepository = obraRepository,
            funcionarioRepository = funcionarioRepository,
            materialRepository = materialRepository,
            tarefaRepository = tarefaRepository,
            ocorrenciaRepository = ocorrenciaRepository,
            historicoRepository = historicoRepository,
            connectivityMonitor = connectivityMonitor,
            scope = applicationScope
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: OfflineFirstContainer? = null

        fun getInstance(context: Context): OfflineFirstContainer =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: OfflineFirstContainer(context).also { container ->
                    INSTANCE = container
                    container.syncManager.iniciarMonitoramento()
                }
            }
    }
}
