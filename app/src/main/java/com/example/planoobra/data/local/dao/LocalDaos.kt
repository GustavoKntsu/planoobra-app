package com.example.planoobra.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.planoobra.data.local.entity.EventoHistoricoEntity
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.local.entity.OcorrenciaEntity
import com.example.planoobra.data.local.entity.TarefaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ObraDao {
    @Query("SELECT * FROM obras ORDER BY titulo")
    fun observarTodas(): Flow<List<ObraEntity>>

    @Query("SELECT * FROM obras WHERE id = :id")
    suspend fun buscarPorId(id: String): ObraEntity?

    @Upsert
    suspend fun salvar(obra: ObraEntity)

    @Query("DELETE FROM obras WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface FuncionarioDao {
    @Query("SELECT * FROM funcionarios ORDER BY nome")
    fun observarTodos(): Flow<List<FuncionarioEntity>>

    @Query("SELECT * FROM funcionarios WHERE obra_id = :obraId ORDER BY nome")
    fun observarPorObra(obraId: String): Flow<List<FuncionarioEntity>>

    @Upsert
    suspend fun salvar(funcionario: FuncionarioEntity)

    @Query("DELETE FROM funcionarios WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface MaterialDao {
    @Query("SELECT * FROM materiais WHERE obra_id = :obraId ORDER BY item")
    fun observarPorObra(obraId: String): Flow<List<MaterialEntity>>

    @Upsert
    suspend fun salvar(material: MaterialEntity)

    @Query("DELETE FROM materiais WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface MovimentacaoEstoqueDao {
    @Query("SELECT * FROM movimentacoes_estoque WHERE obra_id = :obraId ORDER BY data_hora DESC")
    fun observarPorObra(obraId: String): Flow<List<MovimentacaoEstoqueEntity>>

    @Upsert
    suspend fun salvar(movimentacao: MovimentacaoEstoqueEntity)

    @Query("DELETE FROM movimentacoes_estoque WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface TarefaDao {
    @Query("SELECT * FROM tarefas WHERE obra_id = :obraId ORDER BY titulo")
    fun observarPorObra(obraId: String): Flow<List<TarefaEntity>>

    @Upsert
    suspend fun salvar(tarefa: TarefaEntity)

    @Query("DELETE FROM tarefas WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface OcorrenciaDao {
    @Query("SELECT * FROM ocorrencias WHERE obra_id = :obraId ORDER BY atualizado_em DESC")
    fun observarPorObra(obraId: String): Flow<List<OcorrenciaEntity>>

    @Upsert
    suspend fun salvar(ocorrencia: OcorrenciaEntity)

    @Query("DELETE FROM ocorrencias WHERE id = :id")
    suspend fun excluirPorId(id: String)
}

@Dao
interface EventoHistoricoDao {
    @Query("SELECT * FROM historico_eventos WHERE obra_id = :obraId ORDER BY data_hora DESC")
    fun observarPorObra(obraId: String): Flow<List<EventoHistoricoEntity>>

    @Upsert
    suspend fun salvar(evento: EventoHistoricoEntity)

    @Query("DELETE FROM historico_eventos WHERE id = :id")
    suspend fun excluirPorId(id: String)
}
