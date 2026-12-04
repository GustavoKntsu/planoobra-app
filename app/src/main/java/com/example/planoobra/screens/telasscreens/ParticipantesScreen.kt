package com.example.planoobra.screens.telasscreens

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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.components.AvatarParticipante
import com.example.planoobra.components.ParticipanteBottomSheet
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.funcionarios.FuncionariosViewModel
import com.example.planoobra.funcionarios.ParticipanteItem
import com.example.planoobra.ui.theme.PlanoObraTheme
import java.util.UUID

private const val FILTRO_TODAS = "todas"
private const val FILTRO_SEM_OBRA = "sem_obra"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParticipantesScreen(viewModel: FuncionariosViewModel, modifier: Modifier = Modifier) {
    var filtro by rememberSaveable { mutableStateOf(FILTRO_TODAS) }
    // Id do participante no formulário aberto (null = fechado). Participantes novos já nascem com id.
    var formularioId by rememberSaveable { mutableStateOf<String?>(null) }
    var formularioNovo by rememberSaveable { mutableStateOf(false) }
    var excluirId by rememberSaveable { mutableStateOf<String?>(null) }

    val estado by viewModel.estado.collectAsState()
    val salvamento by viewModel.salvamento.collectAsState()
    val aviso by viewModel.aviso.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(salvamento.idConcluido) {
        val concluido = salvamento.idConcluido ?: return@LaunchedEffect
        if (concluido == formularioId) formularioId = null
        viewModel.limparSalvamento()
    }
    LaunchedEffect(aviso ?: estado.erro) {
        val mensagem = aviso ?: estado.erro ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(mensagem)
        viewModel.avisoExibido()
    }

    val obraFiltrada = estado.obras.firstOrNull { it.id == filtro }
    // O filtro de uma obra que foi excluída volta para "Todas"
    val filtroAtual = if (filtro == FILTRO_SEM_OBRA || obraFiltrada != null) filtro else FILTRO_TODAS

    fun noFiltro(item: ParticipanteItem, opcao: String) = when (opcao) {
        FILTRO_TODAS -> true
        FILTRO_SEM_OBRA -> item.obraIds.isEmpty()
        else -> opcao in item.obraIds
    }
    val visiveis = estado.participantes.filter { noFiltro(it, filtroAtual) }
    val opcoes = listOf(FILTRO_TODAS to "Todas", FILTRO_SEM_OBRA to "Sem obra") +
        estado.obras.map { it.id to it.titulo }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (!estado.carregando) {
                        viewModel.limparSalvamento()
                        formularioNovo = true
                        formularioId = "func_${UUID.randomUUID()}"
                    }
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Adicionar participante")
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
            } else {
                item {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        opcoes.forEach { (opcao, rotulo) ->
                            val quantidade = estado.participantes.count { noFiltro(it, opcao) }
                            FilterChip(
                                selected = filtroAtual == opcao,
                                onClick = { filtro = opcao },
                                label = {
                                    Text("$rotulo ($quantidade)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            )
                        }
                    }
                }

                if (visiveis.isEmpty()) {
                    item {
                        MensagemVazia(
                            texto = if (filtroAtual == FILTRO_TODAS) {
                                "Nenhum participante cadastrado.\nToque no + para adicionar."
                            } else {
                                "Nenhum participante neste filtro.\nToque no + para adicionar."
                            }
                        )
                    }
                } else {
                    items(items = visiveis, key = { it.funcionario.id }) { item ->
                        ParticipanteCard(
                            item = item,
                            onEditar = {
                                viewModel.limparSalvamento()
                                formularioNovo = false
                                formularioId = item.funcionario.id
                            },
                            onExcluir = { excluirId = item.funcionario.id }
                        )
                    }
                }
            }

            // Espaço para o botão + não cobrir o último item
            item { Spacer(Modifier.height(80.dp)) }
        }

        formularioId?.let { id ->
            val item = estado.participantes.firstOrNull { it.funcionario.id == id }
            // Espera os dados carregarem, para preencher o formulário e listar as obras
            if (!estado.carregando && (formularioNovo || item != null)) {
                ParticipanteBottomSheet(
                    modifier = Modifier.fillMaxWidth(),
                    id = id,
                    participante = if (formularioNovo) null else item?.funcionario,
                    fotoAtual = item?.foto,
                    obras = estado.obras,
                    obrasIniciais = if (formularioNovo) setOfNotNull(obraFiltrada?.id) else item?.obraIds.orEmpty(),
                    salvando = salvamento.salvando,
                    erro = salvamento.erro,
                    onDismissRequest = { formularioId = null },
                    onSalvar = { dados, fotoNova, removerFoto ->
                        viewModel.salvar(id, formularioNovo, dados, fotoNova, removerFoto)
                    }
                )
            }
        }

        estado.participantes.firstOrNull { it.funcionario.id == excluirId }?.let { item ->
            AlertDialog(
                onDismissRequest = { excluirId = null },
                title = { Text("Excluir participante?") },
                text = { Text("O participante \"${item.funcionario.nome}\" será removido.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            excluirId = null
                            viewModel.excluir(item.funcionario)
                        }
                    ) { Text("Excluir", color = Color.Red) }
                },
                dismissButton = {
                    TextButton(onClick = { excluirId = null }) { Text("Cancelar") }
                }
            )
        }
    }
}

@Composable
private fun ParticipanteCard(item: ParticipanteItem, onEditar: () -> Unit, onExcluir: () -> Unit) {
    val participante = item.funcionario
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarParticipante(nome = participante.nome, foto = item.foto, tamanho = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = participante.nome,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = participante.funcao,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.obraTitulos.joinToString().ifEmpty { "Sem obra" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onEditar) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Editar participante",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onExcluir) {
                Icon(Icons.Default.Delete, contentDescription = "Excluir participante", tint = Color.Red)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ParticipanteCardPreview() {
    PlanoObraTheme {
        ParticipanteCard(
            item = ParticipanteItem(
                funcionario = FuncionarioEntity(id = "1", nome = "João Batista", funcao = "Pedreiro"),
                obraTitulos = listOf("Residencial Jardins", "Galpão Industrial")
            ),
            onEditar = {},
            onExcluir = {}
        )
    }
}
