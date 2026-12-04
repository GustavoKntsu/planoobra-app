package com.example.planoobra.screens.telasscreens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.components.CleanCard
import com.example.planoobra.components.EditCarBottomSheet
import com.example.planoobra.components.EmptyStateCard
import com.example.planoobra.components.FilterChipRow
import com.example.planoobra.components.PedidoMaterialBottomSheet
import com.example.planoobra.components.StatusBadge
import com.example.planoobra.components.formatarQuantidade
import com.example.planoobra.firebase.FirebaseRepository
import com.example.planoobra.firebase.PedidoMaterialRepository
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.materiais.MateriaisViewModel
import com.example.planoobra.models.estoqueBaixo
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.runtime.collectAsState
import com.example.planoobra.firebase.TarefaRepository
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Ocorrencia
import com.example.planoobra.models.PedidoMaterial
import com.example.planoobra.models.Tarefa
import com.example.planoobra.ui.theme.AmareloAviso
import com.example.planoobra.ui.theme.AzulObra
import com.example.planoobra.ui.theme.BordaSutil
import com.example.planoobra.ui.theme.Branco
import com.example.planoobra.ui.theme.CinzaFundo
import com.example.planoobra.ui.theme.LaranjaObra
import com.example.planoobra.ui.theme.PlanoObraTheme
import com.example.planoobra.ui.theme.TextoSecundario
import com.example.planoobra.ui.theme.VerdeSucesso
import com.example.planoobra.ui.theme.VermelhoAlerta
import kotlinx.coroutines.launch

@Composable
fun PainelObraScreen(
    obras: List<Obra>,
    materiaisViewModel: MateriaisViewModel,
    ocorrencias: List<Ocorrencia>,
    onAbrirEstoque: () -> Unit,
    modifier: Modifier = Modifier
) {
    val estadoMateriais by materiaisViewModel.estado.collectAsState()
    val usuarioAtual = AuthViewModel.currentUser ?: DemoUser()

    val idsObras = obras.mapTo(HashSet()) { it.id }

    PainelObraContent(
        obras = obras,
        tarefas = TarefaRepository.tarefas.filter { it.obraId.isBlank() || it.obraId in idsObras },
        pedidos = estadoMateriais.pedidos,
        ocorrencias = ocorrencias.filter { it.obraId in idsObras },
        currentUserId = usuarioAtual.uid,
        currentUserLabel = usuarioAtual.displayName,
        onSalvarTarefa = TarefaRepository::salvar,
        onSalvarPedido = materiaisViewModel::salvarPedido,
        estoque = estadoMateriais.estoque,
        onAbrirEstoque = onAbrirEstoque,
        modifier = modifier
    )
}

@Composable
fun PainelObraContent(
    obras: List<Obra>,
    tarefas: List<Tarefa>,
    pedidos: List<PedidoMaterial>,
    ocorrencias: List<Ocorrencia>,
    currentUserId: String,
    currentUserLabel: String,
    onSalvarTarefa: (Tarefa) -> Unit,
    onSalvarPedido: (PedidoMaterial, (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    estoque: List<MaterialEntity> = emptyList(),
    onAbrirEstoque: () -> Unit = {}
) {
    var obraEscolhidaId by remember { mutableStateOf("TODAS") }
    var filtroCategoria by remember { mutableStateOf("Todas") }
    var mostrarMenuAcao by remember { mutableStateOf(false) }

    var mostrarNovoPedido by remember { mutableStateOf(false) }
    var pedidoEmEdicao by remember { mutableStateOf<PedidoMaterial?>(null) }
    var salvandoPedido by remember { mutableStateOf(false) }

    var mostrarFormularioTarefa by remember { mutableStateOf(false) }
    var tarefaEmEdicao by remember { mutableStateOf<Tarefa?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val obrasPorId = obras.associateBy { it.id }
    // Se a obra filtrada for excluída, o filtro volta para "Todas"
    val obraSelecionadaId = if (obraEscolhidaId in obrasPorId) obraEscolhidaId else "TODAS"
    val obraAtual = obrasPorId[obraSelecionadaId]

    val tarefasDaObra = tarefas.filter {
        obraSelecionadaId == "TODAS" || it.obraId == obraSelecionadaId
    }
    val pedidosDaObra = pedidos.filter {
        obraSelecionadaId == "TODAS" || it.obraId == obraSelecionadaId
    }
    val ocorrenciasDaObra = ocorrencias.filter {
        obraSelecionadaId == "TODAS" || it.obraId == obraSelecionadaId
    }

    val tarefasPendentes = tarefasDaObra.filter { it.status != "Concluída" }
    val tarefasConcluidas = tarefasDaObra.count { it.status == "Concluída" }
    val progressoTarefas = if (tarefasDaObra.isNotEmpty()) {
        tarefasConcluidas.toFloat() / tarefasDaObra.size.toFloat()
    } else {
        0f
    }

    val pedidosPendentes = pedidosDaObra.filter {
        it.status == "Aberto" || it.status == "Em análise"
    }
    val pedidosUrgentes = pedidosPendentes.filter { it.urgencia == "Urgente" }

    val opcoesObras = remember(obras) { listOf("TODAS") + obras.map { it.id } }

    Scaffold(
        modifier = modifier,
        containerColor = CinzaFundo,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { mostrarMenuAcao = true },
                    containerColor = LaranjaObra,
                    contentColor = Branco
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nova ação")
                }
                DropdownMenu(
                    expanded = mostrarMenuAcao,
                    onDismissRequest = { mostrarMenuAcao = false },
                    containerColor = Branco
                ) {
                    DropdownMenuItem(
                        text = { Text("Novo pedido de material") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = LaranjaObra,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            mostrarMenuAcao = false
                            pedidoEmEdicao = obraAtual?.let { PedidoMaterial(obraId = it.id) }
                            salvandoPedido = false
                            mostrarNovoPedido = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Nova tarefa") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Build,
                                contentDescription = null,
                                tint = AzulObra,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            mostrarMenuAcao = false
                            tarefaEmEdicao = null
                            mostrarFormularioTarefa = true
                        }
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 88.dp
            ),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Seletor horizontal compacto de Obra
            if (obras.isNotEmpty()) {
                item {
                    FilterChipRow(
                        options = opcoesObras,
                        selected = obraSelecionadaId,
                        onSelect = { obraEscolhidaId = it },
                        labelFor = { id ->
                            if (id == "TODAS") "Todas (${obras.size})"
                            else obrasPorId[id]?.titulo ?: "Obra"
                        }
                    )
                }
            }

            // 2. Resumo unificado (Progresso + 4 métricas clicáveis)
            item {
                CleanCard(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (obraAtual != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = obraAtual.titulo,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AzulObra,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (obraAtual.localizacao.isNotBlank()) {
                                        Text(
                                            text = obraAtual.localizacao,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextoSecundario,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                StatusBadge(
                                    text = obraAtual.status,
                                    color = LaranjaObra
                                )
                            }
                            HorizontalDivider(color = BordaSutil)
                        }

                        // Barra de progresso compacta
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Progresso das tarefas",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AzulObra
                                )
                                Text(
                                    text = "${(progressoTarefas * 100).toInt()}% ($tarefasConcluidas/${tarefasDaObra.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LaranjaObra
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressoTarefas },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = LaranjaObra,
                                trackColor = Color(0xFFEAECEF)
                            )
                        }

                        HorizontalDivider(color = BordaSutil)

                        // 4 métricas compactas em linha única (clicáveis para filtrar)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricaCompacta(
                                valor = tarefasPendentes.size.toString(),
                                rotulo = "Tarefas",
                                cor = AzulObra,
                                selecionado = filtroCategoria == "Tarefas",
                                onClick = {
                                    filtroCategoria = if (filtroCategoria == "Tarefas") "Todas" else "Tarefas"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MetricaCompacta(
                                valor = pedidosPendentes.size.toString(),
                                rotulo = "Pedidos",
                                cor = LaranjaObra,
                                selecionado = filtroCategoria == "Materiais",
                                onClick = {
                                    filtroCategoria = if (filtroCategoria == "Materiais") "Todas" else "Materiais"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MetricaCompacta(
                                valor = pedidosUrgentes.size.toString(),
                                rotulo = "Urgentes",
                                cor = VermelhoAlerta,
                                selecionado = filtroCategoria == "Urgentes",
                                onClick = {
                                    filtroCategoria = if (filtroCategoria == "Urgentes") "Todas" else "Urgentes"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MetricaCompacta(
                                valor = ocorrenciasDaObra.size.toString(),
                                rotulo = "Registros",
                                cor = AmareloAviso,
                                selecionado = filtroCategoria == "Ocorrências",
                                onClick = {
                                    filtroCategoria = if (filtroCategoria == "Ocorrências") "Todas" else "Ocorrências"
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val estoqueBaixoCount = estoque.count {
                            it.estoqueBaixo &&
                                (obraSelecionadaId == "TODAS" || it.obraId == obraSelecionadaId)
                        }
                        if (estoqueBaixoCount > 0) {
                            HorizontalDivider(color = BordaSutil)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAbrirEstoque)
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warehouse,
                                        contentDescription = null,
                                        tint = VermelhoAlerta,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "$estoqueBaixoCount item(ns) com estoque baixo",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VermelhoAlerta
                                    )
                                }
                                Text(
                                    text = "Abrir estoque",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AzulObra
                                )
                            }
                        }
                    }
                }
            }

            // 3. Filtro horizontal único de pendências
            item {
                FilterChipRow(
                    options = listOf("Todas", "Urgentes", "Materiais", "Tarefas", "Ocorrências"),
                    selected = filtroCategoria,
                    onSelect = { filtroCategoria = it },
                    labelFor = { it }
                )
            }

            // 4. Pedidos de Material Pendentes / Urgentes
            val exibirMateriais = filtroCategoria in listOf("Todas", "Urgentes", "Materiais")
            val listaPedidosExibidos = if (filtroCategoria == "Urgentes") {
                pedidosUrgentes
            } else {
                pedidosPendentes
            }

            if (exibirMateriais && listaPedidosExibidos.isNotEmpty()) {
                item {
                    SecaoHeader(
                        titulo = if (filtroCategoria == "Urgentes") {
                            "Materiais urgentes (${listaPedidosExibidos.size})"
                        } else {
                            "Pedidos pendentes (${listaPedidosExibidos.size})"
                        }
                    )
                }
                items(items = listaPedidosExibidos, key = { "ped_${it.id}" }) { pedido ->
                    val obra = obrasPorId[pedido.obraId]
                    CleanCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth(),
                        onClick = {
                            pedidoEmEdicao = pedido
                            salvandoPedido = false
                            mostrarNovoPedido = true
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pedido.item,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AzulObra,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                StatusBadge(
                                    text = if (pedido.urgencia == "Urgente") "Urgente" else pedido.status,
                                    color = if (pedido.urgencia == "Urgente") VermelhoAlerta else LaranjaObra
                                )
                            }
                            Text(
                                text = "${obra?.titulo ?: "Sem obra"} • ${formatarQuantidade(pedido.quantidade)} ${pedido.unidade} • ${pedido.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 5. Tarefas Pendentes
            val exibirTarefas = filtroCategoria in listOf("Todas", "Tarefas")
            if (exibirTarefas && tarefasPendentes.isNotEmpty()) {
                item {
                    SecaoHeader(titulo = "Tarefas pendentes (${tarefasPendentes.size})")
                }
                items(items = tarefasPendentes, key = { "tar_${it.id}" }) { tarefa ->
                    val obra = obrasPorId[tarefa.obraId]
                    CleanCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth(),
                        onClick = {
                            tarefaEmEdicao = tarefa
                            mostrarFormularioTarefa = true
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tarefa.titulo,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AzulObra,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                StatusBadge(
                                    text = tarefa.status,
                                    color = if (tarefa.status == "Em andamento") LaranjaObra else AzulObra
                                )
                            }
                            val detalhes = buildList {
                                add(obra?.titulo ?: "Sem obra")
                                if (tarefa.prazo.isNotBlank()) add("Prazo ${tarefa.prazo}")
                            }.joinToString(" • ")
                            Text(
                                text = detalhes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 6. Ocorrências Recentes
            val exibirOcorrencias = filtroCategoria in listOf("Todas", "Ocorrências")
            if (exibirOcorrencias && ocorrenciasDaObra.isNotEmpty()) {
                item {
                    SecaoHeader(titulo = "Ocorrências recentes (${ocorrenciasDaObra.size})")
                }
                items(items = ocorrenciasDaObra, key = { "oc_${it.id}" }) { ocorrencia ->
                    val obra = obrasPorId[ocorrencia.obraId]
                    CleanCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ocorrencia.trabalhadorNome,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AzulObra,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                StatusBadge(
                                    text = ocorrencia.tipo,
                                    color = if (ocorrencia.tipo == "Falta" || ocorrencia.tipo == "Acidente") {
                                        VermelhoAlerta
                                    } else {
                                        LaranjaObra
                                    }
                                )
                            }
                            Text(
                                text = "${obra?.titulo ?: "Obra"} • ${ocorrencia.data}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ocorrencia.observacao.isNotBlank()) {
                                Text(
                                    text = ocorrencia.observacao,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Estado vazio
            val nadaParaMostrar =
                (!exibirMateriais || listaPedidosExibidos.isEmpty()) &&
                    (!exibirTarefas || tarefasPendentes.isEmpty()) &&
                    (!exibirOcorrencias || ocorrenciasDaObra.isEmpty())

            if (nadaParaMostrar) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.CheckCircle,
                        title = "Tudo em dia por aqui",
                        subtitle = "Nenhuma pendência encontrada neste filtro.",
                        actionLabel = if (filtroCategoria != "Todas") "Ver todas" else null,
                        onAction = if (filtroCategoria != "Todas") {
                            { filtroCategoria = "Todas" }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        if (mostrarNovoPedido) {
            val pedidoParaSheet = pedidoEmEdicao?.takeIf { it.id.isNotBlank() }
            PedidoMaterialBottomSheet(
                modifier = Modifier.fillMaxWidth(),
                pedido = pedidoParaSheet,
                obras = obras,
                // Pedido novo já vem com a obra filtrada no Painel
                obraInicial = pedidoEmEdicao?.obraId,
                isSaving = salvandoPedido,
                onDismissRequest = {
                    mostrarNovoPedido = false
                    pedidoEmEdicao = null
                    salvandoPedido = false
                },
                onConfirmClick = { pedido ->
                    salvandoPedido = true
                    onSalvarPedido(pedido) { erro ->
                        salvandoPedido = false
                        if (erro == null) {
                            mostrarNovoPedido = false
                            pedidoEmEdicao = null
                            scope.launch {
                                snackbarHostState.showSnackbar("Pedido de material salvo com sucesso!")
                            }
                        } else {
                            scope.launch { snackbarHostState.showSnackbar(erro) }
                        }
                    }
                }
            )
        }

        if (mostrarFormularioTarefa) {
            EditCarBottomSheet(
                modifier = Modifier.fillMaxWidth(),
                tarefa = tarefaEmEdicao,
                obras = obras,
                obraInicial = obraAtual?.id,
                currentUserId = currentUserId,
                currentUserLabel = currentUserLabel,
                isSaving = false,
                onDismissRequest = {
                    mostrarFormularioTarefa = false
                    tarefaEmEdicao = null
                },
                onConfirmClick = { tarefa ->
                    onSalvarTarefa(tarefa)
                    mostrarFormularioTarefa = false
                    tarefaEmEdicao = null
                    scope.launch {
                        snackbarHostState.showSnackbar("Tarefa atualizada no painel!")
                    }
                }
            )
        }
    }
}

@Composable
private fun MetricaCompacta(
    valor: String,
    rotulo: String,
    cor: Color,
    selecionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selecionado) cor.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = cor
        )
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelSmall,
            color = if (selecionado) cor else TextoSecundario,
            fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SecaoHeader(titulo: String) {
    Text(
        text = titulo,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = TextoSecundario,
        modifier = Modifier.padding(start = 18.dp, end = 16.dp, top = 4.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun PainelObraScreenPreview() {
    PlanoObraTheme {
        PainelObraContent(
            obras = FirebaseRepository.obras,
            tarefas = TarefaRepository.tarefas,
            pedidos = PedidoMaterialRepository.pedidos,
            ocorrencias = listOf(
                Ocorrencia("oc_1", "obra_1", "João Batista", "04/12/2026", "Atraso", "")
            ),
            currentUserId = "demo_user_01",
            currentUserLabel = "Eng. Carlos Mendes",
            onSalvarTarefa = {},
            onSalvarPedido = { _, done -> done(null) }
        )
    }
}
