package com.example.planoobra.screens.telasscreens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.R
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.components.CleanCard
import com.example.planoobra.components.StatusBadge
import com.example.planoobra.firebase.FirebaseRepository
import com.example.planoobra.firebase.OcorrenciaRepository
import com.example.planoobra.firebase.PedidoMaterialRepository
import com.example.planoobra.firebase.TarefaRepository
import com.example.planoobra.models.Obra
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
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val usuario = AuthViewModel.currentUser ?: DemoUser()
    val obras = FirebaseRepository.obras
    val tarefasConcluidas = TarefaRepository.tarefas.count { it.status == "Concluída" }
    val totalTarefas = TarefaRepository.tarefas.size
    val totalPedidos = PedidoMaterialRepository.pedidos.size
    val totalOcorrencias = OcorrenciaRepository.ocorrencias.size

    ProfileContent(
        usuario = usuario,
        obras = obras,
        tarefasConcluidas = tarefasConcluidas,
        totalTarefas = totalTarefas,
        totalPedidos = totalPedidos,
        totalOcorrencias = totalOcorrencias,
        onSalvarPerfil = { novoUsuario ->
            AuthViewModel.updateCurrentUser(novoUsuario)
        },
        onLogout = onLogout,
        modifier = modifier
    )
}

@Composable
fun ProfileContent(
    usuario: DemoUser,
    obras: List<Obra>,
    tarefasConcluidas: Int,
    totalTarefas: Int,
    totalPedidos: Int,
    totalOcorrencias: Int,
    onSalvarPerfil: (DemoUser) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrarEditarPerfil by remember { mutableStateOf(false) }
    var confirmarLogout by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier,
        containerColor = CinzaFundo,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Cabeçalho limpo + métricas consolidadas em um único card
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AzulObra.copy(alpha = 0.08f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.profile_2),
                                contentDescription = "Foto do perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = usuario.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AzulObra,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = usuario.cargo,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            StatusBadge(text = usuario.crea, color = LaranjaObra)
                        }
                    }

                    HorizontalDivider(color = BordaSutil)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        EstatisticaCompacta(obras.size.toString(), "Obras", AzulObra, Modifier.weight(1f))
                        EstatisticaCompacta("$tarefasConcluidas/$totalTarefas", "Tarefas", VerdeSucesso, Modifier.weight(1f))
                        EstatisticaCompacta(totalPedidos.toString(), "Pedidos", LaranjaObra, Modifier.weight(1f))
                        EstatisticaCompacta(totalOcorrencias.toString(), "Registros", AmareloAviso, Modifier.weight(1f))
                    }
                }
            }

            // 2. Dados Profissionais (com um único botão Editar claro)
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dados profissionais",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AzulObra
                        )
                        TextButton(onClick = { mostrarEditarPerfil = true }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Editar perfil",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Editar")
                        }
                    }

                    InfoPerfilRow(Icons.Default.Email, "E-mail", usuario.email)
                    HorizontalDivider(color = BordaSutil)
                    InfoPerfilRow(Icons.Default.Phone, "Telefone", usuario.telefone)
                    HorizontalDivider(color = BordaSutil)
                    InfoPerfilRow(Icons.Default.Badge, "Registro", usuario.crea)
                    HorizontalDivider(color = BordaSutil)
                    InfoPerfilRow(Icons.Default.Engineering, "Função", usuario.cargo)
                    HorizontalDivider(color = BordaSutil)
                    InfoPerfilRow(Icons.Default.Apartment, "Empresa", usuario.empresa)
                }
            }

            // 3. Obras vinculadas
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Obras sob responsabilidade (${obras.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AzulObra
                    )

                    if (obras.isEmpty()) {
                        Text(
                            text = "Nenhuma obra vinculada no momento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario
                        )
                    } else {
                        obras.forEachIndexed { index, obra ->
                            if (index > 0) {
                                HorizontalDivider(color = BordaSutil)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = obra.titulo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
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
                                }
                                StatusBadge(
                                    text = obra.status,
                                    color = if (obra.status == "Concluída") VerdeSucesso else LaranjaObra
                                )
                            }
                        }
                    }
                }
            }

            // 4. Sair da conta
            OutlinedButton(
                onClick = { confirmarLogout = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VermelhoAlerta.copy(alpha = 0.4f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VermelhoAlerta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Sair da conta", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))
        }

        if (mostrarEditarPerfil) {
            EditarPerfilBottomSheet(
                usuario = usuario,
                onDismissRequest = { mostrarEditarPerfil = false },
                onConfirmClick = { atualizado ->
                    onSalvarPerfil(atualizado)
                    mostrarEditarPerfil = false
                    scope.launch {
                        snackbarHostState.showSnackbar("Perfil atualizado com sucesso!")
                    }
                }
            )
        }

        if (confirmarLogout) {
            AlertDialog(
                onDismissRequest = { confirmarLogout = false },
                title = { Text("Sair da conta?") },
                text = { Text("Você voltará para a tela inicial de login do PlanoObra.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmarLogout = false
                            onLogout()
                        }
                    ) {
                        Text("Sair", color = VermelhoAlerta, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmarLogout = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun EstatisticaCompacta(
    valor: String,
    legenda: String,
    cor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = cor
        )
        Text(
            text = legenda,
            style = MaterialTheme.typography.labelSmall,
            color = TextoSecundario
        )
    }
}

@Composable
private fun InfoPerfilRow(
    icone: ImageVector,
    rotulo: String,
    valor: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = AzulObra.copy(alpha = 0.08f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icone,
                    contentDescription = rotulo,
                    tint = AzulObra,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rotulo,
                style = MaterialTheme.typography.labelSmall,
                color = TextoSecundario
            )
            Text(
                text = valor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditarPerfilBottomSheet(
    usuario: DemoUser,
    onDismissRequest: () -> Unit,
    onConfirmClick: (DemoUser) -> Unit
) {
    var nome by remember { mutableStateOf(usuario.displayName) }
    var cargo by remember { mutableStateOf(usuario.cargo) }
    var crea by remember { mutableStateOf(usuario.crea) }
    var telefone by remember { mutableStateOf(usuario.telefone) }
    var empresa by remember { mutableStateOf(usuario.empresa) }
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Editar perfil",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it },
                label = { Text("Nome completo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = cargo,
                onValueChange = { cargo = it },
                label = { Text("Cargo / Função") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = crea,
                onValueChange = { crea = it },
                label = { Text("Registro Profissional (CREA / CAU)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = telefone,
                onValueChange = { telefone = it },
                label = { Text("Telefone / WhatsApp") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = empresa,
                onValueChange = { empresa = it },
                label = { Text("Construtora / Empresa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onConfirmClick(
                        usuario.copy(
                            displayName = nome.trim(),
                            cargo = cargo.trim(),
                            crea = crea.trim(),
                            telefone = telefone.trim(),
                            empresa = empresa.trim()
                        )
                    )
                },
                enabled = nome.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LaranjaObra),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Salvar alterações",
                    color = Branco,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(6.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    PlanoObraTheme {
        ProfileContent(
            usuario = DemoUser(),
            obras = FirebaseRepository.obras,
            tarefasConcluidas = 1,
            totalTarefas = 5,
            totalPedidos = 5,
            totalOcorrencias = 4,
            onSalvarPerfil = {},
            onLogout = {}
        )
    }
}
