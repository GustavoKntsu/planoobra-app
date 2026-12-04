package com.example.planoobra.screens.telasscreens

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.components.ItemEstoqueBottomSheet
import com.example.planoobra.components.MovimentacaoBottomSheet
import com.example.planoobra.components.formatarQuantidade
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.materiais.MateriaisViewModel
import com.example.planoobra.models.MOVIMENTACAO_ENTRADA
import com.example.planoobra.models.MOVIMENTACAO_SAIDA
import com.example.planoobra.models.Obra
import com.example.planoobra.models.STATUS_EM_ESTOQUE
import com.example.planoobra.models.estoqueBaixo
import com.example.planoobra.models.estoqueZerado
import com.example.planoobra.ui.theme.LaranjaObra
import com.example.planoobra.ui.theme.PlanoObraTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Verde = Color(0xFF2E7D32)
private val Vermelho = Color(0xFFD32F2F)

@Composable
fun EstoqueContent(
    itens: List<MaterialEntity>,
    obras: List<Obra>,
    onSalvarItem: (MaterialEntity, Double, (String?) -> Unit) -> Unit,
    onMovimentar: (MaterialEntity, String, Double, String, (String?) -> Unit) -> Unit,
    onAbrirItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var busca by rememberSaveable { mutableStateOf("") }
    var obraEscolhida by rememberSaveable { mutableStateOf<String?>(null) }
    var soBaixo by rememberSaveable { mutableStateOf(false) }
    var criando by remember { mutableStateOf(false) }
    var movimentacao by remember { mutableStateOf<Pair<MaterialEntity, String>?>(null) }

    val obrasPorId = obras.associateBy { it.id }
    val obrasComItens = obras.filter { obra -> itens.any { it.obraId == obra.id } }
    val obraId = obraEscolhida?.takeIf { id -> obrasComItens.any { it.id == id } }
    val filtrados = itens.filter {
        (obraId == null || it.obraId == obraId) &&
            (!soBaixo || it.estoqueBaixo) &&
            it.item.contains(busca.trim(), ignoreCase = true)
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { criando = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Novo item de estoque")
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar material") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = soBaixo,
                        onClick = { soBaixo = !soBaixo },
                        label = { Text("Estoque baixo (${itens.count { it.estoqueBaixo }})") }
                    )
                    obrasComItens.forEach { obra ->
                        FilterChip(
                            selected = obraId == obra.id,
                            onClick = { obraEscolhida = if (obraId == obra.id) null else obra.id },
                            label = { Text(obra.titulo) }
                        )
                    }
                }
            }
            if (filtrados.isEmpty()) {
                item {
                    MensagemVazia(
                        texto = if (itens.isEmpty()) {
                            "Nenhum item no estoque.\nToque no + para adicionar."
                        } else {
                            "Nenhum item encontrado com estes filtros."
                        }
                    )
                }
            }
            items(filtrados, key = { it.id }) { item ->
                CartaoBranco(Modifier.clickable { onAbrirItem(item.id) }) {
                    Text(
                        item.item,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        obrasPorId[item.obraId]?.titulo ?: "Obra removida",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    SaldoDoItem(item)
                    BotoesMovimentacao(item) { tipo -> movimentacao = item to tipo }
                }
            }
        }
    }

    if (criando) {
        ItemEstoqueBottomSheet(null, obras, { criando = false }, onSalvarItem)
    }
    movimentacao?.let { (item, tipo) ->
        MovimentacaoBottomSheet(item, tipo, { movimentacao = null }) { t, quantidade, obs, concluir ->
            onMovimentar(item, t, quantidade, obs, concluir)
        }
    }
}

@Composable
fun MovimentacoesContent(
    movimentacoes: List<MovimentacaoEstoqueEntity>,
    itens: List<MaterialEntity>,
    obras: List<Obra>,
    modifier: Modifier = Modifier
) {
    var tipo by rememberSaveable { mutableStateOf<String?>(null) }
    val itensPorId = itens.associateBy { it.id }
    val obrasPorId = obras.associateBy { it.id }
    val filtradas = movimentacoes.filter { tipo == null || it.tipo == tipo }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    null to "Todas",
                    MOVIMENTACAO_ENTRADA to "Entradas",
                    MOVIMENTACAO_SAIDA to "Saídas"
                ).forEach { (valor, rotulo) ->
                    FilterChip(
                        selected = tipo == valor,
                        onClick = { tipo = valor },
                        label = { Text(rotulo) }
                    )
                }
            }
        }
        if (filtradas.isEmpty()) {
            item { MensagemVazia(texto = "Nenhuma movimentação registrada.") }
        }
        items(filtradas, key = { it.id }) { mov ->
            CartaoMovimentacao(
                mov = mov,
                item = itensPorId[mov.materialId],
                obraTitulo = obrasPorId[mov.obraId]?.titulo ?: "Obra removida"
            )
        }
        item { Box(Modifier.padding(8.dp)) }
    }
}

@Composable
fun DetalheEstoqueScreen(
    itemId: String,
    viewModel: MateriaisViewModel,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by viewModel.estado.collectAsState()
    val item = estado.estoque.firstOrNull { it.id == itemId }
    var editando by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var tipoMovimentacao by remember { mutableStateOf<String?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }

    if (item == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (estado.carregando) {
                CircularProgressIndicator()
            } else {
                Text("Este item foi removido do estoque.")
            }
        }
        return
    }
    val movimentacoes = estado.movimentacoes.filter { it.materialId == itemId }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            CartaoBranco(Modifier.padding(top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.item,
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { editando = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar item")
                    }
                    IconButton(onClick = { confirmarExclusao = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Excluir item", tint = Vermelho)
                    }
                }
                Text(
                    estado.obras.firstOrNull { it.id == item.obraId }?.titulo ?: "Obra removida",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                SaldoDoItem(item)
                BotoesMovimentacao(item) { tipoMovimentacao = it }
                erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        item {
            Text(
                "Movimentações (${movimentacoes.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (movimentacoes.isEmpty()) {
            item { MensagemVazia(texto = "Nenhuma movimentação deste item.") }
        }
        items(movimentacoes, key = { it.id }) { CartaoMovimentacao(it, item, null) }
        item { Box(Modifier.padding(8.dp)) }
    }

    if (editando) {
        ItemEstoqueBottomSheet(item, estado.obras, { editando = false }, viewModel::salvarItem)
    }
    tipoMovimentacao?.let { tipo ->
        MovimentacaoBottomSheet(item, tipo, { tipoMovimentacao = null }) { t, quantidade, obs, concluir ->
            viewModel.movimentar(item, t, quantidade, obs, concluir)
        }
    }
    if (confirmarExclusao) {
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text("Excluir item?") },
            text = { Text("\"${item.item}\" e todas as suas movimentações serão apagados.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarExclusao = false
                        viewModel.excluir(item.id) { falha ->
                            if (falha == null) onVoltar() else erro = falha
                        }
                    }
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CartaoBranco(
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) { conteudo() }
    }
}

@Composable
private fun SaldoDoItem(item: MaterialEntity) {
    val (rotulo, cor) = when {
        item.estoqueZerado -> "Sem estoque" to Vermelho
        item.estoqueBaixo -> "Estoque baixo" to LaranjaObra
        else -> "Estoque ok" to Verde
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${formatarQuantidade(item.quantidade)} ${item.unidade}",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(rotulo, color = cor, fontWeight = FontWeight.Bold)
    }
    Text(
        "Mínimo: ${formatarQuantidade(item.quantidadeMinima)} ${item.unidade}",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun BotoesMovimentacao(item: MaterialEntity, onClick: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = { onClick(MOVIMENTACAO_ENTRADA) },
            modifier = Modifier.weight(1f)
        ) { Text("Entrada") }
        OutlinedButton(
            onClick = { onClick(MOVIMENTACAO_SAIDA) },
            enabled = !item.estoqueZerado,
            modifier = Modifier.weight(1f)
        ) { Text("Saída") }
    }
}

// Na lista geral mostra material e obra; no detalhe do item (obraTitulo null) só o tipo
@Composable
private fun CartaoMovimentacao(
    mov: MovimentacaoEstoqueEntity,
    item: MaterialEntity?,
    obraTitulo: String?
) {
    val entrada = mov.tipo == MOVIMENTACAO_ENTRADA
    val data = remember(mov.dataHora) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR")).format(Date(mov.dataHora))
    }
    val titulo = when {
        obraTitulo != null -> item?.item ?: "Material removido"
        entrada -> "Entrada"
        else -> "Saída"
    }
    CartaoBranco {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                titulo,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "${if (entrada) "+" else "−"}${formatarQuantidade(mov.quantidade)} ${item?.unidade.orEmpty()}",
                fontWeight = FontWeight.Bold,
                color = if (entrada) Verde else Vermelho
            )
        }
        obraTitulo?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (mov.observacao.isNotBlank()) {
            Text(mov.observacao, style = MaterialTheme.typography.bodyMedium)
        }
        Text("$data • ${mov.responsavel}", style = MaterialTheme.typography.bodySmall)
    }
}

@Preview(showBackground = true)
@Composable
private fun EstoquePreview() {
    PlanoObraTheme {
        EstoqueContent(
            itens = listOf(
                MaterialEntity("1", "1", "Cimento CP-II", 35.0, 40.0, "sacos", status = STATUS_EM_ESTOQUE)
            ),
            obras = listOf(Obra(id = "1", titulo = "Residencial Jardins")),
            onSalvarItem = { _, _, _ -> },
            onMovimentar = { _, _, _, _, _ -> },
            onAbrirItem = {}
        )
    }
}
