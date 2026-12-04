package com.example.planoobra.screens.telasscreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.components.CleanCard
import com.example.planoobra.components.EditCarBottomSheet
import com.example.planoobra.components.EmptyStateCard
import com.example.planoobra.components.FilterChipRow
import com.example.planoobra.components.ItemOverflowMenu
import com.example.planoobra.components.ObraBottomSheet
import com.example.planoobra.components.SegmentedToggle
import com.example.planoobra.components.StatusBadge
import com.example.planoobra.firebase.FirebaseRepository
import com.example.planoobra.firebase.TarefaRepository
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Tarefa
import com.example.planoobra.ui.theme.AzulObra
import com.example.planoobra.ui.theme.Branco
import com.example.planoobra.ui.theme.CinzaFundo
import com.example.planoobra.ui.theme.LaranjaObra
import com.example.planoobra.ui.theme.TextoSecundario
import com.example.planoobra.ui.theme.VerdeSucesso
import com.example.planoobra.ui.theme.VermelhoAlerta
import java.util.UUID

private val statusTarefa = listOf("A fazer", "Em andamento", "Concluída")

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    var mostrarObras by remember { mutableStateOf(false) }
    var filtroStatus by remember { mutableStateOf("Todas") }
    var mostrarFormularioTarefa by remember { mutableStateOf(false) }
    var salvandoTarefa by remember { mutableStateOf(false) }
    var mostrarFormularioObra by remember { mutableStateOf(false) }
    var tarefaEmEdicao by remember { mutableStateOf<Tarefa?>(null) }
    var tarefaParaExcluir by remember { mutableStateOf<Tarefa?>(null) }
    var obraParaExcluir by remember { mutableStateOf<Obra?>(null) }

    var obraEmEdicao by remember { mutableStateOf<Obra?>(null) }
    var tituloObra by remember { mutableStateOf("") }
    var descricaoObra by remember { mutableStateOf("") }
    var localizacaoObra by remember { mutableStateOf("") }
    var statusObra by remember { mutableStateOf("Em andamento") }

    // P1 (OFFLINE) - LISTAS LOCAIS COMPARTILHADAS ENTRE AS TELAS
    val obras = FirebaseRepository.obras
    val tarefas = TarefaRepository.tarefas
    val usuarioAtual = AuthViewModel.currentUser ?: DemoUser()

    val snackbarHostState = remember { SnackbarHostState() }

    val obrasVisiveis = obras.associateBy { it.id }
    val tarefasFiltradas = tarefas
        .filter { it.obraId.isBlank() || it.obraId in obrasVisiveis.keys }
        .filter { filtroStatus == "Todas" || it.status == filtroStatus }

    Scaffold(
        modifier = modifier,
        containerColor = CinzaFundo,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (mostrarObras) {
                        obraEmEdicao = null
                        tituloObra = ""
                        descricaoObra = ""
                        localizacaoObra = ""
                        statusObra = "Em andamento"
                        mostrarFormularioObra = true
                    } else {
                        tarefaEmEdicao = null
                        salvandoTarefa = false
                        mostrarFormularioTarefa = true
                    }
                },
                containerColor = LaranjaObra,
                contentColor = Branco
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = if (mostrarObras) "Adicionar obra" else "Adicionar tarefa"
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SegmentedToggle(
                options = listOf("Tarefas (${tarefas.size})", "Obras (${obras.size})"),
                selectedIndex = if (mostrarObras) 1 else 0,
                onSelect = { mostrarObras = it == 1 }
            )

            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mostrarObras) {
                    if (obras.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Domain,
                                title = "Nenhuma obra cadastrada",
                                subtitle = "Toque no botão + para cadastrar sua primeira obra."
                            )
                        }
                    } else {
                        items(items = obras, key = { it.id }) { obra ->
                            val abrirEdicao = {
                                obraEmEdicao = obra
                                tituloObra = obra.titulo
                                descricaoObra = obra.descricao
                                localizacaoObra = obra.localizacao
                                statusObra = obra.status
                                mostrarFormularioObra = true
                            }
                            CleanCard(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .fillMaxWidth(),
                                onClick = abrirEdicao
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = obra.titulo,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = AzulObra,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            StatusBadge(
                                                text = obra.status,
                                                color = corStatusObra(obra.status)
                                            )
                                        }
                                        if (obra.localizacao.isNotBlank()) {
                                            Text(
                                                text = obra.localizacao,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextoSecundario,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    ItemOverflowMenu(
                                        onEdit = abrirEdicao,
                                        onDelete = { obraParaExcluir = obra }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        FilterChipRow(
                            options = listOf("Todas") + statusTarefa,
                            selected = filtroStatus,
                            onSelect = { filtroStatus = it },
                            labelFor = { it }
                        )
                    }

                    if (tarefasFiltradas.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Assignment,
                                title = if (obras.isEmpty()) {
                                    "Cadastre uma obra primeiro"
                                } else if (filtroStatus == "Todas") {
                                    "Nenhuma tarefa cadastrada"
                                } else {
                                    "Sem tarefas em \"$filtroStatus\""
                                },
                                subtitle = if (obras.isEmpty()) {
                                    "Você precisa de ao menos uma obra para organizar tarefas."
                                } else {
                                    "Toque no botão + para adicionar uma nova tarefa."
                                },
                                actionLabel = if (obras.isEmpty()) "Ir para Obras" else null,
                                onAction = if (obras.isEmpty()) {
                                    { mostrarObras = true }
                                } else {
                                    null
                                }
                            )
                        }
                    } else {
                        items(items = tarefasFiltradas, key = { it.id }) { tarefa ->
                            val obra = obrasVisiveis[tarefa.obraId]
                            val abrirEdicao = {
                                tarefaEmEdicao = tarefa
                                mostrarFormularioTarefa = true
                            }
                            CleanCard(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .fillMaxWidth(),
                                onClick = abrirEdicao
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = tarefa.titulo,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = AzulObra,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            StatusBadge(
                                                text = tarefa.status,
                                                color = corStatusTarefa(tarefa.status)
                                            )
                                        }
                                        val meta = buildList {
                                            add(obra?.titulo ?: "Sem obra")
                                            if (tarefa.prazo.isNotBlank()) add("Prazo ${tarefa.prazo}")
                                        }.joinToString(" • ")
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextoSecundario,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (tarefa.descricao.isNotBlank()) {
                                            Text(
                                                text = tarefa.descricao,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    ItemOverflowMenu(
                                        onEdit = abrirEdicao,
                                        onDelete = { tarefaParaExcluir = tarefa }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (mostrarFormularioTarefa) {
            EditCarBottomSheet(
                modifier = Modifier.fillMaxWidth(),
                tarefa = tarefaEmEdicao,
                obras = obras,
                currentUserId = usuarioAtual.uid.ifBlank { "id_fake" },
                currentUserLabel = usuarioAtual.displayName.ifBlank { "usuário teste" },
                isSaving = salvandoTarefa,
                onDismissRequest = {
                    mostrarFormularioTarefa = false
                    tarefaEmEdicao = null
                    salvandoTarefa = false
                },
                onConfirmClick = { tarefa ->
                    if (tarefaEmEdicao == null) {
                        tarefas.add(tarefa.copy(id = tarefa.id.ifBlank { UUID.randomUUID().toString() }))
                    } else {
                        val idx = tarefas.indexOf(tarefaEmEdicao)
                        if (idx != -1) tarefas[idx] = tarefa
                    }
                    mostrarFormularioTarefa = false
                    tarefaEmEdicao = null
                }
            )
        }

        if (mostrarFormularioObra) {
            ObraBottomSheet(
                modifier = Modifier.fillMaxWidth(),
                tituloTela = if (obraEmEdicao == null) "Nova Obra" else "Editar Obra",
                titulo = tituloObra,
                onTituloChange = { tituloObra = it },
                descricao = descricaoObra,
                onDescricaoChange = { descricaoObra = it },
                localizacao = localizacaoObra,
                onLocalizacaoChange = { localizacaoObra = it },
                status = statusObra,
                onStatusChange = { statusObra = it },
                onDismissRequest = {
                    mostrarFormularioObra = false
                    obraEmEdicao = null
                },
                onConfirmClick = {
                    val obraAtual = obraEmEdicao
                    if (obraAtual == null) {
                        obras.add(
                            Obra(
                                id = UUID.randomUUID().toString(),
                                titulo = tituloObra,
                                descricao = descricaoObra,
                                localizacao = localizacaoObra,
                                status = statusObra
                            )
                        )
                    } else {
                        val idx = obras.indexOf(obraAtual)
                        if (idx != -1) {
                            obras[idx] = obraAtual.copy(
                                titulo = tituloObra,
                                descricao = descricaoObra,
                                localizacao = localizacaoObra,
                                status = statusObra
                            )
                        }
                    }
                    mostrarFormularioObra = false
                    obraEmEdicao = null
                }
            )
        }

        tarefaParaExcluir?.let { tarefa ->
            AlertDialog(
                onDismissRequest = { tarefaParaExcluir = null },
                title = { Text("Excluir tarefa?") },
                text = { Text("A tarefa \"${tarefa.titulo}\" será removida.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            tarefas.remove(tarefa)
                            tarefaParaExcluir = null
                        }
                    ) {
                        Text("Excluir", color = VermelhoAlerta)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { tarefaParaExcluir = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        obraParaExcluir?.let { obra ->
            AlertDialog(
                onDismissRequest = { obraParaExcluir = null },
                title = { Text("Excluir obra?") },
                text = { Text("A obra \"${obra.titulo}\" será removida.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            obras.remove(obra)
                            obraParaExcluir = null
                        }
                    ) {
                        Text("Excluir", color = VermelhoAlerta)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { obraParaExcluir = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

private fun corStatusTarefa(status: String): Color = when (status) {
    "Concluída" -> VerdeSucesso
    "Em andamento" -> LaranjaObra
    else -> AzulObra
}

private fun corStatusObra(status: String): Color = when (status) {
    "Concluída" -> VerdeSucesso
    "Em andamento" -> LaranjaObra
    else -> AzulObra
}

@Composable
internal fun MensagemVazia(
    texto: String,
    acao: (() -> Unit)? = null,
    textoAcao: String = ""
) {
    EmptyStateCard(
        title = texto,
        actionLabel = if (acao != null && textoAcao.isNotBlank()) textoAcao else null,
        onAction = acao
    )
}
