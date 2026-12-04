package com.example.planoobra.obras

import com.example.planoobra.data.FakeConnectivityMonitor
import com.example.planoobra.data.FakeConstrutoraNetworkDataSource
import com.example.planoobra.data.FakeFuncionarioDao
import com.example.planoobra.data.FakeMaterialDao
import com.example.planoobra.data.FakeMovimentacaoEstoqueDao
import com.example.planoobra.data.FakeObraDao
import com.example.planoobra.data.FakeOcorrenciaDao
import com.example.planoobra.data.FakeSyncOperationDao
import com.example.planoobra.data.FotoStorage
import com.example.planoobra.data.local.dao.ObraFotoDao
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.ObraFotoEntity
import com.example.planoobra.data.local.entity.OcorrenciaEntity
import com.example.planoobra.data.repository.OfflineFirstFuncionarioRepository
import com.example.planoobra.funcionarios.FakeObraFuncionarioDao
import com.example.planoobra.funcionarios.VinculosEquipe
import com.example.planoobra.data.repository.OfflineFirstMaterialRepository
import com.example.planoobra.data.repository.OfflineFirstObraRepository
import com.example.planoobra.data.repository.OfflineFirstOcorrenciaRepository
import com.example.planoobra.models.STATUS_EM_ESTOQUE
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File

class GerenciadorObrasTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private class FakeObraFotoDao : ObraFotoDao {
        private val store = MutableStateFlow<Map<String, ObraFotoEntity>>(emptyMap())
        override fun observarTodas(): Flow<List<ObraFotoEntity>> = store.map { it.values.toList() }
        override suspend fun buscarPorObra(obraId: String) = store.value[obraId]
        override suspend fun salvar(foto: ObraFotoEntity) {
            store.value = store.value + (foto.obraId to foto)
        }
        override suspend fun excluirPorObra(obraId: String) {
            store.value = store.value - obraId
        }
    }

    private class FakePendencias : PendenciasEmMemoria {
        val removidas = mutableListOf<String>()
        override fun contarTarefas(obraId: String) = 2
        override fun remover(obraId: String) {
            removidas += obraId
        }
    }

    private inner class Ambiente {
        val obraDao = FakeObraDao()
        val funcionarioDao = FakeFuncionarioDao()
        val materialDao = FakeMaterialDao()
        val ocorrenciaDao = FakeOcorrenciaDao()
        val syncDao = FakeSyncOperationDao()
        val fotoDao = FakeObraFotoDao()
        val pastaFotos = File(pasta.root, "fotos")
        val storage = FotoStorage(pastaFotos)
        val pendencias = FakePendencias()

        private val rede = FakeConstrutoraNetworkDataSource()
        private val offline = FakeConnectivityMonitor(false)

        val equipe = VinculosEquipe(
            FakeObraFuncionarioDao(),
            OfflineFirstFuncionarioRepository(funcionarioDao, syncDao, rede, offline)
        )

        val gerenciador = GerenciadorObras(
            obraRepository = OfflineFirstObraRepository(obraDao, syncDao, rede, offline),
            equipe = equipe,
            materialRepository = OfflineFirstMaterialRepository(
                materialDao, FakeMovimentacaoEstoqueDao(), syncDao, rede, offline
            ),
            ocorrenciaRepository = OfflineFirstOcorrenciaRepository(
                ocorrenciaDao, syncDao, rede, offline
            ),
            fotoDao = fotoDao,
            fotoStorage = storage,
            pendencias = pendencias
        )

        fun arquivos() = pastaFotos.listFiles().orEmpty().size
    }

    private val dados = DadosObra("  Parque  ", " torre ", "Centro", "Pausada")
    private fun foto() = MudancaFoto.Nova { ByteArrayInputStream(byteArrayOf(1)) }

    @Test
    fun salvar_removeEspacosGravaFotoEEnfileira() = runBlocking {
        val env = Ambiente()

        env.gerenciador.salvar("obra_x", true, dados, foto())

        assertEquals("Parque", env.obraDao.buscarPorId("obra_x")?.titulo)
        assertNotNull(env.storage.arquivo(env.fotoDao.buscarPorObra("obra_x")?.arquivo))
        assertEquals(1, env.syncDao.listarTodas().size)
    }

    @Test
    fun salvar_repetidoComOMesmoIdNaoDuplica() = runBlocking {
        val env = Ambiente()

        env.gerenciador.salvar("obra_x", true, dados, MudancaFoto.Manter)
        env.gerenciador.salvar("obra_x", true, dados, MudancaFoto.Manter)

        assertEquals(1, env.obraDao.listarTodas().size)
    }

    @Test
    fun salvar_recusaNomeVazioFotoIlegivelEObraQueSumiu() = runBlocking {
        val env = Ambiente()

        assertTrue(runCatching { env.gerenciador.salvar("a", true, dados.copy(titulo = "   "), foto()) }.isFailure)
        assertTrue(runCatching { env.gerenciador.salvar("a", true, dados, MudancaFoto.Nova { null }) }.isFailure)
        assertTrue(runCatching { env.gerenciador.salvar("sumiu", false, dados, foto()) }.isFailure)

        assertTrue(env.obraDao.listarTodas().isEmpty())
        assertEquals(0, env.arquivos())
    }

    @Test
    fun editar_mantemTrocaERemoveAFoto() = runBlocking {
        val env = Ambiente()
        env.gerenciador.salvar("obra_x", true, dados, foto())
        val primeira = env.fotoDao.buscarPorObra("obra_x")!!.arquivo

        env.gerenciador.salvar("obra_x", false, dados, MudancaFoto.Manter)
        assertEquals(primeira, env.fotoDao.buscarPorObra("obra_x")?.arquivo)

        env.gerenciador.salvar("obra_x", false, dados, foto())
        assertNull(env.storage.arquivo(primeira))
        assertEquals(1, env.arquivos())

        env.gerenciador.salvar("obra_x", false, dados, MudancaFoto.Remover)
        assertNull(env.fotoDao.buscarPorObra("obra_x"))
        assertEquals(0, env.arquivos())
    }

    @Test
    fun salvar_comEquipeVinculaDesvinculaEIgnoraQuemNaoExiste() = runBlocking {
        val env = Ambiente()
        env.funcionarioDao.salvar(FuncionarioEntity(id = "f1", nome = "Ana", funcao = "Pedreiro"))

        env.gerenciador.salvar("obra_x", true, dados, MudancaFoto.Manter, setOf("f1", "sumiu"))
        assertEquals(setOf("f1"), env.equipe.equipeDaObra("obra_x"))
        assertEquals("obra_x", env.funcionarioDao.buscarPorId("f1")?.obraId)

        env.gerenciador.salvar("obra_x", false, dados, MudancaFoto.Manter)
        assertEquals(setOf("f1"), env.equipe.equipeDaObra("obra_x"))

        env.gerenciador.salvar("obra_x", false, dados, MudancaFoto.Manter, emptySet())
        assertTrue(env.equipe.equipeDaObra("obra_x").isEmpty())
        assertNull(env.funcionarioDao.buscarPorId("f1")?.obraId)
    }

    @Test
    fun excluir_desvinculaEquipeApagaMateriaisFotoEPendencias() = runBlocking {
        val env = Ambiente()
        env.gerenciador.salvar("obra_x", true, dados, foto())
        env.funcionarioDao.salvar(
            FuncionarioEntity(id = "f1", obraId = "obra_x", nome = "Ana", funcao = "Pedreiro", statusPresenca = "Ausente")
        )
        env.equipe.definirObrasDoParticipante("f1", setOf("obra_x", "obra_y"))
        env.materialDao.salvar(material("pedido", "Aberto"))
        env.materialDao.salvar(material("estoque", STATUS_EM_ESTOQUE))
        env.ocorrenciaDao.salvar(
            OcorrenciaEntity(
                id = "oc_1",
                obraId = "obra_x",
                trabalhadorNome = "João",
                data = "04/12/2026",
                tipo = "Falta"
            )
        )

        assertEquals(VinculosObra(1, 1, 1, 2, 1), env.gerenciador.contarVinculos("obra_x"))
        env.gerenciador.excluir("obra_x")

        assertNull(env.obraDao.buscarPorId("obra_x"))
        val funcionario = env.funcionarioDao.buscarPorId("f1")!!
        assertEquals("obra_y", funcionario.obraId)
        assertTrue(env.equipe.equipeDaObra("obra_x").isEmpty())
        assertEquals(setOf("f1"), env.equipe.equipeDaObra("obra_y"))
        assertEquals("Ausente", funcionario.statusPresenca)
        assertNull(env.materialDao.buscarPorId("pedido"))
        assertNull(env.materialDao.buscarPorId("estoque"))
        assertNull(env.ocorrenciaDao.buscarPorId("oc_1"))
        assertNull(env.fotoDao.buscarPorObra("obra_x"))
        assertEquals(0, env.arquivos())
        assertEquals(listOf("obra_x"), env.pendencias.removidas)
    }

    private fun material(id: String, status: String) = MaterialEntity(
        id = id, obraId = "obra_x", item = id, quantidade = 1.0, unidade = "un", status = status
    )
}
