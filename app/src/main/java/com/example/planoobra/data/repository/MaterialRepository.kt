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
import com.example.planoobra.models.MOVIMENTACAO_ENTRADA
import com.example.planoobra.models.MOVIMENTACAO_SAIDA
import com.example.planoobra.models.PedidoMaterial
import com.example.planoobra.models.STATUS_EM_ESTOQUE
import com.example.planoobra.models.ehItemDeEstoque
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface MaterialRepository {
    fun observarTodos(): Flow<List<PedidoMaterial>>
    fun observarPorObra(obraId: String): Flow<List<PedidoMaterial>>
    fun observarEntidades(): Flow<List<MaterialEntity>>
    fun observarMovimentacoes(): Flow<List<MovimentacaoEstoqueEntity>>
    fun observarEntidadesPorObra(obraId: String): Flow<List<MaterialEntity>>
    fun observarMovimentacoesPorObra(obraId: String): Flow<List<MovimentacaoEstoqueEntity>>
    suspend fun salvarMaterial(material: MaterialEntity): Result<MaterialEntity>
    suspend fun salvarPedido(pedido: PedidoMaterial): Result<PedidoMaterial>
    suspend fun registrarMovimentacao(movimentacao: MovimentacaoEstoqueEntity): Result<MovimentacaoEstoqueEntity>
    suspend fun receberPedido(pedidoId: String, responsavel: String): Result<Unit>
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
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured },
    // No app é a transação do Room; nos testes roda direto
    private val emTransacao: suspend (suspend () -> Unit) -> Unit = { bloco -> bloco() }
) : MaterialRepository {

    // Evita que dois toques seguidos leiam o mesmo saldo antigo
    private val estoqueMutex = Mutex()

    override fun observarTodos(): Flow<List<PedidoMaterial>> =
        materialDao.observarTodos().map { lista -> lista.map { it.toModel() } }

    override fun observarPorObra(obraId: String): Flow<List<PedidoMaterial>> =
        materialDao.observarPorObra(obraId).map { lista -> lista.map { it.toModel() } }

    override fun observarEntidades(): Flow<List<MaterialEntity>> =
        materialDao.observarTodos()

    override fun observarMovimentacoes(): Flow<List<MovimentacaoEstoqueEntity>> =
        movimentacaoDao.observarTodas()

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
    ): Result<MovimentacaoEstoqueEntity> = runCatching {
        var salva = movimentacao
        estoqueMutex.withLock {
            emTransacao { salva = aplicarMovimentacao(movimentacao) }
        }
        enviarEstoqueSeOnline()
        salva
    }

    /**
     * Dá entrada no estoque com a quantidade do pedido e marca o pedido como "Atendido".
     * O id da movimentação vem do pedido, então receber duas vezes não dobra o saldo.
     */
    override suspend fun receberPedido(pedidoId: String, responsavel: String): Result<Unit> = runCatching {
        estoqueMutex.withLock {
            emTransacao {
                val pedido = requireNotNull(materialDao.buscarPorId(pedidoId)) {
                    "Pedido não encontrado."
                }
                require(!pedido.ehItemDeEstoque) { "Este item já está no estoque." }
                require(pedido.status != "Cancelado") { "Pedido cancelado não pode ser recebido." }

                val movimentacaoId = "mov_receb_$pedidoId"
                if (movimentacaoDao.buscarPorId(movimentacaoId) == null) {
                    val item = buscarItemEquivalente(pedido) ?: MaterialEntity(
                        id = SyncQueueHelper.gerarId("est"),
                        obraId = pedido.obraId,
                        item = pedido.item,
                        quantidade = 0.0,
                        unidade = pedido.unidade,
                        status = STATUS_EM_ESTOQUE
                    ).also { gravarEEnfileirar(it) }
                    aplicarMovimentacao(
                        MovimentacaoEstoqueEntity(
                            id = movimentacaoId,
                            materialId = item.id,
                            obraId = item.obraId,
                            tipo = MOVIMENTACAO_ENTRADA,
                            quantidade = pedido.quantidade,
                            responsavel = responsavel,
                            observacao = "Recebimento de pedido"
                        )
                    )
                }
                gravarEEnfileirar(
                    pedido.copy(status = "Atendido", atualizadoEm = System.currentTimeMillis())
                )
            }
        }
        enviarEstoqueSeOnline()
    }

    private suspend fun buscarItemEquivalente(pedido: MaterialEntity): MaterialEntity? =
        materialDao.observarPorObra(pedido.obraId).first().firstOrNull {
            it.ehItemDeEstoque &&
                it.item.trim().equals(pedido.item.trim(), ignoreCase = true) &&
                it.unidade.trim().equals(pedido.unidade.trim(), ignoreCase = true)
        }

    private suspend fun aplicarMovimentacao(
        movimentacao: MovimentacaoEstoqueEntity
    ): MovimentacaoEstoqueEntity {
        val id = movimentacao.id.ifBlank { SyncQueueHelper.gerarId("mov") }
        movimentacaoDao.buscarPorId(id)?.let { return it }

        val ehSaida = movimentacao.tipo.equals(MOVIMENTACAO_SAIDA, ignoreCase = true)
        require(ehSaida || movimentacao.tipo.equals(MOVIMENTACAO_ENTRADA, ignoreCase = true)) {
            "Tipo de movimentação inválido."
        }
        require(movimentacao.quantidade.isFinite() && movimentacao.quantidade > 0) {
            "Informe uma quantidade maior que zero."
        }
        val material = requireNotNull(materialDao.buscarPorId(movimentacao.materialId)) {
            "Material não encontrado no estoque."
        }
        require(!ehSaida || movimentacao.quantidade <= material.quantidade) {
            "Saldo insuficiente para esta saída."
        }

        val delta = if (ehSaida) -movimentacao.quantidade else movimentacao.quantidade
        val agora = movimentacao.dataHora.takeIf { it > 0L } ?: System.currentTimeMillis()
        gravarEEnfileirar(
            material.copy(
                // Três casas: evita saldos como 0,30000000000000004
                quantidade = Math.round((material.quantidade + delta) * 1000) / 1000.0,
                atualizadoEm = System.currentTimeMillis()
            )
        )

        val normalizada = movimentacao.copy(id = id, obraId = material.obraId, dataHora = agora)
        movimentacaoDao.salvar(normalizada)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.MOVIMENTACAO_ESTOQUE,
            registroId = id,
            obraId = normalizada.obraId,
            payload = normalizada.toDto()
        )
        return normalizada
    }

    private suspend fun gravarEEnfileirar(material: MaterialEntity) {
        materialDao.salvar(material)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.MATERIAL,
            registroId = material.id,
            obraId = material.obraId,
            payload = material.toDto()
        )
    }

    private suspend fun enviarEstoqueSeOnline() {
        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            if (enviarPendenciasMateriais().isSuccess) {
                enviarPendenciasMovimentacoes()
            }
        }
    }

    override suspend fun excluirMaterial(materialId: String): Result<Unit> = runCatching {
        estoqueMutex.withLock {
            emTransacao {
                val obraId = materialDao.buscarPorId(materialId)?.obraId
                materialDao.excluirPorId(materialId)
                // As movimentações somem junto (CASCADE). Sem isto, a fila tentaria
                // enviar movimentações de um material que não existe mais.
                syncDao.listarPorEntidade(SyncEntityType.MOVIMENTACAO_ESTOQUE.wireName)
                    .filter {
                        SyncQueueHelper.gson
                            .fromJson(it.payloadJson, MovimentacaoEstoqueDto::class.java)
                            ?.materialId == materialId
                    }
                    .forEach { syncDao.removerPorId(it.id) }
                SyncQueueHelper.enfileirarDelete(
                    syncDao = syncDao,
                    entidade = SyncEntityType.MATERIAL,
                    registroId = materialId,
                    obraId = obraId
                )
            }
        }
        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasMateriais()
        }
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
