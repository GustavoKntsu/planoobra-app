package com.example.planoobra.funcionarios

import com.example.planoobra.data.FakeConnectivityMonitor
import com.example.planoobra.data.FakeConstrutoraNetworkDataSource
import com.example.planoobra.data.FakeFuncionarioDao
import com.example.planoobra.data.FakeObraDao
import com.example.planoobra.data.FakeSyncOperationDao
import com.example.planoobra.data.FotoStorage
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.repository.OfflineFirstFuncionarioRepository
import com.example.planoobra.data.repository.OfflineFirstObraRepository
import com.example.planoobra.obras.MudancaFoto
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

class GerenciadorFuncionariosTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private inner class Ambiente {
        val obraDao = FakeObraDao()
        val funcionarioDao = FakeFuncionarioDao()
        val syncDao = FakeSyncOperationDao()
        val pastaFotos = File(pasta.root, "fotos")
        val storage = FotoStorage(pastaFotos)

        private val rede = FakeConstrutoraNetworkDataSource()
        private val offline = FakeConnectivityMonitor(false)

        private val funcionarios = OfflineFirstFuncionarioRepository(funcionarioDao, syncDao, rede, offline)
        val equipe = VinculosEquipe(FakeObraFuncionarioDao(), funcionarios)

        val gerenciador = GerenciadorFuncionarios(
            funcionarioRepository = funcionarios,
            obraRepository = OfflineFirstObraRepository(obraDao, syncDao, rede, offline),
            equipe = equipe,
            fotoStorage = storage
        )

        fun arquivos() = pastaFotos.listFiles().orEmpty().size
    }

    private val dados = DadosFuncionario("  Ana  ", " Pedreiro ")
    private fun foto() = MudancaFoto.Nova { ByteArrayInputStream(byteArrayOf(1)) }

    @Test
    fun salvar_removeEspacosGravaFotoEEnfileiraSemDuplicar() = runBlocking {
        val env = Ambiente()

        env.gerenciador.salvar("f1", true, dados, foto())
        env.gerenciador.salvar("f1", true, dados, MudancaFoto.Manter)

        val salvo = env.funcionarioDao.buscarPorId("f1")!!
        assertEquals("Ana", salvo.nome)
        assertEquals("Pedreiro", salvo.funcao)
        assertNotNull(env.storage.arquivo(salvo.fotoUrl))
        assertEquals(1, env.funcionarioDao.listarTodos().size)
        assertEquals(1, env.syncDao.listarTodas().size)
    }

    @Test
    fun salvar_recusaDadosInvalidosSemGravarNada() = runBlocking {
        val env = Ambiente()
        suspend fun falha(novo: Boolean, d: DadosFuncionario, f: MudancaFoto = foto()) =
            runCatching { env.gerenciador.salvar("f1", novo, d, f) }.isFailure

        assertTrue(falha(true, dados.copy(nome = "  ")))
        assertTrue(falha(true, dados.copy(funcao = "")))
        assertTrue(falha(true, dados.copy(obraIds = setOf("sumiu"))))
        assertTrue(falha(true, dados, MudancaFoto.Nova { null }))
        assertTrue(falha(false, dados))

        assertTrue(env.funcionarioDao.listarTodos().isEmpty())
        assertEquals(0, env.arquivos())
    }

    @Test
    fun editar_tiraDaObraSemPerderPresencaNemFoto() = runBlocking {
        val env = Ambiente()
        env.obraDao.salvar(ObraEntity(id = "obra_x", titulo = "Parque"))
        env.gerenciador.salvar("f1", true, dados.copy(obraIds = setOf("obra_x")), foto())
        env.funcionarioDao.salvar(env.funcionarioDao.buscarPorId("f1")!!.copy(statusPresenca = "Ausente"))
        val primeira = env.funcionarioDao.buscarPorId("f1")!!.fotoUrl

        env.gerenciador.salvar("f1", false, dados, MudancaFoto.Manter)

        val salvo = env.funcionarioDao.buscarPorId("f1")!!
        assertNull(salvo.obraId)
        assertEquals("Ausente", salvo.statusPresenca)
        assertEquals(primeira, salvo.fotoUrl)
    }

    @Test
    fun participante_podeEstarEmVariasObras() = runBlocking {
        val env = Ambiente()
        env.obraDao.salvar(ObraEntity(id = "a", titulo = "A"))
        env.obraDao.salvar(ObraEntity(id = "b", titulo = "B"))

        env.gerenciador.salvar("f1", true, dados.copy(obraIds = setOf("b", "a")), MudancaFoto.Manter)
        assertEquals(setOf("f1"), env.equipe.equipeDaObra("a"))
        assertEquals(setOf("f1"), env.equipe.equipeDaObra("b"))
        assertEquals("a", env.funcionarioDao.buscarPorId("f1")?.obraId)

        env.gerenciador.salvar("f1", false, dados.copy(obraIds = setOf("b")), MudancaFoto.Manter)
        assertTrue(env.equipe.equipeDaObra("a").isEmpty())
        assertEquals("b", env.funcionarioDao.buscarPorId("f1")?.obraId)

        env.gerenciador.excluir("f1")
        assertTrue(env.equipe.equipeDaObra("b").isEmpty())
    }

    @Test
    fun foto_trocarRemoverEExcluirNaoDeixamArquivos() = runBlocking {
        val env = Ambiente()
        env.gerenciador.salvar("f1", true, dados, foto())
        val primeira = env.funcionarioDao.buscarPorId("f1")!!.fotoUrl

        env.gerenciador.salvar("f1", false, dados, foto())
        assertNull(env.storage.arquivo(primeira))
        assertEquals(1, env.arquivos())

        env.gerenciador.salvar("f1", false, dados, MudancaFoto.Remover)
        assertEquals("", env.funcionarioDao.buscarPorId("f1")!!.fotoUrl)
        assertEquals(0, env.arquivos())

        env.gerenciador.salvar("f1", false, dados, foto())
        env.gerenciador.excluir("f1")
        assertNull(env.funcionarioDao.buscarPorId("f1"))
        assertEquals(0, env.arquivos())
    }
}
