package com.example.planoobra.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.planoobra.auth.AuthViewModel
import com.example.planoobra.auth.DemoUser
import com.example.planoobra.components.SegmentedToggle
import com.example.planoobra.screens.telasscreens.HistoricoScreen
import com.example.planoobra.screens.telasscreens.HomeScreen
import com.example.planoobra.screens.telasscreens.MateriaisScreen
import com.example.planoobra.screens.telasscreens.OcorrenciasScreen
import com.example.planoobra.screens.telasscreens.PainelObraScreen
import com.example.planoobra.screens.telasscreens.ParticipantesScreen
import com.example.planoobra.screens.telasscreens.ProfileScreen
import com.example.planoobra.ui.theme.AzulObra
import com.example.planoobra.ui.theme.BordaSutil
import com.example.planoobra.ui.theme.Branco
import com.example.planoobra.ui.theme.CinzaFundo
import com.example.planoobra.ui.theme.PlanoObraTheme
import com.example.planoobra.ui.theme.TextoSecundario

private enum class MainTab(
    val title: String,
    val navLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Painel("Painel", "Painel", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    Obras("Obras e Tarefas", "Obras", Icons.Filled.Assignment, Icons.Outlined.Assignment),
    Canteiro("Canteiro", "Canteiro", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    Equipe("Equipe e Histórico", "Equipe", Icons.Filled.Groups, Icons.Outlined.Groups)
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TelasScreen(
    onLogout: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(MainTab.Painel) }
    var canteiroSubTab by remember { mutableIntStateOf(0) } // 0 = Materiais, 1 = Ocorrências
    var equipeSubTab by remember { mutableIntStateOf(0) } // 0 = Participantes, 1 = Histórico
    var showingProfile by remember { mutableStateOf(false) }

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
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Branco,
                        titleContentColor = AzulObra
                    ),
                    navigationIcon = {
                        if (showingProfile) {
                            IconButton(onClick = { showingProfile = false }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Voltar",
                                    tint = AzulObra
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = if (showingProfile) "Perfil" else selectedTab.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        if (!showingProfile) {
                            IconButton(
                                onClick = { showingProfile = true },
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
        },
        bottomBar = {
            if (!showingProfile) {
                Column {
                    HorizontalDivider(color = BordaSutil)
                    NavigationBar(
                        containerColor = Branco,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.navLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.navLabel,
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
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showingProfile) {
                ProfileScreen(onLogout = onLogout)
            } else {
                when (selectedTab) {
                    MainTab.Painel -> PainelObraScreen()
                    MainTab.Obras -> HomeScreen()
                    MainTab.Canteiro -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SegmentedToggle(
                                options = listOf("Materiais", "Ocorrências"),
                                selectedIndex = canteiroSubTab,
                                onSelect = { canteiroSubTab = it }
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (canteiroSubTab == 0) {
                                    MateriaisScreen()
                                } else {
                                    OcorrenciasScreen()
                                }
                            }
                        }
                    }
                    MainTab.Equipe -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SegmentedToggle(
                                options = listOf("Participantes", "Histórico"),
                                selectedIndex = equipeSubTab,
                                onSelect = { equipeSubTab = it }
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (equipeSubTab == 0) {
                                    ParticipantesScreen()
                                } else {
                                    HistoricoScreen()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun AppPreview() {
    PlanoObraTheme {
        TelasScreen()
    }
}
