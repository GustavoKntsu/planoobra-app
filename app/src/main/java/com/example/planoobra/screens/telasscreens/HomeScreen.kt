package com.example.planoobra.screens.telasscreens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.components.CleanCard
import com.example.planoobra.components.EditCarBottomSheet
import com.example.planoobra.components.EmptyStateCard
import com.example.planoobra.components.FilterChipRow
import com.example.planoobra.components.ItemOverflowMenu
import com.example.planoobra.components.SegmentedToggle
import com.example.planoobra.components.StatusBadge
import com.example.planoobra.firebase.TarefaRepository
import com.example.planoobra.models.Tarefa
import com.example.planoobra.obras.ExclusaoObra
import com.example.planoobra.obras.ObraItem
import com.example.planoobra.obras.ObrasViewModel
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
fun HomeScreen(
    viewModel: ObrasViewModel,
    onNovaObra: () -> Unit,
    onEditarObra: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrarObras by rememberSaveable { mutableStateOf(false) }
    var filtroStatus by rememberSaveable { mutableStateOf("Todas") }
    var mostrarFormularioTarefa by remember { mutableStateOf(false) }
    var salvandoTarefa by remember { mutableStateOf(false) }
    var tarefaEmEdicao by remember { mutableStateOf<Tarefa?>(null) }
    var tarefaParaExcluir by remember { mutableStateOf<Tarefa?>(null) }

    val estado by viewModel.estado.collectAsState()
    val exclusao by viewModel.exclusao.collectAsState()
    val aviso by viewModel.aviso.collectAsState()

    val obras = estado.obras.map { it.obra }
    // Tarefas continuam em memória: o módulo delas ainda não usa o banco
    val tarefas = TarefaRepository.tarefas
    val usuarioAtual = AuthViewModel.currentUser ?: DemoUser()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(aviso ?: estado.erro) {
        val mensagem = aviso ?: estado.erro ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(mensagem)
        viewModel.avisoExibido()
    }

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
                        onNovaObra()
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
                if (estado.carregando) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                } else if (mostrarObras) {
                    if (estado.obras.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Domain,
                                title = "Nenhuma obra cadastrada",
                                subtitle = "Toque no botão + para cadastrar sua primeira obra."
                            )
                        }
                    } else {
                        items(items = estado.obras, key = { it.obra.id }) { item ->
                            ObraCard(
                                item = item,
                                onEditar = { onEditarObra(item.obra.id) },
                                onExcluir = { viewModel.pedirExclusao(item.obra) }
                            )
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

        exclusao?.let { pedido ->
            ConfirmarExclusaoObra(
                pedido = pedido,
                onConfirmar = viewModel::confirmarExclusao,
                onCancelar = viewModel::cancelarExclusao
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
private fun ObraCard(item: ObraItem, onEditar: () -> Unit, onExcluir: () -> Unit) {
    val obra = item.obra
    CleanCard(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        onClick = onEditar
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .background(AzulObra.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            // O ícone fica por baixo e aparece se não houver foto ou se ela não abrir
            Icon(
                Icons.Default.Apartment,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = AzulObra.copy(alpha = 0.6f)
            )
            if (item.foto != null) {
                AsyncImage(
                    model = item.foto,
                    contentDescription = "Foto da obra ${obra.titulo}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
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
                Text(
                    text = obra.titulo,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = AzulObra,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (obra.localizacao.isNotBlank()) {
                    Text(
                        text = obra.localizacao,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge(text = obra.status, color = corStatusObra(obra.status))
                    StatusBadge(text = "${item.equipe} na equipe", color = AzulObra)
                }
            }
            ItemOverflowMenu(
                onEdit = onEditar,
                onDelete = onExcluir
            )
        }
    }
}

@Composable
private fun ConfirmarExclusaoObra(
    pedido: ExclusaoObra,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    val vinculos = pedido.vinculos
    val apagados = listOf(
        vinculos.pedidos to "pedido(s) de material",
        vinculos.itensEstoque to "item(ns) de estoque e suas movimentações",
        vinculos.tarefas to "tarefa(s)",
        vinculos.ocorrencias to "ocorrência(s)"
    ).filter { it.first > 0 }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Excluir obra?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A obra \"${pedido.obra.titulo}\" será removida.")
                if (apagados.isNotEmpty()) {
                    Text("Também serão apagados:", fontWeight = FontWeight.Bold)
                    apagados.forEach { (quantidade, nome) -> Text("• $quantidade $nome") }
                }
                if (vinculos.funcionarios > 0) {
                    Text("${vinculos.funcionarios} participante(s) serão desvinculados desta obra, sem serem apagados.")
                }
                pedido.erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmar, enabled = !pedido.excluindo) {
                Text(if (pedido.excluindo) "Excluindo…" else "Excluir", color = VermelhoAlerta)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !pedido.excluindo) { Text("Cancelar") }
        }
    )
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
