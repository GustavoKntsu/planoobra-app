package com.example.planoobra.data.mapper

import com.example.planoobra.data.local.entity.EventoHistoricoEntity
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.local.entity.OcorrenciaEntity
import com.example.planoobra.data.local.entity.TarefaEntity
import com.example.planoobra.data.network.dto.EventoHistoricoDto
import com.example.planoobra.data.network.dto.FuncionarioDto
import com.example.planoobra.data.network.dto.MaterialDto
import com.example.planoobra.data.network.dto.MovimentacaoEstoqueDto
import com.example.planoobra.data.network.dto.ObraDto
import com.example.planoobra.data.network.dto.OcorrenciaDto
import com.example.planoobra.data.network.dto.TarefaDto
import com.example.planoobra.models.EventoHistorico
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Ocorrencia
import com.example.planoobra.models.Participante
import com.example.planoobra.models.PedidoMaterial
import com.example.planoobra.models.Tarefa

// --- Obra ---

fun ObraEntity.toModel(): Obra = Obra(
    id = id,
    titulo = titulo,
    descricao = descricao,
    localizacao = localizacao,
    status = status
)

fun Obra.toEntity(atualizadoEm: Long = System.currentTimeMillis()): ObraEntity = ObraEntity(
    id = id,
    titulo = titulo,
    descricao = descricao,
    localizacao = localizacao,
    status = status,
    atualizadoEm = atualizadoEm
)

fun ObraEntity.toDto(): ObraDto = ObraDto(
    id = id,
    titulo = titulo,
    descricao = descricao,
    localizacao = localizacao,
    status = status,
    atualizadoEm = atualizadoEm
)

fun ObraDto.toEntity(): ObraEntity = ObraEntity(
    id = id,
    titulo = titulo,
    descricao = descricao,
    localizacao = localizacao,
    status = status,
    atualizadoEm = atualizadoEm
)

// --- Funcionário / Participante ---

fun FuncionarioEntity.toModel(): Participante = Participante(
    id = id,
    nome = nome,
    funcao = funcao
)

fun Participante.toEntity(
    obraId: String? = null,
    statusPresenca: String = "Presente",
    fotoUrl: String = "",
    atualizadoEm: Long = System.currentTimeMillis()
): FuncionarioEntity = FuncionarioEntity(
    id = id,
    obraId = obraId,
    nome = nome,
    funcao = funcao,
    statusPresenca = statusPresenca,
    fotoUrl = fotoUrl,
    atualizadoEm = atualizadoEm
)

fun FuncionarioEntity.toDto(): FuncionarioDto = FuncionarioDto(
    id = id,
    obraId = obraId,
    nome = nome,
    funcao = funcao,
    statusPresenca = statusPresenca,
    fotoUrl = fotoUrl,
    atualizadoEm = atualizadoEm
)

fun FuncionarioDto.toEntity(): FuncionarioEntity = FuncionarioEntity(
    id = id,
    obraId = obraId,
    nome = nome,
    funcao = funcao,
    statusPresenca = statusPresenca,
    fotoUrl = fotoUrl,
    atualizadoEm = atualizadoEm
)

// --- Material / PedidoMaterial ---

fun MaterialEntity.toModel(): PedidoMaterial = PedidoMaterial(
    id = id,
    obraId = obraId,
    item = item,
    quantidade = quantidade,
    unidade = unidade,
    urgencia = urgencia,
    status = status
)

fun PedidoMaterial.toEntity(
    quantidadeMinima: Double = 0.0,
    fotoUrl: String = "",
    atualizadoEm: Long = System.currentTimeMillis()
): MaterialEntity = MaterialEntity(
    id = id,
    obraId = obraId,
    item = item,
    quantidade = quantidade,
    quantidadeMinima = quantidadeMinima,
    unidade = unidade,
    urgencia = urgencia,
    status = status,
    fotoUrl = fotoUrl,
    atualizadoEm = atualizadoEm
)

fun MaterialEntity.toDto(): MaterialDto = MaterialDto(
    id = id,
    obraId = obraId,
    item = item,
    quantidade = quantidade,
    quantidadeMinima = quantidadeMinima,
    unidade = unidade,
    urgencia = urgencia,
    status = status,
    fotoUrl = fotoUrl,
    atualizadoEm = atualizadoEm
)

fun MaterialDto.toEntity(): MaterialEntity = MaterialEntity(
    id = id,
    obraId = obraId,
    item = item,
    quantidade = quantidade,
    quantidadeMinima = quantidadeMinima,
    unidade = unidade,
    urgencia = urgencia,
    status = status,
    fotoUrl = fotoUrl,
    atualizadoEm = atualizadoEm
)

// --- Movimentação de Estoque ---

fun MovimentacaoEstoqueEntity.toDto(): MovimentacaoEstoqueDto = MovimentacaoEstoqueDto(
    id = id,
    materialId = materialId,
    obraId = obraId,
    tipo = tipo,
    quantidade = quantidade,
    responsavel = responsavel,
    observacao = observacao,
    dataHora = dataHora
)

fun MovimentacaoEstoqueDto.toEntity(): MovimentacaoEstoqueEntity = MovimentacaoEstoqueEntity(
    id = id,
    materialId = materialId,
    obraId = obraId,
    tipo = tipo,
    quantidade = quantidade,
    responsavel = responsavel,
    observacao = observacao,
    dataHora = dataHora
)

// --- Tarefa ---

fun TarefaEntity.toModel(): Tarefa = Tarefa(
    id = id,
    obraId = obraId,
    titulo = titulo,
    descricao = descricao,
    responsavelId = responsavelId,
    prazo = prazo,
    status = status,
    atualizadoEm = atualizadoEm,
    atualizadoPor = atualizadoPor
)

fun Tarefa.toEntity(
    atualizadoEm: Long = this.atualizadoEm.takeIf { it > 0L } ?: System.currentTimeMillis()
): TarefaEntity = TarefaEntity(
    id = id,
    obraId = obraId,
    titulo = titulo,
    descricao = descricao,
    responsavelId = responsavelId,
    prazo = prazo,
    status = status,
    atualizadoEm = atualizadoEm,
    atualizadoPor = atualizadoPor
)

fun TarefaEntity.toDto(): TarefaDto = TarefaDto(
    id = id,
    obraId = obraId,
    titulo = titulo,
    descricao = descricao,
    responsavelId = responsavelId,
    prazo = prazo,
    status = status,
    atualizadoEm = atualizadoEm,
    atualizadoPor = atualizadoPor
)

fun TarefaDto.toEntity(): TarefaEntity = TarefaEntity(
    id = id,
    obraId = obraId,
    titulo = titulo,
    descricao = descricao,
    responsavelId = responsavelId,
    prazo = prazo,
    status = status,
    atualizadoEm = atualizadoEm,
    atualizadoPor = atualizadoPor
)

// --- Ocorrência ---

fun OcorrenciaEntity.toModel(): Ocorrencia = Ocorrencia(
    id = id,
    obraId = obraId,
    trabalhadorNome = trabalhadorNome,
    data = data,
    tipo = tipo,
    observacao = observacao
)

fun Ocorrencia.toEntity(
    atualizadoEm: Long = System.currentTimeMillis()
): OcorrenciaEntity = OcorrenciaEntity(
    id = id,
    obraId = obraId,
    trabalhadorNome = trabalhadorNome,
    data = data,
    tipo = tipo,
    observacao = observacao,
    atualizadoEm = atualizadoEm
)

fun OcorrenciaEntity.toDto(): OcorrenciaDto = OcorrenciaDto(
    id = id,
    obraId = obraId,
    trabalhadorNome = trabalhadorNome,
    data = data,
    tipo = tipo,
    observacao = observacao,
    atualizadoEm = atualizadoEm
)

fun OcorrenciaDto.toEntity(): OcorrenciaEntity = OcorrenciaEntity(
    id = id,
    obraId = obraId,
    trabalhadorNome = trabalhadorNome,
    data = data,
    tipo = tipo,
    observacao = observacao,
    atualizadoEm = atualizadoEm
)

// --- Histórico de Eventos ---

fun EventoHistoricoEntity.toModel(): EventoHistorico = EventoHistorico(
    id = id,
    dataHora = dataHora,
    acao = acao,
    autor = autor,
    detalhe = detalhe,
    tipo = tipo
)

fun EventoHistorico.toEntity(obraId: String): EventoHistoricoEntity = EventoHistoricoEntity(
    id = id,
    obraId = obraId,
    dataHora = dataHora.takeIf { it > 0L } ?: System.currentTimeMillis(),
    acao = acao,
    autor = autor,
    detalhe = detalhe,
    tipo = tipo
)

fun EventoHistoricoEntity.toDto(): EventoHistoricoDto = EventoHistoricoDto(
    id = id,
    obraId = obraId,
    dataHora = dataHora,
    acao = acao,
    autor = autor,
    detalhe = detalhe,
    tipo = tipo
)

fun EventoHistoricoDto.toEntity(): EventoHistoricoEntity = EventoHistoricoEntity(
    id = id,
    obraId = obraId,
    dataHora = dataHora,
    acao = acao,
    autor = autor,
    detalhe = detalhe,
    tipo = tipo
)
