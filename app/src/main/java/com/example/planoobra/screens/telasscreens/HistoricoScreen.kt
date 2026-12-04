package com.example.planoobra.screens.telasscreens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.components.CleanCard
import com.example.planoobra.components.EmptyStateCard
import com.example.planoobra.components.FilterChipRow
import com.example.planoobra.components.StatusBadge
import com.example.planoobra.firebase.HistoricoRepository
import com.example.planoobra.models.EventoHistorico
import com.example.planoobra.models.tiposEventoHistorico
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val centroDoMarcador = 25.dp

@Composable
fun HistoricoScreen(modifier: Modifier = Modifier) {
    HistoricoContent(
        eventos = HistoricoRepository.eventos,
        modifier = modifier
    )
}

@Composable
fun HistoricoContent(
    eventos: List<EventoHistorico>,
    modifier: Modifier = Modifier
) {
    var filtroTipo by remember { mutableStateOf("Todos") }

    val eventosFiltrados = eventos
        .filter { filtroTipo == "Todos" || it.tipo == filtroTipo }
        .sortedByDescending { it.dataHora }

    Scaffold(
        modifier = modifier,
        containerColor = CinzaFundo
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                FilterChipRow(
                    options = listOf("Todos") + tiposEventoHistorico,
                    selected = filtroTipo,
                    onSelect = { filtroTipo = it },
                    labelFor = { it }
                )
                Spacer(Modifier.height(6.dp))
            }

            if (eventosFiltrados.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = if (filtroTipo == "Todos") {
                            "Nenhum evento registrado"
                        } else {
                            "Sem eventos do tipo \"$filtroTipo\""
                        }
                    )
                }
            } else {
                itemsIndexed(items = eventosFiltrados, key = { _, evento -> evento.id }) { indice, evento ->
                    ItemLinhaDoTempo(
                        evento = evento,
                        primeiro = indice == 0,
                        ultimo = indice == eventosFiltrados.lastIndex
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemLinhaDoTempo(
    evento: EventoHistorico,
    primeiro: Boolean,
    ultimo: Boolean
) {
    val cor = corDoTipoEvento(evento.tipo)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!(primeiro && ultimo)) {
                Box(
                    modifier = Modifier
                        .padding(top = if (primeiro) centroDoMarcador else 0.dp)
                        .width(2.dp)
                        .then(
                            if (ultimo) Modifier.height(centroDoMarcador)
                            else Modifier.fillMaxHeight()
                        )
                        .background(BordaSutil)
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 19.dp)
                    .size(12.dp)
                    .background(cor, CircleShape)
                    .border(2.dp, Branco, CircleShape)
            )
        }
        Spacer(Modifier.width(10.dp))
        CleanCard(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatarDataHora(evento.dataHora),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextoSecundario
                    )
                    StatusBadge(text = evento.tipo, color = cor)
                }
                Text(
                    text = evento.acao,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall,
                    color = AzulObra
                )
                if (evento.detalhe.isNotBlank()) {
                    Text(
                        text = evento.detalhe,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "por ${evento.autor}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextoSecundario
                )
            }
        }
    }
}

private fun corDoTipoEvento(tipo: String): Color = when (tipo) {
    "Obra" -> AzulObra
    "Tarefa" -> VerdeSucesso
    "Material" -> LaranjaObra
    "Ocorrência" -> VermelhoAlerta
    "Equipe" -> AmareloAviso
    else -> TextoSecundario
}

private fun formatarDataHora(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.forLanguageTag("pt-BR")).format(Date(millis))

@Preview(showBackground = true)
@Composable
fun HistoricoScreenPreview() {
    PlanoObraTheme {
        HistoricoContent(
            eventos = listOf(
                EventoHistorico("a", 1792755600000, "Participante adicionado", "Eng. Carlos Mendes", "Ana Ribeiro — Eletricista", "Equipe"),
                EventoHistorico("b", 1792748400000, "Ocorrência registrada", "Eng. Carlos Mendes", "Atraso — João Batista", "Ocorrência"),
                EventoHistorico("c", 1792681800000, "Material pedido", "Eng. Carlos Mendes", "Cimento CP-II 50kg — 80 sacos", "Material"),
                EventoHistorico("d", 1792508400000, "Tarefa concluída", "Equipe Topografia", "Terraplenagem e compactação da base", "Tarefa"),
                EventoHistorico("e", 1792321200000, "Obra cadastrada", "Eng. Carlos Mendes", "Galpão Logístico Via Norte", "Obra")
            )
        )
    }
}
