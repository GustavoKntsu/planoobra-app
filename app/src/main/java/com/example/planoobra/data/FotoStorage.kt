package com.example.planoobra.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/**
 * Guarda as fotos escolhidas pelo usuário dentro da pasta do app. A permissão dada pela galeria
 * é temporária, então a imagem precisa ser copiada. No banco fica apenas o nome do arquivo.
 */
class FotoStorage(
    private val diretorio: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * Copia a imagem e devolve o nome do novo arquivo. O nome nunca se repete, para o Coil
     * não mostrar do cache a foto antiga depois de uma troca.
     */
    suspend fun salvar(abrir: () -> InputStream?): Result<String> = withContext(ioDispatcher) {
        val destino = File(diretorio, "${UUID.randomUUID()}.img")
        try {
            if (!diretorio.isDirectory && !diretorio.mkdirs()) {
                throw IOException("Não foi possível criar a pasta de fotos.")
            }
            val entrada = abrir() ?: throw IOException("Não foi possível abrir a imagem.")
            val copiados = entrada.use { origem ->
                destino.outputStream().use { saida -> origem.copyTo(saida) }
            }
            if (copiados == 0L) throw IOException("A imagem está vazia.")
            Result.success(destino.name)
        } catch (e: IOException) {
            destino.delete()
            Result.failure(e)
        } catch (e: SecurityException) {
            destino.delete()
            Result.failure(e)
        }
    }

    /** Devolve o arquivo da foto, ou `null` se o nome for vazio, inválido ou o arquivo sumiu. */
    fun arquivo(nome: String?): File? = resolver(nome)?.takeIf { it.isFile }

    suspend fun apagar(nome: String?) {
        withContext(ioDispatcher) { resolver(nome)?.delete() }
    }

    // Só aceita nomes simples: um valor vindo da nuvem não pode apontar para fora da pasta
    private fun resolver(nome: String?): File? {
        if (nome.isNullOrBlank() || nome == "." || nome == "..") return null
        if (nome.contains('/') || nome.contains('\\')) return null
        return File(diretorio, nome)
    }
}
