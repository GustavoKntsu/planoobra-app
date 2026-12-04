package com.example.planoobra.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "obras")
data class ObraEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val descricao: String = "",
    val localizacao: String = "",
    val status: String = "Em andamento",
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "funcionarios",
    foreignKeys = [
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("obra_id")]
)
data class FuncionarioEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "obra_id") val obraId: String? = null,
    val nome: String,
    val funcao: String,
    @ColumnInfo(name = "status_presenca") val statusPresenca: String = "Presente",
    @ColumnInfo(name = "foto_url") val fotoUrl: String = "",
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "materiais",
    foreignKeys = [
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("obra_id")]
)
data class MaterialEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "obra_id") val obraId: String,
    val item: String,
    val quantidade: Double,
    @ColumnInfo(name = "quantidade_minima") val quantidadeMinima: Double = 0.0,
    val unidade: String,
    val urgencia: String = "Normal",
    val status: String = "Aberto",
    @ColumnInfo(name = "foto_url") val fotoUrl: String = "",
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "movimentacoes_estoque",
    foreignKeys = [
        ForeignKey(
            entity = MaterialEntity::class,
            parentColumns = ["id"],
            childColumns = ["material_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("material_id"), Index("obra_id")]
)
data class MovimentacaoEstoqueEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "material_id") val materialId: String,
    @ColumnInfo(name = "obra_id") val obraId: String,
    val tipo: String,
    val quantidade: Double,
    val responsavel: String = "",
    val observacao: String = "",
    @ColumnInfo(name = "data_hora") val dataHora: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tarefas",
    foreignKeys = [
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("obra_id")]
)
data class TarefaEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "obra_id") val obraId: String,
    val titulo: String,
    val descricao: String = "",
    @ColumnInfo(name = "responsavel_id") val responsavelId: String = "",
    val prazo: String = "",
    val status: String = "A fazer",
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "atualizado_por") val atualizadoPor: String = ""
)

@Entity(
    tableName = "ocorrencias",
    foreignKeys = [
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("obra_id")]
)
data class OcorrenciaEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "obra_id") val obraId: String,
    @ColumnInfo(name = "trabalhador_nome") val trabalhadorNome: String,
    val data: String,
    val tipo: String,
    val observacao: String = "",
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "historico_eventos",
    foreignKeys = [
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("obra_id")]
)
data class EventoHistoricoEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "obra_id") val obraId: String,
    @ColumnInfo(name = "data_hora") val dataHora: Long = System.currentTimeMillis(),
    val acao: String,
    val autor: String,
    val detalhe: String = "",
    val tipo: String = "Obra"
)

@Entity(
    tableName = "fila_sincronizacao",
    indices = [
        Index(value = ["entidade", "registro_id"], unique = true),
        Index(value = ["criado_em"])
    ]
)
data class SyncOperationEntity(
    @PrimaryKey val id: String,
    val entidade: String,
    @ColumnInfo(name = "registro_id") val registroId: String,
    @ColumnInfo(name = "obra_id") val obraId: String? = null,
    val operacao: String, // "UPSERT" ou "DELETE"
    @ColumnInfo(name = "payload_json") val payloadJson: String = "",
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis(),
    val tentativas: Int = 0,
    @ColumnInfo(name = "ultimo_erro") val ultimoErro: String? = null
)

/**
 * Foto de uma obra. Fica numa tabela própria, só local: assim os dados de obras vindos da
 * nuvem não apagam a foto. [arquivo] é apenas o nome do arquivo guardado pelo app.
 */
@Entity(
    tableName = "obra_fotos",
    foreignKeys = [
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ObraFotoEntity(
    @PrimaryKey @ColumnInfo(name = "obra_id") val obraId: String,
    val arquivo: String,
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

/** Vínculo entre participante e obra: cada um pode estar em várias obras. Ainda não sincroniza. */
@Entity(
    tableName = "obra_funcionarios",
    primaryKeys = ["obra_id", "funcionario_id"],
    indices = [Index("funcionario_id")],
    foreignKeys = [
        ForeignKey(
            entity = ObraEntity::class,
            parentColumns = ["id"],
            childColumns = ["obra_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FuncionarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["funcionario_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ObraFuncionarioEntity(
    @ColumnInfo(name = "obra_id") val obraId: String,
    @ColumnInfo(name = "funcionario_id") val funcionarioId: String
)
