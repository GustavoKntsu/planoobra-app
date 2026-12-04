package com.example.planoobra.screens.telasscreens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.example.planoobra.obras.ExclusaoObra
import com.example.planoobra.obras.ObraItem
import com.example.planoobra.obras.ObrasViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.components.EditCarBottomSheet
import com.example.planoobra.firebase.TarefaRepository
import com.example.planoobra.models.Tarefa
// --- FIREBASE COMENTADO PARA MODO DEMONSTRAÇÃO ---
// import com.google.firebase.auth.FirebaseAuth
import java.util.UUID

private val statusTarefa = listOf("A fazer", "Em andamento", "Concluída")

@OptIn(ExperimentalLayoutApi::class)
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
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = if (mostrarObras) "Adicionar obra" else "Adicionar tarefa"
                )
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !mostrarObras,
                        onClick = { mostrarObras = false },
                        label = { Text("Tarefas") }
                    )
                    FilterChip(
                        selected = mostrarObras,
                        onClick = { mostrarObras = true },
                        label = { Text("Obras") }
                    )
                }
            }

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
                        MensagemVazia(
                            texto = "Nenhuma obra cadastrada.\nToque no + para começar."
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
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf("Todas") + statusTarefa).forEach { status ->
                            FilterChip(
                                selected = filtroStatus == status,
                                onClick = { filtroStatus = status },
                                label = { Text(status) }
                            )
                        }
                    }
                }

                if (tarefasFiltradas.isEmpty()) {
                    item {
                        MensagemVazia(
                            texto = if (obras.isEmpty()) {
                                "Cadastre uma obra para começar a organizar tarefas."
                            } else if (filtroStatus == "Todas") {
                                "Nenhuma tarefa cadastrada.\nToque no + para adicionar."
                            } else {
                                "Nenhuma tarefa com o status \"$filtroStatus\"."
                            },
                            acao = if (obras.isEmpty()) {
                                { mostrarObras = true }
                            } else {
                                null
                            },
                            textoAcao = "Ver obras"
                        )
                    }
                } else {
                    items(items = tarefasFiltradas, key = { it.id }) { tarefa ->
                        val obra = obrasVisiveis[tarefa.obraId]
                        Card(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = tarefa.titulo,
                                        modifier = Modifier.weight(1f),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(onClick = {
                                        tarefaEmEdicao = tarefa
                                        mostrarFormularioTarefa = true
                                    }) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Editar tarefa",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { tarefaParaExcluir = tarefa }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Excluir tarefa",
                                            tint = Color.Red
                                        )
                                    }
                                }
                                Text(
                                    text = obra?.titulo ?: "Sem obra vinculada",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                if (tarefa.descricao.isNotBlank()) {
                                    Text(
                                        text = tarefa.descricao,
                                        modifier = Modifier.padding(top = 4.dp),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Text(
                                    text = "Responsável: ${tarefa.responsavelId.ifBlank { "Não informado" }}",
                                    modifier = Modifier.padding(top = 4.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (tarefa.prazo.isNotBlank()) {
                                    Text(
                                        text = "Prazo: ${tarefa.prazo}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                SuggestionChip(
                                    onClick = {
                                        tarefaEmEdicao = tarefa
                                        mostrarFormularioTarefa = true
                                    },
                                    label = { Text(tarefa.status) },
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Espaço para o botão + não cobrir o último item
            item { Spacer(Modifier.height(80.dp)) }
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
                    // P1: Salvar Tarefa Local
                    if (tarefaEmEdicao == null) {
                        tarefas.add(tarefa.copy(id = tarefa.id.ifBlank { UUID.randomUUID().toString() }))
                    } else {
                        val idx = tarefas.indexOf(tarefaEmEdicao)
                        if (idx != -1) tarefas[idx] = tarefa
                    }

                    // Para a P2: TarefaRepository.salvar(tarefa)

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
                            // P1: Excluir Tarefa Local
                            tarefas.remove(tarefa)
                            // P2: TarefaRepository.excluir(tarefa)

                            tarefaParaExcluir = null
                        }
                    ) {
                        Text("Excluir")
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

@Composable
private fun ObraCard(item: ObraItem, onEditar: () -> Unit, onExcluir: () -> Unit) {
    val obra = item.obra
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            // O ícone fica por baixo e aparece se não houver foto ou se ela não abrir
            Icon(
                Icons.Default.Apartment,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = obra.titulo,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (obra.localizacao.isNotBlank()) {
                    Text(
                        text = "📍 ${obra.localizacao}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRowDeEtiquetas(obra.status, "${item.equipe} na equipe")
            }
            IconButton(onClick = onEditar) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Editar obra",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onExcluir) {
                Icon(Icons.Default.Delete, contentDescription = "Excluir obra", tint = Color.Red)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowDeEtiquetas(vararg textos: String) {
    FlowRow(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        textos.forEach { texto -> SuggestionChip(onClick = {}, label = { Text(texto) }) }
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
                Text(if (pedido.excluindo) "Excluindo…" else "Excluir", color = Color.Red)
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = texto,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (acao != null) {
                TextButton(onClick = acao) { Text(textoAcao) }
            }
        }
    }
}