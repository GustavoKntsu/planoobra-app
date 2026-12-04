package com.example.planoobra.screens.telasscreens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ReportProblem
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
import com.example.planoobra.components.OcorrenciaBottomSheet
import com.example.planoobra.components.StatusBadge
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Ocorrencia
import com.example.planoobra.models.tiposOcorrencia
import com.example.planoobra.ocorrencias.OcorrenciasViewModel
import com.example.planoobra.ui.theme.AzulObra
import com.example.planoobra.ui.theme.Branco
import com.example.planoobra.ui.theme.CinzaFundo
import com.example.planoobra.ui.theme.LaranjaObra
import com.example.planoobra.ui.theme.PlanoObraTheme
import com.example.planoobra.ui.theme.TextoSecundario
import com.example.planoobra.ui.theme.VermelhoAlerta
import kotlinx.coroutines.launch

@Composable
fun OcorrenciasScreen(
    obras: List<Obra>,
    viewModel: OcorrenciasViewModel,
    modifier: Modifier = Modifier
) {
    val estado by viewModel.estado.collectAsState()
    if (estado.carregando) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val idsObras = obras.mapTo(HashSet()) { it.id }

    OcorrenciasContent(
        ocorrencias = estado.ocorrencias.filter { it.obraId in idsObras },
        obras = obras,
        erroCarregamento = estado.erro,
        onSalvar = viewModel::salvar,
        onExcluir = viewModel::excluir,
        modifier = modifier
    )
}

@Composable
fun OcorrenciasContent(
    ocorrencias: List<Ocorrencia>,
    obras: List<Obra>,
    erroCarregamento: String?,
    onSalvar: (Ocorrencia, (String?) -> Unit) -> Unit,
    onExcluir: (Ocorrencia, (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var filtroTipo by remember { mutableStateOf("Todos") }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var ocorrenciaEmEdicao by remember { mutableStateOf<Ocorrencia?>(null) }
    var ocorrenciaParaExcluir by remember { mutableStateOf<Ocorrencia?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(erroCarregamento) {
        erroCarregamento?.let { snackbarHostState.showSnackbar(it) }
    }

    val obrasPorId = obras.associateBy { it.id }
    val ocorrenciasFiltradas = ocorrencias
        .filter { filtroTipo == "Todos" || it.tipo == filtroTipo }
        .sortedByDescending { it.data.split("/").reversed().joinToString("") }

    Scaffold(
        modifier = modifier,
        containerColor = CinzaFundo,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    ocorrenciaEmEdicao = null
                    salvando = false
                    mostrarFormulario = true
                },
                containerColor = LaranjaObra,
                contentColor = Branco
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Registrar ocorrência")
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
                    options = listOf("Todos") + tiposOcorrencia,
                    selected = filtroTipo,
                    onSelect = { filtroTipo = it },
                    labelFor = { it }
                )
            }

            if (ocorrenciasFiltradas.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReportProblem,
                        title = when {
                            obras.isEmpty() -> "Nenhuma obra cadastrada"
                            filtroTipo == "Todos" -> "Nenhuma ocorrência registrada"
                            else -> "Sem ocorrências do tipo \"$filtroTipo\""
                        },
                        subtitle = when {
                            obras.isEmpty() -> "Cadastre uma obra na aba Obras para registrar ocorrências."
                            else -> "Toque no botão + para registrar uma falta ou ocorrência."
                        }
                    )
                }
            } else {
                items(items = ocorrenciasFiltradas, key = { it.id }) { ocorrencia ->
                    val obra = obrasPorId[ocorrencia.obraId]
                    val abrirEdicao = {
                        ocorrenciaEmEdicao = ocorrencia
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
                                        text = ocorrencia.trabalhadorNome,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AzulObra,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusBadge(
                                        text = ocorrencia.tipo,
                                        color = corDoTipo(ocorrencia.tipo)
                                    )
                                }
                                Text(
                                    text = "${obra?.titulo ?: "Obra removida"} • ${ocorrencia.data}",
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
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            ItemOverflowMenu(
                                onEdit = abrirEdicao,
                                onDelete = { ocorrenciaParaExcluir = ocorrencia }
                            )
                        }
                    }
                }
            }
        }

        if (mostrarFormulario) {
            OcorrenciaBottomSheet(
                modifier = Modifier.fillMaxWidth(),
                ocorrencia = ocorrenciaEmEdicao,
                obras = obras,
                isSaving = salvando,
                onDismissRequest = {
                    mostrarFormulario = false
                    ocorrenciaEmEdicao = null
                    salvando = false
                },
                onConfirmClick = { ocorrencia ->
                    salvando = true
                    onSalvar(ocorrencia) { erro ->
                        salvando = false
                        if (erro == null) {
                            mostrarFormulario = false
                            ocorrenciaEmEdicao = null
                        } else {
                            scope.launch { snackbarHostState.showSnackbar(erro) }
                        }
                    }
                }
            )
        }

        ocorrenciaParaExcluir?.let { ocorrencia ->
            AlertDialog(
                onDismissRequest = { ocorrenciaParaExcluir = null },
                title = { Text("Excluir ocorrência?") },
                text = {
                    Text("A ocorrência de ${ocorrencia.trabalhadorNome} em ${ocorrencia.data} será removida.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onExcluir(ocorrencia) { erro ->
                                erro?.let { scope.launch { snackbarHostState.showSnackbar(it) } }
                            }
                            ocorrenciaParaExcluir = null
                        }
                    ) {
                        Text("Excluir", color = VermelhoAlerta)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { ocorrenciaParaExcluir = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun corDoTipo(tipo: String): Color = when (tipo) {
    "Falta", "Acidente" -> VermelhoAlerta
    "Atraso", "Saída antecipada" -> LaranjaObra
    "Falta justificada" -> AzulObra
    else -> TextoSecundario
}

@Preview(showBackground = true)
@Composable
fun OcorrenciasScreenPreview() {
    val obras = listOf(
        Obra(id = "1", titulo = "Residencial Jardins"),
        Obra(id = "2", titulo = "Galpão Industrial")
    )
    PlanoObraTheme {
        OcorrenciasContent(
            ocorrencias = listOf(
                Ocorrencia("a", "1", "João Silva", "22/10/2026", "Falta", ""),
                Ocorrencia("b", "1", "Carlos Souza", "21/10/2026", "Atraso", "Chegou às 8h40, ônibus atrasou."),
                Ocorrencia("c", "2", "Marcos Lima", "20/10/2026", "Falta justificada", "Atestado médico de 2 dias."),
                Ocorrencia("d", "2", "Pedro Alves", "18/10/2026", "Acidente", "Corte leve na mão, atendido no local.")
            ),
            obras = obras,
            erroCarregamento = null,
            onSalvar = { _, concluir -> concluir(null) },
            onExcluir = { _, concluir -> concluir(null) }
        )
    }
}
