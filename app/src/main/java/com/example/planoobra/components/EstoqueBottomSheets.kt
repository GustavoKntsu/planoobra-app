package com.example.planoobra.components

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.models.MOVIMENTACAO_ENTRADA
import com.example.planoobra.models.MOVIMENTACAO_SAIDA
import com.example.planoobra.models.Obra
import com.example.planoobra.models.lerQuantidade

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemEstoqueBottomSheet(
    item: MaterialEntity?,
    obras: List<Obra>,
    onDismissRequest: () -> Unit,
    onConfirmar: (MaterialEntity, Double, (String?) -> Unit) -> Unit
) {
    var obraEscolhida by remember { mutableStateOf(item?.obraId.orEmpty()) }
    val obraId = obraDoFormulario(obraEscolhida, item == null, obras)
    var nome by remember { mutableStateOf(item?.item.orEmpty()) }
    var unidade by remember { mutableStateOf(item?.unidade.orEmpty()) }
    var saldo by remember { mutableStateOf("") }
    var minimo by remember {
        mutableStateOf(item?.quantidadeMinima?.let(::formatarQuantidade).orEmpty())
    }
    var menuAberto by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val saldoNumero = if (saldo.isBlank()) 0.0 else lerQuantidade(saldo)
    val minimoNumero = if (minimo.isBlank()) 0.0 else lerQuantidade(minimo)
    val problema = when {
        obras.none { it.id == obraId } -> "Selecione a obra."
        nome.isBlank() -> "Informe o material."
        unidade.isBlank() -> "Informe a unidade."
        saldoNumero == null || saldoNumero < 0 -> "Saldo inicial inválido."
        minimoNumero == null || minimoNumero < 0 -> "Estoque mínimo inválido."
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                if (item == null) "Novo item de estoque" else "Editar item",
                style = MaterialTheme.typography.titleLarge
            )
            // As movimentações já pertencem à obra, então ela não muda na edição
            OutlinedButton(
                onClick = { menuAberto = true },
                enabled = item == null && obras.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    obras.firstOrNull { it.id == obraId }?.titulo ?: "Selecione a obra",
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Selecionar obra")
            }
            DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
                obras.forEach { obra ->
                    DropdownMenuItem(
                        text = { Text(obra.titulo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        onClick = {
                            obraEscolhida = obra.id
                            menuAberto = false
                        }
                    )
                }
            }
            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Material (ex.: Cimento CP-II)") },
                singleLine = true
            )
            OutlinedTextField(
                value = unidade,
                onValueChange = { unidade = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Unidade") },
                singleLine = true
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("sacos", "m³", "m²", "kg", "barras", "un").forEach { sugestao ->
                    FilterChip(
                        selected = unidade.equals(sugestao, ignoreCase = true),
                        onClick = { unidade = sugestao },
                        label = { Text(sugestao) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item == null) {
                    CampoQuantidade(saldo, { saldo = it }, "Saldo inicial", Modifier.weight(1f))
                }
                CampoQuantidade(minimo, { minimo = it }, "Estoque mínimo", Modifier.weight(1f))
            }
            RodapeFormulario("Salvar item", salvando, problema, erro) {
                salvando = true
                erro = null
                val base = item ?: MaterialEntity(
                    id = "", obraId = obraId, item = "", quantidade = 0.0, unidade = ""
                )
                onConfirmar(
                    base.copy(
                        item = nome.trim(),
                        unidade = unidade.trim(),
                        quantidadeMinima = minimoNumero ?: 0.0
                    ),
                    saldoNumero ?: 0.0
                ) { falha ->
                    salvando = false
                    erro = falha
                    if (falha == null) onDismissRequest()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovimentacaoBottomSheet(
    item: MaterialEntity,
    tipoInicial: String,
    onDismissRequest: () -> Unit,
    onConfirmar: (String, Double, String, (String?) -> Unit) -> Unit
) {
    var tipo by remember { mutableStateOf(tipoInicial) }
    var quantidade by remember { mutableStateOf("") }
    var observacao by remember { mutableStateOf("") }
    var salvando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val numero = lerQuantidade(quantidade)
    val problema = when {
        numero == null || numero <= 0 -> "Informe uma quantidade maior que zero."
        tipo == MOVIMENTACAO_SAIDA && numero > item.quantidade ->
            "Saldo insuficiente: há ${formatarQuantidade(item.quantidade)} ${item.unidade}."
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(item.item, style = MaterialTheme.typography.titleLarge)
            Text("Saldo atual: ${formatarQuantidade(item.quantidade)} ${item.unidade}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tipo == MOVIMENTACAO_ENTRADA,
                    onClick = { tipo = MOVIMENTACAO_ENTRADA },
                    label = { Text("Entrada") }
                )
                FilterChip(
                    selected = tipo == MOVIMENTACAO_SAIDA,
                    onClick = { tipo = MOVIMENTACAO_SAIDA },
                    label = { Text("Saída") }
                )
            }
            CampoQuantidade(
                quantidade,
                { quantidade = it },
                "Quantidade (${item.unidade})",
                Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = observacao,
                onValueChange = { observacao = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observação (opcional)") },
                singleLine = true
            )
            RodapeFormulario("Registrar", salvando, problema, erro) {
                salvando = true
                erro = null
                onConfirmar(tipo, numero ?: 0.0, observacao.trim()) { falha ->
                    salvando = false
                    erro = falha
                    if (falha == null) onDismissRequest()
                }
            }
        }
    }
}

@Composable
private fun CampoQuantidade(
    valor: String,
    onChange: (String) -> Unit,
    rotulo: String,
    modifier: Modifier
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(rotulo) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
private fun RodapeFormulario(
    texto: String,
    salvando: Boolean,
    problema: String?,
    erro: String?,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = problema == null && !salvando,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Text(if (salvando) "Salvando..." else texto, modifier = Modifier.padding(8.dp))
    }
    Text(
        text = erro ?: problema.orEmpty(),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(bottom = 16.dp)
    )
}
