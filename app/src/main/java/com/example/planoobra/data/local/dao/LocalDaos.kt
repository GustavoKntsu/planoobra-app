package com.example.planoobra.data.local.dao

import androidx.room.Insert
import androidx.room.OnConflictStrategy
import com.example.planoobra.data.local.entity.ObraFuncionarioEntity
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.planoobra.data.local.entity.EventoHistoricoEntity
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.local.entity.ObraFotoEntity
import com.example.planoobra.data.local.entity.OcorrenciaEntity
import com.example.planoobra.data.local.entity.SyncOperationEntity
import com.example.planoobra.data.local.entity.TarefaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ObraDao {
    @Query("SELECT * FROM obras ORDER BY titulo")
    fun observarTodas(): Flow<List<ObraEntity>>

    @Query("SELECT * FROM obras ORDER BY titulo")
    suspend fun listarTodas(): List<ObraEntity>

    @Query("SELECT * FROM obras WHERE id = :id")
    suspend fun buscarPorId(id: String): ObraEntity?

    @Upsert
    suspend fun salvar(obra: ObraEntity)

    @Upsert
    suspend fun salvarTodas(obras: List<ObraEntity>)

    @Query("DELETE FROM obras WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface FuncionarioDao {
    @Query("SELECT * FROM funcionarios ORDER BY nome")
    fun observarTodos(): Flow<List<FuncionarioEntity>>

    @Query("SELECT * FROM funcionarios WHERE obra_id = :obraId ORDER BY nome")
    fun observarPorObra(obraId: String): Flow<List<FuncionarioEntity>>

    @Query("SELECT * FROM funcionarios ORDER BY nome")
    suspend fun listarTodos(): List<FuncionarioEntity>

    @Query("SELECT * FROM funcionarios WHERE id = :id")
    suspend fun buscarPorId(id: String): FuncionarioEntity?

    @Upsert
    suspend fun salvar(funcionario: FuncionarioEntity)

    @Upsert
    suspend fun salvarTodos(funcionarios: List<FuncionarioEntity>)

    @Query("DELETE FROM funcionarios WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface MaterialDao {
    @Query("SELECT * FROM materiais ORDER BY item")
    fun observarTodos(): Flow<List<MaterialEntity>>

    @Query("SELECT * FROM materiais WHERE obra_id = :obraId ORDER BY item")
    fun observarPorObra(obraId: String): Flow<List<MaterialEntity>>

    @Query("SELECT * FROM materiais WHERE id = :id")
    suspend fun buscarPorId(id: String): MaterialEntity?

    @Upsert
    suspend fun salvar(material: MaterialEntity)

    @Upsert
    suspend fun salvarTodos(materiais: List<MaterialEntity>)

    @Query("DELETE FROM materiais WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface MovimentacaoEstoqueDao {
    @Query("SELECT * FROM movimentacoes_estoque ORDER BY data_hora DESC")
    fun observarTodas(): Flow<List<MovimentacaoEstoqueEntity>>

    @Query("SELECT * FROM movimentacoes_estoque WHERE obra_id = :obraId ORDER BY data_hora DESC")
    fun observarPorObra(obraId: String): Flow<List<MovimentacaoEstoqueEntity>>

    @Query("SELECT * FROM movimentacoes_estoque WHERE id = :id")
    suspend fun buscarPorId(id: String): MovimentacaoEstoqueEntity?

    @Upsert
    suspend fun salvar(movimentacao: MovimentacaoEstoqueEntity)

    @Upsert
    suspend fun salvarTodas(movimentacoes: List<MovimentacaoEstoqueEntity>)

    @Query("DELETE FROM movimentacoes_estoque WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface TarefaDao {
    @Query("SELECT * FROM tarefas ORDER BY atualizado_em DESC")
    fun observarTodas(): Flow<List<TarefaEntity>>

    @Query("SELECT * FROM tarefas WHERE obra_id = :obraId ORDER BY titulo")
    fun observarPorObra(obraId: String): Flow<List<TarefaEntity>>

    @Query("SELECT * FROM tarefas WHERE id = :id")
    suspend fun buscarPorId(id: String): TarefaEntity?

    @Upsert
    suspend fun salvar(tarefa: TarefaEntity)

    @Upsert
    suspend fun salvarTodas(tarefas: List<TarefaEntity>)

    @Query("DELETE FROM tarefas WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface OcorrenciaDao {
    @Query("SELECT * FROM ocorrencias ORDER BY atualizado_em DESC")
    fun observarTodas(): Flow<List<OcorrenciaEntity>>

    @Query("SELECT * FROM ocorrencias WHERE obra_id = :obraId ORDER BY atualizado_em DESC")
    fun observarPorObra(obraId: String): Flow<List<OcorrenciaEntity>>

    @Query("SELECT * FROM ocorrencias WHERE id = :id")
    suspend fun buscarPorId(id: String): OcorrenciaEntity?

    @Upsert
    suspend fun salvar(ocorrencia: OcorrenciaEntity)

    @Upsert
    suspend fun salvarTodas(ocorrencias: List<OcorrenciaEntity>)

    @Query("DELETE FROM ocorrencias WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface EventoHistoricoDao {
    @Query("SELECT * FROM historico_eventos ORDER BY data_hora DESC")
    fun observarTodos(): Flow<List<EventoHistoricoEntity>>

    @Query("SELECT * FROM historico_eventos WHERE obra_id = :obraId ORDER BY data_hora DESC")
    fun observarPorObra(obraId: String): Flow<List<EventoHistoricoEntity>>

    @Query("SELECT * FROM historico_eventos WHERE id = :id")
    suspend fun buscarPorId(id: String): EventoHistoricoEntity?

    @Upsert
    suspend fun salvar(evento: EventoHistoricoEntity)

    @Upsert
    suspend fun salvarTodas(eventos: List<EventoHistoricoEntity>)

    @Query("DELETE FROM historico_eventos WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface SyncOperationDao {
    @Query("SELECT COUNT(*) FROM fila_sincronizacao")
    fun observarQuantidadePendente(): Flow<Int>

    @Query("SELECT * FROM fila_sincronizacao ORDER BY criado_em ASC")
    fun observarTodas(): Flow<List<SyncOperationEntity>>

    @Query("SELECT * FROM fila_sincronizacao WHERE entidade = :entidade ORDER BY criado_em ASC")
    suspend fun listarPorEntidade(entidade: String): List<SyncOperationEntity>

    @Query("SELECT * FROM fila_sincronizacao ORDER BY criado_em ASC")
    suspend fun listarTodas(): List<SyncOperationEntity>

    @Query("SELECT registro_id FROM fila_sincronizacao WHERE entidade = :entidade")
    suspend fun listarRegistroIdsPendentes(entidade: String): List<String>

    @Upsert
    suspend fun enfileirar(operacao: SyncOperationEntity)

    @Query("DELETE FROM fila_sincronizacao WHERE id = :id")
    suspend fun removerPorId(id: String)

    @Query("UPDATE fila_sincronizacao SET tentativas = tentativas + 1, ultimo_erro = :erro, atualizado_em = :agora WHERE id = :id")
    suspend fun registrarFalha(id: String, erro: String, agora: Long = System.currentTimeMillis())

    @Query("DELETE FROM fila_sincronizacao")
    suspend fun limparTudo()
}

@Dao
interface ObraFotoDao {
    @Query("SELECT * FROM obra_fotos")
    fun observarTodas(): Flow<List<ObraFotoEntity>>

    @Query("SELECT * FROM obra_fotos WHERE obra_id = :obraId")
    suspend fun buscarPorObra(obraId: String): ObraFotoEntity?

    @Upsert
    suspend fun salvar(foto: ObraFotoEntity)

    @Query("DELETE FROM obra_fotos WHERE obra_id = :obraId")
    suspend fun excluirPorObra(obraId: String)
}

@Dao
interface ObraFuncionarioDao {
    @Query("SELECT * FROM obra_funcionarios")
    fun observarTodos(): Flow<List<ObraFuncionarioEntity>>

    @Query("SELECT * FROM obra_funcionarios")
    suspend fun listarTodos(): List<ObraFuncionarioEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserir(vinculo: ObraFuncionarioEntity)

    @Query("DELETE FROM obra_funcionarios WHERE obra_id = :obraId AND funcionario_id = :funcionarioId")
    suspend fun excluir(obraId: String, funcionarioId: String)
}
