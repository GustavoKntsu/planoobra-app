package com.example.planoobra.data

import com.example.planoobra.data.local.dao.EventoHistoricoDao
import com.example.planoobra.data.local.dao.FuncionarioDao
import com.example.planoobra.data.local.dao.MaterialDao
import com.example.planoobra.data.local.dao.MovimentacaoEstoqueDao
import com.example.planoobra.data.local.dao.ObraDao
import com.example.planoobra.data.local.dao.OcorrenciaDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.local.dao.TarefaDao
import com.example.planoobra.data.local.entity.EventoHistoricoEntity
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.local.entity.OcorrenciaEntity
import com.example.planoobra.data.local.entity.SyncOperationEntity
import com.example.planoobra.data.local.entity.TarefaEntity
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.dto.EventoHistoricoDto
import com.example.planoobra.data.network.dto.FuncionarioDto
import com.example.planoobra.data.network.dto.MaterialDto
import com.example.planoobra.data.network.dto.MovimentacaoEstoqueDto
import com.example.planoobra.data.network.dto.ObraDto
import com.example.planoobra.data.network.dto.OcorrenciaDto
import com.example.planoobra.data.network.dto.TarefaDto
import com.example.planoobra.data.sync.ConnectivityMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

class FakeConnectivityMonitor(inicialOnline: Boolean = false) : ConnectivityMonitor {
    private val _isOnline = MutableStateFlow(inicialOnline)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()
    override fun isCurrentlyOnline(): Boolean = _isOnline.value

    fun setOnline(online: Boolean) {
        _isOnline.value = online
    }
}

class FakeObraDao : ObraDao {
    private val store = MutableStateFlow<Map<String, ObraEntity>>(emptyMap())

    override fun observarTodas(): Flow<List<ObraEntity>> =
        store.map { it.values.sortedBy { o -> o.titulo } }

    override suspend fun listarTodas(): List<ObraEntity> =
        store.value.values.sortedBy { it.titulo }

    override suspend fun buscarPorId(id: String): ObraEntity? = store.value[id]

    override suspend fun salvar(obra: ObraEntity) {
        store.value = store.value + (obra.id to obra)
    }

    override suspend fun salvarTodas(obras: List<ObraEntity>) {
        store.value = store.value + obras.associateBy { it.id }
    }

    override suspend fun excluirPorId(id: String) {
        store.value = store.value - id
    }
}

class FakeFuncionarioDao : FuncionarioDao {
    private val store = MutableStateFlow<Map<String, FuncionarioEntity>>(emptyMap())

    override fun observarTodos(): Flow<List<FuncionarioEntity>> =
        store.map { it.values.sortedBy { f -> f.nome } }

    override fun observarPorObra(obraId: String): Flow<List<FuncionarioEntity>> =
        store.map { it.values.filter { f -> f.obraId == obraId }.sortedBy { f -> f.nome } }

    override suspend fun listarTodos(): List<FuncionarioEntity> =
        store.value.values.sortedBy { it.nome }

    override suspend fun buscarPorId(id: String): FuncionarioEntity? = store.value[id]

    override suspend fun salvar(funcionario: FuncionarioEntity) {
        store.value = store.value + (funcionario.id to funcionario)
    }

    override suspend fun salvarTodos(funcionarios: List<FuncionarioEntity>) {
        store.value = store.value + funcionarios.associateBy { it.id }
    }

    override suspend fun excluirPorId(id: String) {
        store.value = store.value - id
    }
}

class FakeMaterialDao : MaterialDao {
    private val store = MutableStateFlow<Map<String, MaterialEntity>>(emptyMap())

    override fun observarTodos(): Flow<List<MaterialEntity>> =
        store.map { it.values.sortedBy { m -> m.item } }

    override fun observarPorObra(obraId: String): Flow<List<MaterialEntity>> =
        store.map { it.values.filter { m -> m.obraId == obraId }.sortedBy { m -> m.item } }

    override suspend fun buscarPorId(id: String): MaterialEntity? = store.value[id]

    override suspend fun salvar(material: MaterialEntity) {
        store.value = store.value + (material.id to material)
    }

    override suspend fun salvarTodos(materiais: List<MaterialEntity>) {
        store.value = store.value + materiais.associateBy { it.id }
    }

    override suspend fun excluirPorId(id: String) {
        store.value = store.value - id
    }
}

class FakeMovimentacaoEstoqueDao : MovimentacaoEstoqueDao {
    private val store = MutableStateFlow<Map<String, MovimentacaoEstoqueEntity>>(emptyMap())

    override fun observarTodas(): Flow<List<MovimentacaoEstoqueEntity>> =
        store.map { it.values.sortedByDescending { m -> m.dataHora } }

    override fun observarPorObra(obraId: String): Flow<List<MovimentacaoEstoqueEntity>> =
        store.map { it.values.filter { m -> m.obraId == obraId }.sortedByDescending { m -> m.dataHora } }

    override suspend fun buscarPorId(id: String): MovimentacaoEstoqueEntity? = store.value[id]

    override suspend fun salvar(movimentacao: MovimentacaoEstoqueEntity) {
        store.value = store.value + (movimentacao.id to movimentacao)
    }

    override suspend fun salvarTodas(movimentacoes: List<MovimentacaoEstoqueEntity>) {
        store.value = store.value + movimentacoes.associateBy { it.id }
    }

    override suspend fun excluirPorId(id: String) {
        store.value = store.value - id
    }
}

class FakeTarefaDao : TarefaDao {
    private val store = MutableStateFlow<Map<String, TarefaEntity>>(emptyMap())

    override fun observarTodas(): Flow<List<TarefaEntity>> =
        store.map { it.values.sortedByDescending { t -> t.atualizadoEm } }

    override fun observarPorObra(obraId: String): Flow<List<TarefaEntity>> =
        store.map { it.values.filter { t -> t.obraId == obraId }.sortedBy { t -> t.titulo } }

    override suspend fun buscarPorId(id: String): TarefaEntity? = store.value[id]

    override suspend fun salvar(tarefa: TarefaEntity) {
        store.value = store.value + (tarefa.id to tarefa)
    }

    override suspend fun salvarTodas(tarefas: List<TarefaEntity>) {
        store.value = store.value + tarefas.associateBy { it.id }
    }

    override suspend fun excluirPorId(id: String) {
        store.value = store.value - id
    }
}

class FakeOcorrenciaDao : OcorrenciaDao {
    private val store = MutableStateFlow<Map<String, OcorrenciaEntity>>(emptyMap())

    override fun observarTodas(): Flow<List<OcorrenciaEntity>> =
        store.map { it.values.sortedByDescending { o -> o.atualizadoEm } }

    override fun observarPorObra(obraId: String): Flow<List<OcorrenciaEntity>> =
        store.map { it.values.filter { o -> o.obraId == obraId }.sortedByDescending { o -> o.atualizadoEm } }

    override suspend fun buscarPorId(id: String): OcorrenciaEntity? = store.value[id]

    override suspend fun salvar(ocorrencia: OcorrenciaEntity) {
        store.value = store.value + (ocorrencia.id to ocorrencia)
    }

    override suspend fun salvarTodas(ocorrencias: List<OcorrenciaEntity>) {
        store.value = store.value + ocorrencias.associateBy { it.id }
    }

    override suspend fun excluirPorId(id: String) {
        store.value = store.value - id
    }
}

class FakeEventoHistoricoDao : EventoHistoricoDao {
    private val store = MutableStateFlow<Map<String, EventoHistoricoEntity>>(emptyMap())

    override fun observarTodos(): Flow<List<EventoHistoricoEntity>> =
        store.map { it.values.sortedByDescending { e -> e.dataHora } }

    override fun observarPorObra(obraId: String): Flow<List<EventoHistoricoEntity>> =
        store.map { it.values.filter { e -> e.obraId == obraId }.sortedByDescending { e -> e.dataHora } }

    override suspend fun buscarPorId(id: String): EventoHistoricoEntity? = store.value[id]

    override suspend fun salvar(evento: EventoHistoricoEntity) {
        store.value = store.value + (evento.id to evento)
    }

    override suspend fun salvarTodas(eventos: List<EventoHistoricoEntity>) {
        store.value = store.value + eventos.associateBy { it.id }
    }

    override suspend fun excluirPorId(id: String) {
        store.value = store.value - id
    }
}

class FakeSyncOperationDao : SyncOperationDao {
    private val store = MutableStateFlow<Map<String, SyncOperationEntity>>(emptyMap())

    override fun observarQuantidadePendente(): Flow<Int> = store.map { it.size }

    override fun observarTodas(): Flow<List<SyncOperationEntity>> =
        store.map { it.values.sortedBy { op -> op.criadoEm } }

    override suspend fun listarPorEntidade(entidade: String): List<SyncOperationEntity> =
        store.value.values.filter { it.entidade == entidade }.sortedBy { it.criadoEm }

    override suspend fun listarTodas(): List<SyncOperationEntity> =
        store.value.values.sortedBy { it.criadoEm }

    override suspend fun listarRegistroIdsPendentes(entidade: String): List<String> =
        store.value.values.filter { it.entidade == entidade }.map { it.registroId }

    override suspend fun enfileirar(operacao: SyncOperationEntity) {
        store.value = store.value + (operacao.id to operacao)
    }

    override suspend fun removerPorId(id: String) {
        store.value = store.value - id
    }

    override suspend fun registrarFalha(id: String, erro: String, agora: Long) {
        val atual = store.value[id] ?: return
        store.value = store.value + (
            id to atual.copy(
                tentativas = atual.tentativas + 1,
                ultimoErro = erro,
                atualizadoEm = agora
            )
        )
    }

    override suspend fun limparTudo() {
        store.value = emptyMap()
    }
}

class FakeConstrutoraNetworkDataSource : ConstrutoraNetworkDataSource {
    var simularErroRede: Boolean = false
    val ordemChamadas = mutableListOf<String>()

    val obrasRemotas = linkedMapOf<String, ObraDto>()
    val funcionariosRemotos = linkedMapOf<String, FuncionarioDto>()
    val materiaisRemotos = linkedMapOf<String, MaterialDto>()
    val movimentacoesRemotas = linkedMapOf<String, MovimentacaoEstoqueDto>()
    val tarefasRemotas = linkedMapOf<String, TarefaDto>()
    val ocorrenciasRemotas = linkedMapOf<String, OcorrenciaDto>()
    val historicoRemoto = linkedMapOf<String, EventoHistoricoDto>()

    private fun checarRede() {
        if (simularErroRede) throw IOException("Sem conexão com o servidor")
    }

    override suspend fun buscarObras(): List<ObraDto> {
        checarRede()
        return obrasRemotas.values.toList()
    }

    override suspend fun enviarObra(obra: ObraDto): ObraDto {
        checarRede()
        ordemChamadas += "OBRA:${obra.id}"
        obrasRemotas[obra.id] = obra
        return obra
    }

    override suspend fun atualizarStatusObra(obraId: String, novoStatus: String): ObraDto? {
        checarRede()
        val atual = obrasRemotas[obraId]?.copy(status = novoStatus) ?: return null
        obrasRemotas[obraId] = atual
        return atual
    }

    override suspend fun removerObra(obraId: String) {
        checarRede()
        ordemChamadas += "DELETE_OBRA:$obraId"
        obrasRemotas.remove(obraId)
    }

    override suspend fun buscarFuncionarios(obraId: String?): List<FuncionarioDto> {
        checarRede()
        return funcionariosRemotos.values.filter { obraId == null || it.obraId == obraId }
    }

    override suspend fun enviarFuncionario(funcionario: FuncionarioDto): FuncionarioDto {
        checarRede()
        ordemChamadas += "FUNCIONARIO:${funcionario.id}"
        funcionariosRemotos[funcionario.id] = funcionario
        return funcionario
    }

    override suspend fun atualizarPresencaOuAlocacao(
        funcionarioId: String,
        obraId: String?,
        statusPresenca: String
    ): FuncionarioDto? {
        checarRede()
        val atual = funcionariosRemotos[funcionarioId]?.copy(
            obraId = obraId,
            statusPresenca = statusPresenca
        ) ?: return null
        funcionariosRemotos[funcionarioId] = atual
        return atual
    }

    override suspend fun removerFuncionario(funcionarioId: String) {
        checarRede()
        funcionariosRemotos.remove(funcionarioId)
    }

    override suspend fun buscarMateriais(obraId: String?): List<MaterialDto> {
        checarRede()
        return materiaisRemotos.values.filter { obraId == null || it.obraId == obraId }
    }

    override suspend fun enviarMaterial(material: MaterialDto): MaterialDto {
        checarRede()
        ordemChamadas += "MATERIAL:${material.id}"
        materiaisRemotos[material.id] = material
        return material
    }

    override suspend fun atualizarSaldoMaterial(
        materialId: String,
        novaQuantidade: Double,
        novoStatus: String
    ): MaterialDto? {
        checarRede()
        val atual = materiaisRemotos[materialId]?.copy(
            quantidade = novaQuantidade,
            status = novoStatus
        ) ?: return null
        materiaisRemotos[materialId] = atual
        return atual
    }

    override suspend fun removerMaterial(materialId: String) {
        checarRede()
        materiaisRemotos.remove(materialId)
    }

    override suspend fun buscarMovimentacoesPorObra(obraId: String): List<MovimentacaoEstoqueDto> {
        checarRede()
        return movimentacoesRemotas.values.filter { it.obraId == obraId }
    }

    override suspend fun enviarMovimentacaoEstoque(movimentacao: MovimentacaoEstoqueDto): MovimentacaoEstoqueDto {
        checarRede()
        ordemChamadas += "MOVIMENTACAO:${movimentacao.id}"
        movimentacoesRemotas[movimentacao.id] = movimentacao
        return movimentacao
    }

    override suspend fun buscarTarefasPorObra(obraId: String): List<TarefaDto> {
        checarRede()
        return tarefasRemotas.values.filter { it.obraId == obraId }
    }

    override suspend fun enviarTarefa(tarefa: TarefaDto): TarefaDto {
        checarRede()
        ordemChamadas += "TAREFA:${tarefa.id}"
        tarefasRemotas[tarefa.id] = tarefa
        return tarefa
    }

    override suspend fun atualizarStatusTarefa(
        tarefaId: String,
        novoStatus: String,
        atualizadoPor: String
    ): TarefaDto? {
        checarRede()
        val atual = tarefasRemotas[tarefaId]?.copy(
            status = novoStatus,
            atualizadoPor = atualizadoPor
        ) ?: return null
        tarefasRemotas[tarefaId] = atual
        return atual
    }

    override suspend fun removerTarefa(tarefaId: String) {
        checarRede()
        tarefasRemotas.remove(tarefaId)
    }

    override suspend fun buscarOcorrenciasPorObra(obraId: String): List<OcorrenciaDto> {
        checarRede()
        return ocorrenciasRemotas.values.filter { it.obraId == obraId }
    }

    override suspend fun enviarOcorrencia(ocorrencia: OcorrenciaDto): OcorrenciaDto {
        checarRede()
        ordemChamadas += "OCORRENCIA:${ocorrencia.id}"
        ocorrenciasRemotas[ocorrencia.id] = ocorrencia
        return ocorrencia
    }

    override suspend fun removerOcorrencia(ocorrenciaId: String) {
        checarRede()
        ocorrenciasRemotas.remove(ocorrenciaId)
    }

    override suspend fun buscarHistoricoPorObra(obraId: String): List<EventoHistoricoDto> {
        checarRede()
        return historicoRemoto.values.filter { it.obraId == obraId }
    }

    override suspend fun enviarEventoHistorico(evento: EventoHistoricoDto): EventoHistoricoDto {
        checarRede()
        ordemChamadas += "HISTORICO:${evento.id}"
        historicoRemoto[evento.id] = evento
        return evento
    }
}
