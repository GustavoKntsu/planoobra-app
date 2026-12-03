package com.example.planoobra.data.sync

import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.local.entity.SyncOperationEntity
import com.google.gson.Gson
import java.util.UUID

/**
 * Utilitário interno para padronizar o enfileiramento na Outbox ([SyncOperationDao]),
 * o processamento de pendências e a resolução de conflitos Last-Write-Wins (LWW).
 */
internal object SyncQueueHelper {

    val gson: Gson = Gson()

    fun gerarId(prefixo: String): String =
        "${prefixo}_${UUID.randomUUID().toString().take(8)}"

    fun operationKey(entidade: SyncEntityType, registroId: String): String =
        "${entidade.wireName}:$registroId"

    suspend fun enfileirarUpsert(
        syncDao: SyncOperationDao,
        entidade: SyncEntityType,
        registroId: String,
        obraId: String? = null,
        payload: Any
    ) {
        val agora = System.currentTimeMillis()
        syncDao.enfileirar(
            SyncOperationEntity(
                id = operationKey(entidade, registroId),
                entidade = entidade.wireName,
                registroId = registroId,
                obraId = obraId,
                operacao = SyncOperationType.UPSERT.wireName,
                payloadJson = gson.toJson(payload),
                criadoEm = agora,
                atualizadoEm = agora,
                tentativas = 0,
                ultimoErro = null
            )
        )
    }

    suspend fun enfileirarDelete(
        syncDao: SyncOperationDao,
        entidade: SyncEntityType,
        registroId: String,
        obraId: String? = null
    ) {
        val agora = System.currentTimeMillis()
        syncDao.enfileirar(
            SyncOperationEntity(
                id = operationKey(entidade, registroId),
                entidade = entidade.wireName,
                registroId = registroId,
                obraId = obraId,
                operacao = SyncOperationType.DELETE.wireName,
                payloadJson = "",
                criadoEm = agora,
                atualizadoEm = agora,
                tentativas = 0,
                ultimoErro = null
            )
        )
    }

    /**
     * Envia todas as operações pendentes de uma entidade para a API remota em ordem FIFO.
     * Em caso de falha de rede em uma operação, registra o erro na fila e interrompe
     * o lote atual preservando a ordem para a próxima tentativa.
     */
    suspend fun enviarPendencias(
        syncDao: SyncOperationDao,
        entidade: SyncEntityType,
        executor: suspend (SyncOperationEntity) -> Unit
    ): Result<Unit> {
        val pendentes = syncDao.listarPorEntidade(entidade.wireName)
        for (op in pendentes) {
            try {
                executor(op)
                syncDao.removerPorId(op.id)
            } catch (e: Exception) {
                syncDao.registrarFalha(
                    id = op.id,
                    erro = e.localizedMessage ?: e.javaClass.simpleName
                )
                return Result.failure(e)
            }
        }
        return Result.success(Unit)
    }

    /**
     * Aplica estratégia Last-Write-Wins (LWW) ao mesclar dados remotos no banco local:
     * - Registros com operação pendente na fila local nunca são sobrescritos pela nuvem.
     * - Registros novos ou com `atualizadoEm` remoto >= local são gravados no Room.
     */
    suspend fun <T> mesclarLww(
        remotos: List<T>,
        idsPendentes: Set<String>,
        obterId: (T) -> String,
        obterAtualizadoEm: (T) -> Long,
        buscarAtualizadoEmLocal: suspend (String) -> Long?,
        salvarTodos: suspend (List<T>) -> Unit
    ) {
        if (remotos.isEmpty()) return
        val paraSalvar = ArrayList<T>(remotos.size)
        for (remoto in remotos) {
            val id = obterId(remoto)
            if (id in idsPendentes) continue
            val localAtualizadoEm = buscarAtualizadoEmLocal(id)
            if (localAtualizadoEm == null || obterAtualizadoEm(remoto) >= localAtualizadoEm) {
                paraSalvar.add(remoto)
            }
        }
        if (paraSalvar.isNotEmpty()) {
            salvarTodos(paraSalvar)
        }
    }
}
