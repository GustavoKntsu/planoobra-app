package com.example.planoobra.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.funcionarios.DadosFuncionario
import com.example.planoobra.models.Obra
import com.example.planoobra.models.funcoesParticipante
import java.io.File

private const val TAMANHO_MAXIMO_NOME = 80

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ParticipanteBottomSheet(
    id: String,
    participante: FuncionarioEntity?,
    fotoAtual: File?,
    obras: List<Obra>,
    obrasIniciais: Set<String>,
    salvando: Boolean,
    erro: String?,
    onDismissRequest: () -> Unit,
    onSalvar: (dados: DadosFuncionario, fotoNova: String?, removerFoto: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    mostrarObras: Boolean = true
) {
    // rememberSaveable: o que foi digitado sobrevive a girar a tela e a voltar da galeria
    var nome by rememberSaveable(id) { mutableStateOf(participante?.nome.orEmpty()) }
    var funcao by rememberSaveable(id) { mutableStateOf(participante?.funcao.orEmpty()) }
    var marcadas by rememberSaveable(id) { mutableStateOf(ArrayList(obrasIniciais)) }
    var fotoNova by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var removerFoto by rememberSaveable(id) { mutableStateOf(false) }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            fotoNova = uri.toString()
            removerFoto = false
        }
    }
    val previa: Any? = fotoNova?.let(Uri::parse) ?: fotoAtual.takeUnless { removerFoto }
    // Obra excluída com o formulário aberto deixa de contar
    val obrasMarcadas = obras.filter { it.id in marcadas }.mapTo(HashSet()) { it.id }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (participante == null) "Novo participante" else "Editar participante",
                style = MaterialTheme.typography.titleLarge
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarParticipante(nome = nome, foto = previa, tamanho = 80.dp)
                Column {
                    TextButton(
                        onClick = {
                            galeria.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !salvando
                    ) { Text("Escolher da galeria") }
                    if (previa != null) {
                        TextButton(
                            onClick = {
                                fotoNova = null
                                removerFoto = true
                            },
                            enabled = !salvando
                        ) { Text("Remover foto") }
                    }
                }
            }

            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it.take(TAMANHO_MAXIMO_NOME) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nome") },
                shape = MaterialTheme.shapes.large,
                singleLine = true
            )
            OutlinedTextField(
                value = funcao,
                onValueChange = { funcao = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Função") },
                placeholder = { Text("Ex.: Pedreiro") },
                shape = MaterialTheme.shapes.large,
                singleLine = true
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                funcoesParticipante.forEach { opcao ->
                    FilterChip(
                        selected = funcao.equals(opcao, ignoreCase = true),
                        onClick = { funcao = opcao },
                        label = { Text(opcao) }
                    )
                }
            }

            if (mostrarObras) {
                Text(if (obrasMarcadas.isEmpty()) "Obras: sem obra" else "Obras (${obrasMarcadas.size})")
                if (obras.isEmpty()) {
                    Text("Nenhuma obra cadastrada.", style = MaterialTheme.typography.bodySmall)
                }
                Column {
                    obras.forEach { obra ->
                        val marcada = obra.id in obrasMarcadas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(value = marcada, role = Role.Checkbox) { marcar ->
                                    marcadas = ArrayList(if (marcar) marcadas + obra.id else marcadas - obra.id)
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Checkbox(checked = marcada, onCheckedChange = null)
                            Text(obra.titulo, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            val motivo = erro ?: when {
                nome.isBlank() -> "Informe o nome do participante."
                funcao.isBlank() -> "Informe a função."
                else -> null
            }
            Button(
                onClick = {
                    onSalvar(DadosFuncionario(nome, funcao, obrasMarcadas), fotoNova, removerFoto)
                },
                enabled = nome.isNotBlank() && funcao.isNotBlank() && !salvando,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    text = if (salvando) "Salvando…" else "Salvar participante",
                    modifier = Modifier.padding(8.dp)
                )
            }
            Text(
                text = motivo.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }
}
