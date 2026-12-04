package com.example.planoobra.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.funcionarios.FuncionariosViewModel
import com.example.planoobra.materiais.MateriaisViewModel
import com.example.planoobra.models.estoqueBaixo
import com.example.planoobra.navigation.Aba
import com.example.planoobra.navigation.DetalheEstoque
import com.example.planoobra.navigation.FormularioObra
import com.example.planoobra.obras.ObrasViewModel
import com.example.planoobra.ocorrencias.OcorrenciasViewModel
import com.example.planoobra.screens.telasscreens.DetalheEstoqueScreen
import com.example.planoobra.screens.telasscreens.HistoricoScreen
import com.example.planoobra.screens.telasscreens.HomeScreen
import com.example.planoobra.screens.telasscreens.MateriaisScreen
import com.example.planoobra.screens.telasscreens.ObraFormScreen
import com.example.planoobra.screens.telasscreens.OcorrenciasScreen
import com.example.planoobra.screens.telasscreens.PainelObraScreen
import com.example.planoobra.screens.telasscreens.ParticipantesScreen
import com.example.planoobra.screens.telasscreens.ProfileScreen
import com.example.planoobra.ui.theme.AzulObra
import com.example.planoobra.ui.theme.BordaSutil
import com.example.planoobra.ui.theme.Branco
import com.example.planoobra.ui.theme.CinzaFundo
import com.example.planoobra.ui.theme.TextoSecundario
import java.util.UUID

private const val ABA_ESTOQUE = 1

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TelasScreen(
    onLogout: () -> Unit = {},
    materiaisViewModel: MateriaisViewModel = viewModel(),
    obrasViewModel: ObrasViewModel = viewModel(),
    funcionariosViewModel: FuncionariosViewModel = viewModel(),
    ocorrenciasViewModel: OcorrenciasViewModel = viewModel()
) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rota = entrada?.destination?.route
    val noDetalhe = rota == DetalheEstoque.ROUTE
    // A página da obra tem as próprias barras
    val naPaginaDaObra = rota == FormularioObra.ROUTE
    val abaAtual = if (noDetalhe) Aba.Materiais else Aba.entries.firstOrNull { it.route == rota } ?: Aba.Painel

    val estadoMateriais by materiaisViewModel.estado.collectAsState()
    val estadoObras by obrasViewModel.estado.collectAsState()
    val estadoOcorrencias by ocorrenciasViewModel.estado.collectAsState()
    val obras = remember(estadoObras.obras) { estadoObras.obras.map { it.obra } }
    val itensBaixos = estadoMateriais.estoque.count { it.estoqueBaixo }
    var abaMateriais by rememberSaveable { mutableIntStateOf(0) }
    var mostrarMais by remember { mutableStateOf(false) }

    val usuarioAtual = AuthViewModel.currentUser ?: DemoUser()
    val iniciaisUsuario = usuarioAtual.displayName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "U" }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CinzaFundo,
        topBar = {
            if (!naPaginaDaObra) {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Branco,
                            titleContentColor = AzulObra
                        ),
                        title = {
                            Text(
                                text = if (noDetalhe) "Item do estoque" else abaAtual.titulo,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (noDetalhe) {
                                IconButton(onClick = { nav.popBackStack() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Voltar",
                                        tint = AzulObra
                                    )
                                }
                            }
                        },
                        actions = {
                            if (abaAtual != Aba.Perfil) {
                                IconButton(
                                    onClick = { nav.irPara(Aba.Perfil) },
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = AzulObra.copy(alpha = 0.12f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = iniciaisUsuario,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = AzulObra
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = BordaSutil)
                }
            }
        },
        bottomBar = {
            if (!naPaginaDaObra) {
                Column {
                    HorizontalDivider(color = BordaSutil)
                    NavigationBar(
                        containerColor = Branco,
                        tonalElevation = 0.dp
                    ) {
                        Aba.entries.filter { it.naBarra }.forEach { aba ->
                            val isSelected = aba == abaAtual
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    // Tocar na aba já aberta volta para o início dela
                                    if (aba == abaAtual) nav.popBackStack(aba.route, inclusive = false)
                                    else nav.irPara(aba)
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (aba == Aba.Materiais && itensBaixos > 0) Badge { Text("$itensBaixos") }
                                        }
                                    ) { Icon(aba.icone, contentDescription = null) }
                                },
                                label = {
                                    Text(
                                        text = aba.rotulo,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AzulObra,
                                    selectedTextColor = AzulObra,
                                    indicatorColor = AzulObra.copy(alpha = 0.10f),
                                    unselectedIconColor = TextoSecundario,
                                    unselectedTextColor = TextoSecundario
                                )
                            )
                        }
                        NavigationBarItem(
                            selected = !abaAtual.naBarra,
                            onClick = { mostrarMais = true },
                            icon = { Icon(Icons.Default.MoreHoriz, contentDescription = null) },
                            label = {
                                Text(
                                    text = "Mais",
                                    fontWeight = if (!abaAtual.naBarra) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AzulObra,
                                selectedTextColor = AzulObra,
                                indicatorColor = AzulObra.copy(alpha = 0.10f),
                                unselectedIconColor = TextoSecundario,
                                unselectedTextColor = TextoSecundario
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = Aba.Painel.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Aba.Painel.route) {
                PainelObraScreen(
                    obras = obras,
                    materiaisViewModel = materiaisViewModel,
                    ocorrencias = estadoOcorrencias.ocorrencias,
                    onAbrirEstoque = {
                        abaMateriais = ABA_ESTOQUE
                        nav.irPara(Aba.Materiais, restaurar = false)
                    }
                )
            }
            composable(Aba.Inicio.route) {
                fun abrirObra(id: String, nova: Boolean) {
                    obrasViewModel.limparSalvamento()
                    nav.navigate(FormularioObra.rota(id, nova)) { launchSingleTop = true }
                }
                HomeScreen(
                    viewModel = obrasViewModel,
                    onNovaObra = { abrirObra("obra_${UUID.randomUUID()}", true) },
                    onEditarObra = { abrirObra(it, false) }
                )
            }
            composable(FormularioObra.ROUTE) { destino ->
                ObraFormScreen(
                    obraId = destino.arguments?.getString(FormularioObra.ARG_ID).orEmpty(),
                    nova = destino.arguments?.getString(FormularioObra.ARG_NOVA).toBoolean(),
                    obrasViewModel = obrasViewModel,
                    funcionariosViewModel = funcionariosViewModel,
                    onFechar = { nav.popBackStack(Aba.Inicio.route, inclusive = false) }
                )
            }
            composable(Aba.Materiais.route) {
                MateriaisScreen(
                    viewModel = materiaisViewModel,
                    abaSelecionada = abaMateriais,
                    onAbaChange = { abaMateriais = it },
                    onAbrirItem = { id ->
                        nav.navigate(DetalheEstoque.rota(id)) { launchSingleTop = true }
                    }
                )
            }
            composable(DetalheEstoque.ROUTE) { destino ->
                DetalheEstoqueScreen(
                    itemId = destino.arguments?.getString(DetalheEstoque.ARG_ID).orEmpty(),
                    viewModel = materiaisViewModel,
                    onVoltar = { nav.popBackStack(Aba.Materiais.route, inclusive = false) }
                )
            }
            composable(Aba.Equipe.route) { ParticipantesScreen(viewModel = funcionariosViewModel) }
            composable(Aba.Ocorrencias.route) {
                OcorrenciasScreen(obras = obras, viewModel = ocorrenciasViewModel)
            }
            composable(Aba.Historico.route) { HistoricoScreen() }
            composable(Aba.Perfil.route) {
                val idsObras = obras.mapTo(HashSet()) { it.id }
                ProfileScreen(
                    obras = obras,
                    totalPedidos = estadoMateriais.pedidos.size,
                    totalOcorrencias = estadoOcorrencias.ocorrencias.count { it.obraId in idsObras },
                    onLogout = onLogout
                )
            }
        }
    }

    if (mostrarMais) {
        ModalBottomSheet(
            onDismissRequest = { mostrarMais = false },
            containerColor = Branco
        ) {
            Aba.entries.filterNot { it.naBarra }.forEach { aba ->
                ListItem(
                    headlineContent = { Text(aba.rotulo) },
                    leadingContent = { Icon(aba.icone, contentDescription = null, tint = AzulObra) },
                    modifier = Modifier.clickable {
                        mostrarMais = false
                        nav.irPara(aba)
                    }
                )
            }
        }
    }
}

// Cada aba guarda o próprio estado, e o botão Voltar do celular leva ao Painel
private fun NavHostController.irPara(aba: Aba, restaurar: Boolean = true) {
    navigate(aba.route) {
        popUpTo(Aba.Painel.route) { saveState = true }
        launchSingleTop = true
        restoreState = restaurar
    }
}
