package com.example.planoobra.data

import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.network.dto.ObraDto
import com.example.planoobra.data.network.dto.OcorrenciaDto
import com.example.planoobra.data.repository.OfflineFirstFuncionarioRepository
import com.example.planoobra.data.repository.OfflineFirstHistoricoRepository
import com.example.planoobra.data.repository.OfflineFirstMaterialRepository
import com.example.planoobra.data.repository.OfflineFirstObraRepository
import com.example.planoobra.data.repository.OfflineFirstOcorrenciaRepository
import com.example.planoobra.data.repository.OfflineFirstTarefaRepository
import com.example.planoobra.data.sync.OfflineFirstSyncManager
import com.example.planoobra.data.sync.SyncStatus
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Ocorrencia
import com.example.planoobra.models.PedidoMaterial
import com.example.planoobra.models.STATUS_EM_ESTOQUE
import com.example.planoobra.models.Tarefa
import com.example.planoobra.models.ehItemDeEstoque
import com.example.planoobra.models.lerQuantidade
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
            ocorrenciaDao = ocorrenciaDao,
            syncDao = syncDao,
            obraRepo = obraRepo,
            matRepo = matRepo,
            tarefaRepo = tarefaRepo,
            ocorrenciaRepo = ocorrenciaRepo,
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

    private fun item(saldo: Double) = MaterialEntity(
        id = "est_1", obraId = "obra_1", item = "Cimento", quantidade = saldo,
        unidade = "sacos", status = STATUS_EM_ESTOQUE
    )

    private fun movimento(id: String, tipo: String, quantidade: Double) = MovimentacaoEstoqueEntity(
        id = id, materialId = "est_1", obraId = "obra_1", tipo = tipo, quantidade = quantidade
    )

    @Test
    fun saidaMaiorQueSaldo_falhaSemAlterarEstoque() = runBlocking {
        val env = criarAmbiente()
        env.matRepo.salvarMaterial(item(10.0))

        val resultado = env.matRepo.registrarMovimentacao(movimento("m1", "SAIDA", 11.0))

        assertTrue(resultado.isFailure)
        assertEquals(10.0, env.materialDao.buscarPorId("est_1")!!.quantidade, 0.001)
        assertTrue(env.matRepo.observarMovimentacoes().first().isEmpty())
    }

    @Test
    fun movimentacaoInvalidaOuRepetida_naoAlteraSaldo() = runBlocking {
        val env = criarAmbiente()
        env.matRepo.salvarMaterial(item(10.0))

        assertTrue(env.matRepo.registrarMovimentacao(movimento("m0", "ENTRADA", 0.0)).isFailure)
        assertTrue(env.matRepo.registrarMovimentacao(movimento("m0", "ENTRADA", -5.0)).isFailure)
        assertTrue(env.matRepo.registrarMovimentacao(movimento("m0", "OUTRO", 5.0)).isFailure)
        env.matRepo.registrarMovimentacao(movimento("m1", "ENTRADA", 5.0))
        env.matRepo.registrarMovimentacao(movimento("m1", "ENTRADA", 5.0))

        assertEquals(15.0, env.materialDao.buscarPorId("est_1")!!.quantidade, 0.001)
    }

    @Test
    fun receberPedidoDuasVezes_somaNoItemExistenteUmaVezSo() = runBlocking {
        val env = criarAmbiente()
        env.matRepo.salvarMaterial(item(10.0))
        env.matRepo.salvarPedido(
            PedidoMaterial("ped_1", "obra_1", " cimento ", 20.0, "Sacos", "Normal", "Aprovado")
        )

        assertTrue(env.matRepo.receberPedido("ped_1", "Ana").isSuccess)
        assertTrue(env.matRepo.receberPedido("ped_1", "Ana").isSuccess)

        assertEquals(30.0, env.materialDao.buscarPorId("est_1")!!.quantidade, 0.001)
        assertEquals("Atendido", env.materialDao.buscarPorId("ped_1")!!.status)
        assertEquals(1, env.matRepo.observarMovimentacoes().first().size)
    }

    @Test
    fun receberPedidoDeMaterialNovo_criaItemDeEstoque() = runBlocking {
        val env = criarAmbiente()
        env.matRepo.salvarPedido(
            PedidoMaterial("ped_1", "obra_1", "Areia", 8.0, "m³", "Normal", "Aprovado")
        )

        env.matRepo.receberPedido("ped_1", "Ana").getOrThrow()

        val estoque = env.matRepo.observarEntidades().first().filter { it.ehItemDeEstoque }
        assertEquals(1, estoque.size)
        assertEquals(8.0, estoque.first().quantidade, 0.001)
    }

    @Test
    fun receberPedidoCancelado_falha() = runBlocking {
        val env = criarAmbiente()
        env.matRepo.salvarPedido(
            PedidoMaterial("ped_1", "obra_1", "Areia", 8.0, "m³", "Normal", "Cancelado")
        )
        assertTrue(env.matRepo.receberPedido("ped_1", "Ana").isFailure)
        assertEquals("Cancelado", env.materialDao.buscarPorId("ped_1")!!.status)
    }

    @Test
    fun excluirMaterial_removeMovimentacoesPendentesDaFila() = runBlocking {
        val env = criarAmbiente()
        env.matRepo.salvarMaterial(item(10.0))
        env.matRepo.registrarMovimentacao(movimento("m1", "ENTRADA", 5.0))

        env.matRepo.excluirMaterial("est_1")

        val fila = env.syncDao.listarTodas()
        assertEquals(1, fila.size)
        assertEquals("DELETE", fila.first().operacao)
    }

    @Test
    fun ocorrenciaOffline_sincronizaComNuvemEExcluiNosDoisBancos() = runBlocking {
        val env = criarAmbiente(inicialOnline = false)

        env.obraRepo.salvar(Obra(id = "obra_1", titulo = "Torre A"))
        env.ocorrenciaRepo.salvar(
            Ocorrencia(
                id = "oc_local",
                obraId = "obra_1",
                trabalhadorNome = "João Batista",
                data = "04/12/2026",
                tipo = "Falta",
                observacao = "Sem justificativa"
            )
        )
        env.network.ocorrenciasRemotas["oc_remota"] = OcorrenciaDto(
            id = "oc_remota",
            obraId = "obra_1",
            trabalhadorNome = "Marcos Lima",
            data = "04/12/2026",
            tipo = "Atraso",
            atualizadoEm = 5000L
        )

        assertEquals(1, env.ocorrenciaRepo.observarTodas().first().size)
        assertTrue(env.network.ocorrenciasRemotas["oc_local"] == null)

        env.connectivity.setOnline(true)
        val syncResult = env.syncManager.sincronizarTudo()

        assertTrue(syncResult.isSuccess)
        assertEquals("João Batista", env.network.ocorrenciasRemotas["oc_local"]?.trabalhadorNome)
        assertEquals("Marcos Lima", env.ocorrenciaDao.buscarPorId("oc_remota")?.trabalhadorNome)
        assertEquals(
            listOf("OBRA:obra_1", "OCORRENCIA:oc_local"),
            env.network.ordemChamadas
        )

        env.ocorrenciaRepo.excluir("oc_local").getOrThrow()
        assertEquals(null, env.ocorrenciaDao.buscarPorId("oc_local"))
        assertEquals(null, env.network.ocorrenciasRemotas["oc_local"])
    }

    @Test
    fun lerQuantidade_aceitaVirgulaERejeitaTextoInvalido() {
        assertEquals(2.5, lerQuantidade("2,5")!!, 0.0)
        assertEquals(null, lerQuantidade("NaN"))
        assertEquals(null, lerQuantidade("abc"))
    }

    private data class TestEnv(
        val connectivity: FakeConnectivityMonitor,
        val network: FakeConstrutoraNetworkDataSource,
        val obraDao: FakeObraDao,
        val materialDao: FakeMaterialDao,
        val ocorrenciaDao: FakeOcorrenciaDao,
        val syncDao: FakeSyncOperationDao,
        val obraRepo: OfflineFirstObraRepository,
        val matRepo: OfflineFirstMaterialRepository,
        val tarefaRepo: OfflineFirstTarefaRepository,
        val ocorrenciaRepo: OfflineFirstOcorrenciaRepository,
        val syncManager: OfflineFirstSyncManager
    )
}
