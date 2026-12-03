package com.example.planoobra.data.repository

import com.example.planoobra.data.local.dao.MaterialDao
import com.example.planoobra.data.local.dao.MovimentacaoEstoqueDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.mapper.toDto
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.dto.MaterialDto
import com.example.planoobra.data.network.dto.MovimentacaoEstoqueDto
import com.example.planoobra.data.sync.ConnectivityMonitor
import com.example.planoobra.data.sync.SyncEntityType
import com.example.planoobra.data.sync.SyncOperationType
import com.example.planoobra.data.sync.SyncQueueHelper
import com.example.planoobra.models.PedidoMaterial
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface MaterialRepository {
    fun observarTodos(): Flow<List<PedidoMaterial>>
    fun observarPorObra(obraId: String): Flow<List<PedidoMaterial>>
    fun observarEntidadesPorObra(obraId: String): Flow<List<MaterialEntity>>
    fun observarMovimentacoesPorObra(obraId: String): Flow<List<MovimentacaoEstoqueEntity>>
    suspend fun salvarMaterial(material: MaterialEntity): Result<MaterialEntity>
    suspend fun salvarPedido(pedido: PedidoMaterial): Result<PedidoMaterial>
    suspend fun registrarMovimentacao(movimentacao: MovimentacaoEstoqueEntity): Result<MovimentacaoEstoqueEntity>
    suspend fun excluirMaterial(materialId: String): Result<Unit>
    suspend fun sincronizar(obraId: String? = null): Result<Unit>
    suspend fun sincronizarMovimentacoes(obraId: String): Result<Unit>
}

class OfflineFirstMaterialRepository(
    private val materialDao: MaterialDao,
    private val movimentacaoDao: MovimentacaoEstoqueDao,
    private val syncDao: SyncOperationDao,
    private val network: ConstrutoraNetworkDataSource,
    private val connectivityMonitor: ConnectivityMonitor,
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured }
) : MaterialRepository {

    override fun observarTodos(): Flow<List<PedidoMaterial>> =
        materialDao.observarTodos().map { lista -> lista.map { it.toModel() } }

    override fun observarPorObra(obraId: String): Flow<List<PedidoMaterial>> =
        materialDao.observarPorObra(obraId).map { lista -> lista.map { it.toModel() } }

    override fun observarEntidadesPorObra(obraId: String): Flow<List<MaterialEntity>> =
        materialDao.observarPorObra(obraId)

    override fun observarMovimentacoesPorObra(obraId: String): Flow<List<MovimentacaoEstoqueEntity>> =
        movimentacaoDao.observarPorObra(obraId)

    override suspend fun salvarMaterial(material: MaterialEntity): Result<MaterialEntity> {
        val id = material.id.ifBlank { SyncQueueHelper.gerarId("mat") }
        val entidade = material.copy(
            id = id,
            atualizadoEm = System.currentTimeMillis()
        )

        materialDao.salvar(entidade)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.MATERIAL,
            registroId = id,
            obraId = entidade.obraId,
            payload = entidade.toDto()
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasMateriais()
        }
        return Result.success(entidade)
    }

    override suspend fun salvarPedido(pedido: PedidoMaterial): Result<PedidoMaterial> {
        val id = pedido.id.ifBlank { SyncQueueHelper.gerarId("mat") }
        val normalizado = pedido.copy(id = id)
        val existente = materialDao.buscarPorId(id)
        val entidade = normalizado.toEntity(
            quantidadeMinima = existente?.quantidadeMinima ?: 0.0,
            fotoUrl = existente?.fotoUrl ?: "",
            atualizadoEm = System.currentTimeMillis()
        )
        salvarMaterial(entidade)
        return Result.success(normalizado)
    }

    override suspend fun registrarMovimentacao(
        movimentacao: MovimentacaoEstoqueEntity
    ): Result<MovimentacaoEstoqueEntity> {
        val id = movimentacao.id.ifBlank { SyncQueueHelper.gerarId("mov") }
        val agora = movimentacao.dataHora.takeIf { it > 0L } ?: System.currentTimeMillis()
        val movNormalizada = movimentacao.copy(id = id, dataHora = agora)

        val materialAtual = materialDao.buscarPorId(movNormalizada.materialId)
        if (materialAtual != null) {
            val delta = if (movNormalizada.tipo.equals("SAIDA", ignoreCase = true)) {
                -movNormalizada.quantidade
            } else {
                movNormalizada.quantidade
            }
            val novoSaldo = (materialAtual.quantidade + delta).coerceAtLeast(0.0)
            val materialAtualizado = materialAtual.copy(
                quantidade = novoSaldo,
                atualizadoEm = agora
            )
            materialDao.salvar(materialAtualizado)
            SyncQueueHelper.enfileirarUpsert(
                syncDao = syncDao,
                entidade = SyncEntityType.MATERIAL,
                registroId = materialAtualizado.id,
                obraId = materialAtualizado.obraId,
                payload = materialAtualizado.toDto()
            )
        }

        movimentacaoDao.salvar(movNormalizada)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.MOVIMENTACAO_ESTOQUE,
            registroId = id,
            obraId = movNormalizada.obraId,
            payload = movNormalizada.toDto()
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            val matPush = enviarPendenciasMateriais()
            if (matPush.isSuccess) {
                enviarPendenciasMovimentacoes()
            }
        }
        return Result.success(movNormalizada)
    }

    override suspend fun excluirMaterial(materialId: String): Result<Unit> {
        val obraId = materialDao.buscarPorId(materialId)?.obraId
        materialDao.excluirPorId(materialId)
        SyncQueueHelper.enfileirarDelete(
            syncDao = syncDao,
            entidade = SyncEntityType.MATERIAL,
            registroId = materialId,
            obraId = obraId
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasMateriais()
        }
        return Result.success(Unit)
    }

    override suspend fun sincronizar(obraId: String?): Result<Unit> {
        if (!connectivityMonitor.isCurrentlyOnline() || !apiConfiguredProvider()) {
            return Result.success(Unit)
        }
        val pushResult = enviarPendenciasMateriais()
        if (pushResult.isFailure) return pushResult

        val pullMateriais = runCatching {
            val remotos = network.buscarMateriais(obraId).map { it.toEntity() }
            val pendentes = syncDao.listarRegistroIdsPendentes(SyncEntityType.MATERIAL.wireName).toSet()
            SyncQueueHelper.mesclarLww(
                remotos = remotos,
                idsPendentes = pendentes,
                obterId = { it.id },
                obterAtualizadoEm = { it.atualizadoEm },
                buscarAtualizadoEmLocal = { id -> materialDao.buscarPorId(id)?.atualizadoEm },
                salvarTodos = { materialDao.salvarTodos(it) }
            )
        }
        if (pullMateriais.isFailure) return pullMateriais

        if (!obraId.isNullOrBlank()) {
            return sincronizarMovimentacoes(obraId)
        }
        return enviarPendenciasMovimentacoes()
    }

    override suspend fun sincronizarMovimentacoes(obraId: String): Result<Unit> {
        if (!connectivityMonitor.isCurrentlyOnline() || !apiConfiguredProvider()) {
            return Result.success(Unit)
        }
        val pushResult = enviarPendenciasMovimentacoes()
        if (pushResult.isFailure) return pushResult

        return runCatching {
            val remotos = network.buscarMovimentacoesPorObra(obraId).map { it.toEntity() }
            val pendentes = syncDao
                .listarRegistroIdsPendentes(SyncEntityType.MOVIMENTACAO_ESTOQUE.wireName)
                .toSet()
            SyncQueueHelper.mesclarLww(
                remotos = remotos,
                idsPendentes = pendentes,
                obterId = { it.id },
                obterAtualizadoEm = { it.dataHora },
                buscarAtualizadoEmLocal = { id -> movimentacaoDao.buscarPorId(id)?.dataHora },
                salvarTodos = { movimentacaoDao.salvarTodas(it) }
            )
        }
    }

    private suspend fun enviarPendenciasMateriais(): Result<Unit> =
        SyncQueueHelper.enviarPendencias(syncDao, SyncEntityType.MATERIAL) { op ->
            when (op.operacao) {
                SyncOperationType.UPSERT.wireName -> {
                    val dto = SyncQueueHelper.gson.fromJson(op.payloadJson, MaterialDto::class.java)
                    network.enviarMaterial(dto)
                }
                SyncOperationType.DELETE.wireName -> {
                    network.removerMaterial(op.registroId)
                }
            }
        }

    private suspend fun enviarPendenciasMovimentacoes(): Result<Unit> =
        SyncQueueHelper.enviarPendencias(syncDao, SyncEntityType.MOVIMENTACAO_ESTOQUE) { op ->
            if (op.operacao == SyncOperationType.UPSERT.wireName) {
                val dto = SyncQueueHelper.gson.fromJson(op.payloadJson, MovimentacaoEstoqueDto::class.java)
                network.enviarMovimentacaoEstoque(dto)
            }
        }
}
