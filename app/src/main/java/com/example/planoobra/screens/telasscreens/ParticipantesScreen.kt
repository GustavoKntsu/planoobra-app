package com.example.planoobra.screens.telasscreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.components.CleanCard
import com.example.planoobra.components.EmptyStateCard
import com.example.planoobra.components.FilterChipRow
import com.example.planoobra.components.ItemOverflowMenu
import com.example.planoobra.components.ParticipanteBottomSheet
import com.example.planoobra.firebase.HistoricoRepository
import com.example.planoobra.firebase.ParticipanteRepository
import com.example.planoobra.models.Participante
import com.example.planoobra.ui.theme.AzulObra
import com.example.planoobra.ui.theme.Branco
import com.example.planoobra.ui.theme.CinzaFundo
import com.example.planoobra.ui.theme.LaranjaObra
import com.example.planoobra.ui.theme.PlanoObraTheme
import com.example.planoobra.ui.theme.TextoSecundario
import com.example.planoobra.ui.theme.VermelhoAlerta
import kotlinx.coroutines.launch

@Composable
fun ParticipantesScreen(modifier: Modifier = Modifier) {
    val autor = (AuthViewModel.currentUser ?: DemoUser()).displayName

    ParticipantesContent(
        participantes = ParticipanteRepository.participantes,
        onSalvar = { participante ->
            val jaExistia = ParticipanteRepository.participantes.any { it.id == participante.id }
            ParticipanteRepository.salvar(participante)
            HistoricoRepository.registrar(
                acao = if (jaExistia) "Participante atualizado" else "Participante adicionado",
                autor = autor,
                detalhe = "${participante.nome} — ${participante.funcao}",
                tipo = "Equipe"
            )
        },
        onExcluir = { participante ->
            ParticipanteRepository.excluir(participante)
            HistoricoRepository.registrar(
                acao = "Participante removido",
                autor = autor,
                detalhe = "${participante.nome} — ${participante.funcao}",
                tipo = "Equipe"
            )
        },
        modifier = modifier
    )
}

@Composable
fun ParticipantesContent(
    participantes: List<Participante>,
    onSalvar: (Participante) -> Unit,
    onExcluir: (Participante) -> Unit,
    modifier: Modifier = Modifier
) {
    var filtroFuncao by remember { mutableStateOf("Todos") }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var participanteEmEdicao by remember { mutableStateOf<Participante?>(null) }
    var participanteParaExcluir by remember { mutableStateOf<Participante?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val funcoes = (participantes.map { it.funcao } + filtroFuncao)
        .filter { it != "Todos" }
        .distinct()
        .sorted()
    val participantesFiltrados = participantes
        .filter { filtroFuncao == "Todos" || it.funcao == filtroFuncao }
        .sortedBy { it.nome.lowercase() }

    Scaffold(
        modifier = modifier,
        containerColor = CinzaFundo,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    participanteEmEdicao = null
                    mostrarFormulario = true
                },
                containerColor = LaranjaObra,
                contentColor = Branco
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Adicionar participante")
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
                    options = listOf("Todos") + funcoes,
                    selected = filtroFuncao,
                    onSelect = { filtroFuncao = it },
                    labelFor = { funcao ->
                        val qtd = if (funcao == "Todos") participantes.size
                        else participantes.count { it.funcao == funcao }
                        "$funcao ($qtd)"
                    }
                )
            }

            if (participantesFiltrados.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Groups,
                        title = if (filtroFuncao == "Todos") {
                            "Nenhum participante cadastrado"
                        } else {
                            "Sem participantes em \"$filtroFuncao\""
                        },
                        subtitle = "Toque no botão + para adicionar um integrante à equipe."
                    )
                }
            } else {
                items(items = participantesFiltrados, key = { it.id }) { participante ->
                    val abrirEdicao = {
                        participanteEmEdicao = participante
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
                            Surface(
                                shape = CircleShape,
                                color = AzulObra.copy(alpha = 0.10f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = participante.nome.trim().firstOrNull()?.uppercase() ?: "?",
                                        fontWeight = FontWeight.Bold,
                                        color = AzulObra
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = participante.nome,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AzulObra,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = participante.funcao,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoSecundario,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            ItemOverflowMenu(
                                onEdit = abrirEdicao,
                                onDelete = { participanteParaExcluir = participante }
                            )
                        }
                    }
                }
            }
        }

        if (mostrarFormulario) {
            ParticipanteBottomSheet(
                modifier = Modifier.fillMaxWidth(),
                participante = participanteEmEdicao,
                onDismissRequest = {
                    mostrarFormulario = false
                    participanteEmEdicao = null
                },
                onConfirmClick = { participante ->
                    onSalvar(participante)
                    mostrarFormulario = false
                    participanteEmEdicao = null
                    scope.launch { snackbarHostState.showSnackbar("Participante salvo!") }
                }
            )
        }

        participanteParaExcluir?.let { participante ->
            AlertDialog(
                onDismissRequest = { participanteParaExcluir = null },
                title = { Text("Excluir participante?") },
                text = { Text("O participante \"${participante.nome}\" será removido.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onExcluir(participante)
                            participanteParaExcluir = null
                        }
                    ) {
                        Text("Excluir", color = VermelhoAlerta)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { participanteParaExcluir = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ParticipantesScreenPreview() {
    PlanoObraTheme {
        ParticipantesContent(
            participantes = listOf(
                Participante("João", "Mestre de Obras", "1"),
                Participante("Eng. Carlos Mendes", "Engenheiro", "2"),
                Participante("João Batista", "Pedreiro", "3"),
                Participante("Ricardo Santos", "Armador", "4")
            ),
            onSalvar = {},
            onExcluir = {}
        )
    }
}
