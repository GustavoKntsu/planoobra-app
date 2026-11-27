package com.example.planoobra.data.network.dto

import com.google.gson.annotations.SerializedName

/**
 * DTOs (Data Transfer Objects) da camada de Rede.
 * Representam exatamente o formato JSON das tabelas relacionais no PostgreSQL / Supabase
 * usando `snake_case` via `@SerializedName`, desacoplando a API externa das telas do app.
 */

// Tabela remota: obras
data class ObraDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("titulo")
    val titulo: String,
    @SerializedName("descricao")
    val descricao: String = "",
    @SerializedName("localizacao")
    val localizacao: String = "",
    @SerializedName("status")
    val status: String = "Em andamento",
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis()
)

// Corpo parcial para PATCH em obras
data class ObraPatchDto(
    @SerializedName("titulo")
    val titulo: String? = null,
    @SerializedName("descricao")
    val descricao: String? = null,
    @SerializedName("localizacao")
    val localizacao: String? = null,
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis()
)

// Tabela remota: funcionarios (chave estrangeira obra_id -> obras.id)
data class FuncionarioDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("obra_id")
    val obraId: String? = null,
    @SerializedName("nome")
    val nome: String,
    @SerializedName("funcao")
    val funcao: String,
    @SerializedName("status_presenca")
    val statusPresenca: String = "Presente",
    @SerializedName("foto_url")
    val fotoUrl: String = "",
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis()
)

// Corpo parcial para PATCH de alocação ou presença de funcionário
data class FuncionarioPatchDto(
    @SerializedName("obra_id")
    val obraId: String? = null,
    @SerializedName("funcao")
    val funcao: String? = null,
    @SerializedName("status_presenca")
    val statusPresenca: String? = null,
    @SerializedName("foto_url")
    val fotoUrl: String? = null,
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis()
)

// Tabela remota: materiais (chave estrangeira obra_id -> obras.id)
data class MaterialDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("obra_id")
    val obraId: String,
    @SerializedName("item")
    val item: String,
    @SerializedName("quantidade")
    val quantidade: Double,
    @SerializedName("quantidade_minima")
    val quantidadeMinima: Double = 0.0,
    @SerializedName("unidade")
    val unidade: String,
    @SerializedName("urgencia")
    val urgencia: String = "Normal",
    @SerializedName("status")
    val status: String = "Aberto",
    @SerializedName("foto_url")
    val fotoUrl: String = "",
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis()
)

// Corpo parcial para PATCH de saldo/status de material
data class MaterialPatchDto(
    @SerializedName("quantidade")
    val quantidade: Double? = null,
    @SerializedName("quantidade_minima")
    val quantidadeMinima: Double? = null,
    @SerializedName("urgencia")
    val urgencia: String? = null,
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis()
)

// Tabela remota: movimentacoes_estoque (FKs material_id -> materiais.id e obra_id -> obras.id)
data class MovimentacaoEstoqueDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("material_id")
    val materialId: String,
    @SerializedName("obra_id")
    val obraId: String,
    @SerializedName("tipo")
    val tipo: String, // "ENTRADA" ou "SAIDA"
    @SerializedName("quantidade")
    val quantidade: Double,
    @SerializedName("responsavel")
    val responsavel: String = "",
    @SerializedName("observacao")
    val observacao: String = "",
    @SerializedName("data_hora")
    val dataHora: Long = System.currentTimeMillis()
)

// Tabela remota: tarefas (FK obra_id -> obras.id)
data class TarefaDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("obra_id")
    val obraId: String,
    @SerializedName("titulo")
    val titulo: String,
    @SerializedName("descricao")
    val descricao: String = "",
    @SerializedName("responsavel_id")
    val responsavelId: String = "",
    @SerializedName("prazo")
    val prazo: String = "",
    @SerializedName("status")
    val status: String = "A fazer",
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis(),
    @SerializedName("atualizado_por")
    val atualizadoPor: String = ""
)

// Corpo parcial para PATCH de status/prazo de tarefa
data class TarefaPatchDto(
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("prazo")
    val prazo: String? = null,
    @SerializedName("responsavel_id")
    val responsavelId: String? = null,
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis(),
    @SerializedName("atualizado_por")
    val atualizadoPor: String? = null
)

// Tabela remota: ocorrencias (FK obra_id -> obras.id)
data class OcorrenciaDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("obra_id")
    val obraId: String,
    @SerializedName("trabalhador_nome")
    val trabalhadorNome: String,
    @SerializedName("data")
    val data: String,
    @SerializedName("tipo")
    val tipo: String,
    @SerializedName("observacao")
    val observacao: String = "",
    @SerializedName("atualizado_em")
    val atualizadoEm: Long = System.currentTimeMillis()
)

// Tabela remota: historico_eventos (FK obra_id -> obras.id)
data class EventoHistoricoDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("obra_id")
    val obraId: String,
    @SerializedName("data_hora")
    val dataHora: Long = System.currentTimeMillis(),
    @SerializedName("acao")
    val acao: String,
    @SerializedName("autor")
    val autor: String,
    @SerializedName("detalhe")
    val detalhe: String = "",
    @SerializedName("tipo")
    val tipo: String = "Obra"
)
