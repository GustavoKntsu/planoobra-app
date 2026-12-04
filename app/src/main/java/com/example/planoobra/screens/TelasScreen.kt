package com.example.planoobra.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.planoobra.materiais.MateriaisViewModel
import com.example.planoobra.models.estoqueBaixo
import com.example.planoobra.navigation.Aba
import com.example.planoobra.navigation.DetalheEstoque
import com.example.planoobra.screens.telasscreens.DetalheEstoqueScreen
import com.example.planoobra.screens.telasscreens.HistoricoScreen
import com.example.planoobra.screens.telasscreens.HomeScreen
import com.example.planoobra.screens.telasscreens.MateriaisScreen
import com.example.planoobra.screens.telasscreens.OcorrenciasScreen
import com.example.planoobra.screens.telasscreens.PainelObraScreen
import com.example.planoobra.screens.telasscreens.ParticipantesScreen
import com.example.planoobra.screens.telasscreens.ProfileScreen

private const val ABA_ESTOQUE = 1

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TelasScreen(
    onLogout: () -> Unit = {},
    materiaisViewModel: MateriaisViewModel = viewModel()
) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rota = entrada?.destination?.route
    val noDetalhe = rota == DetalheEstoque.ROUTE
    val abaAtual = if (noDetalhe) Aba.Materiais else Aba.entries.firstOrNull { it.route == rota } ?: Aba.Painel

    val estadoMateriais by materiaisViewModel.estado.collectAsState()
    val itensBaixos = estadoMateriais.estoque.count { it.estoqueBaixo }
    var abaMateriais by rememberSaveable { mutableIntStateOf(0) }
    var mostrarMais by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(if (noDetalhe) "Item do estoque" else abaAtual.titulo) },
                navigationIcon = {
                    if (noDetalhe) {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                actions = {
                    if (abaAtual != Aba.Perfil) {
                        IconButton(onClick = { nav.irPara(Aba.Perfil) }) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Abrir perfil")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                Aba.entries.filter { it.naBarra }.forEach { aba ->
                    NavigationBarItem(
                        selected = aba == abaAtual,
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
                        label = { Text(aba.rotulo) }
                    )
                }
                NavigationBarItem(
                    selected = !abaAtual.naBarra,
                    onClick = { mostrarMais = true },
                    icon = { Icon(Icons.Default.MoreHoriz, contentDescription = null) },
                    label = { Text("Mais") }
                )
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
                    materiaisViewModel = materiaisViewModel,
                    onAbrirEstoque = {
                        abaMateriais = ABA_ESTOQUE
                        nav.irPara(Aba.Materiais, restaurar = false)
                    }
                )
            }
            composable(Aba.Inicio.route) { HomeScreen() }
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
            composable(Aba.Equipe.route) { ParticipantesScreen() }
            composable(Aba.Ocorrencias.route) { OcorrenciasScreen() }
            composable(Aba.Historico.route) { HistoricoScreen() }
            composable(Aba.Perfil.route) {
                ProfileScreen(totalPedidos = estadoMateriais.pedidos.size, onLogout = onLogout)
            }
        }
    }

    if (mostrarMais) {
        ModalBottomSheet(onDismissRequest = { mostrarMais = false }) {
            Aba.entries.filterNot { it.naBarra }.forEach { aba ->
                ListItem(
                    headlineContent = { Text(aba.rotulo) },
                    leadingContent = { Icon(aba.icone, contentDescription = null) },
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
