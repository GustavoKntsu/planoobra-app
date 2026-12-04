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
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.components.CleanCard
import com.example.planoobra.components.EmptyStateCard
import com.example.planoobra.components.FilterChipRow
import com.example.planoobra.components.ItemOverflowMenu
import com.example.planoobra.components.PedidoMaterialBottomSheet
import com.example.planoobra.components.StatusBadge
import com.example.planoobra.components.formatarQuantidade
import com.example.planoobra.materiais.MateriaisViewModel
import com.example.planoobra.models.Obra
import com.example.planoobra.models.PedidoMaterial
import com.example.planoobra.models.statusPedidoMaterial
import com.example.planoobra.ui.theme.AmareloAviso
import com.example.planoobra.ui.theme.AzulObra
import com.example.planoobra.ui.theme.Branco
import com.example.planoobra.ui.theme.CinzaFundo
import com.example.planoobra.ui.theme.LaranjaObra
import com.example.planoobra.ui.theme.PlanoObraTheme
import com.example.planoobra.ui.theme.TextoSecundario
import com.example.planoobra.ui.theme.VerdeSucesso
import com.example.planoobra.ui.theme.VermelhoAlerta
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MateriaisScreen(
    viewModel: MateriaisViewModel,
    abaSelecionada: Int,
    onAbaChange: (Int) -> Unit,
    onAbrirItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by viewModel.estado.collectAsState()

    Column(modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = abaSelecionada) {
            listOf("Pedidos", "Estoque", "Movimentações").forEachIndexed { indice, titulo ->
                Tab(
                    selected = abaSelecionada == indice,
                    onClick = { onAbaChange(indice) },
                    text = { Text(titulo, maxLines = 1) }
                )
            }
        }
        when (abaSelecionada) {
            0 -> MateriaisContent(
                pedidos = estado.pedidos,
                obras = estado.obras,
                erroCarregamento = estado.erro,
                onSalvar = viewModel::salvarPedido,
                onExcluir = { pedido, concluir -> viewModel.excluir(pedido.id, concluir) },
                onReceber = { pedido, concluir -> viewModel.receberPedido(pedido.id, concluir) }
            )
            1 -> EstoqueContent(
                itens = estado.estoque,
                obras = estado.obras,
                onSalvarItem = viewModel::salvarItem,
                onMovimentar = viewModel::movimentar,
                onAbrirItem = onAbrirItem
            )
            else -> MovimentacoesContent(
                movimentacoes = estado.movimentacoes,
                itens = estado.estoque,
                obras = estado.obras
            )
        }
    }
}

@Composable
fun MateriaisContent(
    pedidos: List<PedidoMaterial>,
    obras: List<Obra>,
    erroCarregamento: String?,
    onSalvar: (PedidoMaterial, (String?) -> Unit) -> Unit,
    onExcluir: (PedidoMaterial, (String?) -> Unit) -> Unit,
    onReceber: (PedidoMaterial, (String?) -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var filtroStatus by remember { mutableStateOf("Todos") }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var pedidoEmEdicao by remember { mutableStateOf<PedidoMaterial?>(null) }
    var pedidoParaExcluir by remember { mutableStateOf<PedidoMaterial?>(null) }
    var pedidoParaReceber by remember { mutableStateOf<PedidoMaterial?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(erroCarregamento) {
        erroCarregamento?.let { snackbarHostState.showSnackbar(it) }
    }

    val obrasPorId = obras.associateBy { it.id }
    val pedidosFiltrados = pedidos.filter {
        filtroStatus == "Todos" || it.status == filtroStatus
    }

    Scaffold(
        modifier = modifier,
        containerColor = CinzaFundo,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    pedidoEmEdicao = null
                    salvando = false
                    mostrarFormulario = true
                },
                containerColor = LaranjaObra,
                contentColor = Branco
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Novo pedido de material")
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 88.dp
            ),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FilterChipRow(
                    options = listOf("Todos") + statusPedidoMaterial,
                    selected = filtroStatus,
                    onSelect = { filtroStatus = it },
                    labelFor = { status ->
                        val qtd = if (status == "Todos") pedidos.size
                        else pedidos.count { it.status == status }
                        "$status ($qtd)"
                    }
                )
            }

            if (pedidosFiltrados.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Inventory2,
                        title = when {
                            obras.isEmpty() -> "Nenhuma obra cadastrada"
                            filtroStatus == "Todos" -> "Nenhum pedido de material"
                            else -> "Sem pedidos \"$filtroStatus\""
                        },
                        subtitle = when {
                            obras.isEmpty() -> "Cadastre uma obra na aba Obras para pedir materiais."
                            else -> "Toque no botão + para fazer um novo pedido."
                        }
                    )
                }
            } else {
                items(items = pedidosFiltrados, key = { it.id }) { pedido ->
                    val obra = obrasPorId[pedido.obraId]
                    val abrirEdicao = {
                        pedidoEmEdicao = pedido
                        salvando = false
                        mostrarFormulario = true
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
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = pedido.item,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AzulObra,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (pedido.urgencia == "Urgente") {
                                        StatusBadge(text = "Urgente", color = VermelhoAlerta)
                                    }
                                    StatusBadge(
                                        text = pedido.status,
                                        color = corDoStatus(pedido.status)
                                    )
                                }
                                Text(
                                    text = "${obra?.titulo ?: "Obra removida"} • ${formatarQuantidade(pedido.quantidade)} ${pedido.unidade}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoSecundario,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            ItemOverflowMenu(
                                onEdit = abrirEdicao,
                                onDelete = { pedidoParaExcluir = pedido }
                            )
                        }
                        if (pedido.status == "Aprovado") {
                            OutlinedButton(
                                onClick = { pedidoParaReceber = pedido },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulObra),
                                modifier = Modifier
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                    .fillMaxWidth()
                            ) {
                                Text("Receber no estoque")
                            }
                        }
                    }
                }
            }
        }

        if (mostrarFormulario) {
            PedidoMaterialBottomSheet(
                modifier = Modifier.fillMaxWidth(),
                pedido = pedidoEmEdicao,
                obras = obras,
                isSaving = salvando,
                onDismissRequest = {
                    mostrarFormulario = false
                    pedidoEmEdicao = null
                    salvando = false
                },
                onConfirmClick = { pedido ->
                    salvando = true
                    onSalvar(pedido) { erro ->
                        salvando = false
                        if (erro == null) {
                            mostrarFormulario = false
                            pedidoEmEdicao = null
                        } else {
                            scope.launch { snackbarHostState.showSnackbar(erro) }
                        }
                    }
                }
            )
        }

        pedidoParaReceber?.let { pedido ->
            AlertDialog(
                onDismissRequest = { pedidoParaReceber = null },
                title = { Text("Receber material?") },
                text = {
                    Text(
                        "${formatarQuantidade(pedido.quantidade)} ${pedido.unidade} de " +
                            "\"${pedido.item}\" entram no estoque e o pedido fica como Atendido."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onReceber(pedido) { erro ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(erro ?: "Material recebido no estoque.")
                                }
                            }
                            pedidoParaReceber = null
                        }
                    ) { Text("Receber") }
                },
                dismissButton = {
                    TextButton(onClick = { pedidoParaReceber = null }) { Text("Cancelar") }
                }
            )
        }

        pedidoParaExcluir?.let { pedido ->
            AlertDialog(
                onDismissRequest = { pedidoParaExcluir = null },
                title = { Text("Excluir pedido?") },
                text = { Text("O pedido de \"${pedido.item}\" será removido.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onExcluir(pedido) { erro ->
                                erro?.let { scope.launch { snackbarHostState.showSnackbar(it) } }
                            }
                            pedidoParaExcluir = null
                        }
                    ) {
                        Text("Excluir", color = VermelhoAlerta)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pedidoParaExcluir = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun corDoStatus(status: String): Color = when (status) {
    "Aberto" -> LaranjaObra
    "Em análise" -> AmareloAviso
    "Aprovado" -> AzulObra
    "Atendido" -> VerdeSucesso
    "Cancelado" -> TextoSecundario
    else -> TextoSecundario
}

@Preview(showBackground = true)
@Composable
fun MateriaisScreenPreview() {
    val obras = listOf(
        Obra(id = "1", titulo = "Residencial Jardins"),
        Obra(id = "2", titulo = "Galpão Industrial")
    )
    PlanoObraTheme {
        MateriaisContent(
            pedidos = listOf(
                PedidoMaterial("a", "1", "Cimento CP-II", 50.0, "sacos", "Urgente", "Aberto"),
                PedidoMaterial("b", "1", "Areia média", 8.0, "m³", "Normal", "Aprovado"),
                PedidoMaterial("c", "2", "Vergalhão 10mm", 120.0, "barras", "Normal", "Em análise"),
                PedidoMaterial("d", "2", "Tinta acrílica", 18.5, "L", "Baixa", "Atendido")
            ),
            obras = obras,
            erroCarregamento = null,
            onSalvar = { _, concluir -> concluir(null) },
            onExcluir = { _, concluir -> concluir(null) }
        )
    }
}
