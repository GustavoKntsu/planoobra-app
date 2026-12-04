package com.example.planoobra.data

import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Participante
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

class DadosObrasTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private val obras = listOf(Obra(id = "obra_1", titulo = "Parque"), Obra(id = "1", titulo = "Cozinha"))
    private val participantes = listOf(Participante("João", "Mestre de Obras"), Participante("Pedro", "Servente"))

    @Test
    fun cargaInicial_completaSomenteOQueFaltaSemAlterarOExistente() = runBlocking {
        val obraDao = FakeObraDao()
        val funcionarioDao = FakeFuncionarioDao()
        obraDao.salvar(ObraEntity(id = "obra_1", titulo = "Nome editado", atualizadoEm = 50L))

        DemoObras.gravar(obraDao, funcionarioDao, obras, participantes)

        assertEquals("Nome editado", obraDao.buscarPorId("obra_1")?.titulo)
        assertEquals(0L, obraDao.buscarPorId("1")?.atualizadoEm)
        assertEquals(2, funcionarioDao.listarTodos().size)
        assertNull(funcionarioDao.buscarPorId("func_demo_1")?.obraId)
    }

    @Test
    fun cargaRepetida_naoDuplicaFuncionariosComIdsSorteados() = runBlocking {
        val obraDao = FakeObraDao()
        val funcionarioDao = FakeFuncionarioDao()

        DemoObras.gravar(obraDao, funcionarioDao, obras, participantes)
        DemoObras.gravar(obraDao, funcionarioDao, obras, participantes.map { Participante(it.nome, it.funcao) })

        assertEquals(2, obraDao.listarTodas().size)
        assertEquals(2, funcionarioDao.listarTodos().size)
    }

    @Test
    fun foto_eCopiadaComNomeNovoAcadaGravacaoEPodeSerApagada() = runBlocking {
        val storage = FotoStorage(File(pasta.root, "fotos"))
        val bytes = byteArrayOf(1, 2, 3)

        val primeira = storage.salvar { ByteArrayInputStream(bytes) }.getOrThrow()
        val segunda = storage.salvar { ByteArrayInputStream(bytes) }.getOrThrow()

        assertNotEquals(primeira, segunda)
        assertArrayEquals(bytes, storage.arquivo(primeira)!!.readBytes())

        storage.apagar(primeira)
        assertNull(storage.arquivo(primeira))
    }

    @Test
    fun foto_comFalhaDeLeituraNaoDeixaArquivoPelaMetade() = runBlocking {
        val diretorio = File(pasta.root, "fotos")
        val storage = FotoStorage(diretorio)
        val quebrada = object : InputStream() {
            override fun read(): Int = throw IOException("falhou")
        }

        assertTrue(storage.salvar { quebrada }.isFailure)
        assertTrue(storage.salvar { null }.isFailure)
        assertTrue(storage.salvar { ByteArrayInputStream(ByteArray(0)) }.isFailure)
        assertTrue(diretorio.listFiles().isNullOrEmpty())
    }

    @Test
    fun foto_naoAcessaArquivosForaDaPasta() = runBlocking {
        val fora = pasta.newFile("segredo.txt")
        val storage = FotoStorage(File(pasta.root, "fotos").apply { mkdirs() })

        assertNull(storage.arquivo("../segredo.txt"))
        storage.apagar("../segredo.txt")
        assertTrue(fora.exists())
    }
}
