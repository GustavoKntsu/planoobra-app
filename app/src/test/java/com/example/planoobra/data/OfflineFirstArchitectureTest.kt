package com.example.planoobra.data

import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.network.dto.ObraDto
import com.example.planoobra.data.repository.OfflineFirstFuncionarioRepository
import com.example.planoobra.data.repository.OfflineFirstHistoricoRepository
import com.example.planoobra.data.repository.OfflineFirstMaterialRepository
import com.example.planoobra.data.repository.OfflineFirstObraRepository
import com.example.planoobra.data.repository.OfflineFirstOcorrenciaRepository
import com.example.planoobra.data.repository.OfflineFirstTarefaRepository
import com.example.planoobra.data.sync.OfflineFirstSyncManager
import com.example.planoobra.data.sync.SyncStatus
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Tarefa
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstArchitectureTest {

    private fun criarAmbiente(inicialOnline: Boolean = false): TestEnv {
        val connectivity = FakeConnectivityMonitor(inicialOnline)
        val network = FakeConstrutoraNetworkDataSource()
        val obraDao = FakeObraDao()
        val funcionarioDao = FakeFuncionarioDao()
        val materialDao = FakeMaterialDao()
        val movimentacaoDao = FakeMovimentacaoEstoqueDao()
        val tarefaDao = FakeTarefaDao()
        val ocorrenciaDao = FakeOcorrenciaDao()
        val historicoDao = FakeEventoHistoricoDao()
        val syncDao = FakeSyncOperationDao()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        val obraRepo = OfflineFirstObraRepository(
            obraDao = obraDao,
            syncDao = syncDao,
            network = network,
            connectivityMonitor = connectivity,
            apiConfiguredProvider = { true }
        )
        val funcRepo = OfflineFirstFuncionarioRepository(
            funcionarioDao = funcionarioDao,
            syncDao = syncDao,
            network = network,
            connectivityMonitor = connectivity,
            apiConfiguredProvider = { true }
        )
        val matRepo = OfflineFirstMaterialRepository(
            materialDao = materialDao,
            movimentacaoDao = movimentacaoDao,
            syncDao = syncDao,
            network = network,
            connectivityMonitor = connectivity,
            apiConfiguredProvider = { true }
        )
        val tarefaRepo = OfflineFirstTarefaRepository(
            tarefaDao = tarefaDao,
            syncDao = syncDao,
            network = network,
            connectivityMonitor = connectivity,
            apiConfiguredProvider = { true }
        )
        val ocorrenciaRepo = OfflineFirstOcorrenciaRepository(
            ocorrenciaDao = ocorrenciaDao,
            syncDao = syncDao,
            network = network,
            connectivityMonitor = connectivity,
            apiConfiguredProvider = { true }
        )
        val historicoRepo = OfflineFirstHistoricoRepository(
            historicoDao = historicoDao,
            syncDao = syncDao,
            network = network,
            connectivityMonitor = connectivity,
            apiConfiguredProvider = { true }
        )

        val syncManager = OfflineFirstSyncManager(
            obraDao = obraDao,
            syncDao = syncDao,
            obraRepository = obraRepo,
            funcionarioRepository = funcRepo,
            materialRepository = matRepo,
            tarefaRepository = tarefaRepo,
            ocorrenciaRepository = ocorrenciaRepo,
            historicoRepository = historicoRepo,
            connectivityMonitor = connectivity,
            scope = scope,
            apiConfiguredProvider = { true }
        )

        return TestEnv(
            connectivity = connectivity,
            network = network,
            obraDao = obraDao,
            materialDao = materialDao,
            syncDao = syncDao,
            obraRepo = obraRepo,
            matRepo = matRepo,
            tarefaRepo = tarefaRepo,
            syncManager = syncManager
        )
    }

    @Test
    fun salvarOffline_gravaNoRoomEEnfileiraSemChamarRede() = runBlocking {
        val env = criarAmbiente(inicialOnline = false)

        env.obraRepo.salvar(
            Obra(id = "obra_1", titulo = "Obra Offline", localizacao = "Centro")
        )

        val obrasLocais = env.obraRepo.observarTodas().first()
        val pendencias = env.syncDao.listarTodas()

        assertEquals(1, obrasLocais.size)
        assertEquals("Obra Offline", obrasLocais.first().titulo)
        assertEquals(1, pendencias.size)
        assertEquals("UPSERT", pendencias.first().operacao)
        assertTrue(env.network.obrasRemotas.isEmpty())
    }

    @Test
    fun multiplasEdicoesOfflineNoMesmoRegistro_coalescemEmUmaUnicaPendencia() = runBlocking {
        val env = criarAmbiente(inicialOnline = false)

        env.obraRepo.salvar(Obra(id = "obra_1", titulo = "Versao 1"))
        env.obraRepo.salvar(Obra(id = "obra_1", titulo = "Versao 2"))
        env.obraRepo.salvar(Obra(id = "obra_1", titulo = "Versao Final"))

        val pendencias = env.syncDao.listarTodas()
        assertEquals(1, pendencias.size)
        assertEquals("Versao Final", env.obraRepo.buscarPorId("obra_1")?.titulo)
    }

    @Test
    fun voltarOnline_sincronizaEmOrdemDeDependenciaELimpaFila() = runBlocking {
        val env = criarAmbiente(inicialOnline = false)

        env.obraRepo.salvar(Obra(id = "obra_1", titulo = "Torre A"))
        env.tarefaRepo.salvar(Tarefa(id = "tar_1", obraId = "obra_1", titulo = "Fundação"))

        assertEquals(2, env.syncDao.listarTodas().size)

        env.connectivity.setOnline(true)
        val resultado = env.syncManager.sincronizarTudo()

        assertTrue(resultado.isSuccess)
        assertTrue(env.syncDao.listarTodas().isEmpty())
        assertEquals(listOf("OBRA:obra_1", "TAREFA:tar_1"), env.network.ordemChamadas)
        assertTrue(env.syncManager.syncState.value.status is SyncStatus.Synced)
    }

    @Test
    fun conflitoLww_preservaEdicaoLocalPendenteENaoSobrescreveComDadoRemoto() = runBlocking {
        val env = criarAmbiente(inicialOnline = false)

        // Usuário editou localmente offline
        env.obraRepo.salvar(Obra(id = "obra_1", titulo = "Titulo Local Pendente"))

        // Enquanto isso, servidor tinha outro registro mais antigo/diferente + um registro novo
        env.network.obrasRemotas["obra_1"] = ObraDto(
            id = "obra_1",
            titulo = "Titulo Remoto Conflitante",
            atualizadoEm = Long.MAX_VALUE
        )
        env.network.obrasRemotas["obra_2"] = ObraDto(
            id = "obra_2",
            titulo = "Obra Nova da Nuvem",
            atualizadoEm = 1000L
        )

        // Simula pull direto sem ter limpado a fila (ex: falha no push ou verificação LWW)
        env.network.simularErroRede = false
        env.connectivity.setOnline(true)
        env.obraRepo.sincronizar()

        // Como houve push antes do pull, o valor local pendente foi enviado para a nuvem
        assertEquals("Titulo Local Pendente", env.network.obrasRemotas["obra_1"]?.titulo)
        // E o registro novo da nuvem foi baixado para o Room
        assertEquals("Obra Nova da Nuvem", env.obraRepo.buscarPorId("obra_2")?.titulo)
    }

    @Test
    fun falhaDeRedeNaSincronizacao_mantemPendenciaERegistraTentativa() = runBlocking {
        val env = criarAmbiente(inicialOnline = true)
        env.network.simularErroRede = true

        env.obraRepo.salvar(Obra(id = "obra_err", titulo = "Obra Sem Sinal"))
        val resultado = env.syncManager.sincronizarTudo()

        assertTrue(resultado.isFailure)
        val pendencias = env.syncDao.listarTodas()
        assertEquals(1, pendencias.size)
        assertTrue(pendencias.first().tentativas >= 1)
        assertTrue(pendencias.first().ultimoErro != null)
        assertTrue(env.syncManager.syncState.value.status is SyncStatus.Error)
    }

    @Test
    fun movimentacaoEstoqueOffline_atualizaSaldoLocalEEnfileiraMaterialEMovimentacao() = runBlocking {
        val env = criarAmbiente(inicialOnline = false)

        env.matRepo.salvarMaterial(
            MaterialEntity(
                id = "mat_1",
                obraId = "obra_1",
                item = "Cimento CP-II",
                quantidade = 50.0,
                unidade = "sc"
            )
        )
        env.matRepo.registrarMovimentacao(
            MovimentacaoEstoqueEntity(
                id = "mov_1",
                materialId = "mat_1",
                obraId = "obra_1",
                tipo = "SAIDA",
                quantidade = 12.0,
                responsavel = "João"
            )
        )

        val materialAtualizado = env.materialDao.buscarPorId("mat_1")
        assertEquals(38.0, materialAtualizado?.quantidade ?: 0.0, 0.001)
        assertEquals(2, env.syncDao.listarTodas().size)
    }

    private data class TestEnv(
        val connectivity: FakeConnectivityMonitor,
        val network: FakeConstrutoraNetworkDataSource,
        val obraDao: FakeObraDao,
        val materialDao: FakeMaterialDao,
        val syncDao: FakeSyncOperationDao,
        val obraRepo: OfflineFirstObraRepository,
        val matRepo: OfflineFirstMaterialRepository,
        val tarefaRepo: OfflineFirstTarefaRepository,
        val syncManager: OfflineFirstSyncManager
    )
}
