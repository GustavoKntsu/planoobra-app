package com.example.planoobra.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.ui.graphics.vector.ImageVector

// Rotas de antes do login
sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object LoginOptions : Screen("login_options")
    data object SignIn : Screen("sign_in")
    data object SignUp : Screen("sign_up")
    data object Telas : Screen("telas")
}

// Abas do app depois do login
enum class Aba(
    val route: String,
    val titulo: String,
    val rotulo: String,
    val icone: ImageVector,
    val naBarra: Boolean
) {
    Painel("painel", "Painel da Obra (Pendências)", "Painel", Icons.Default.Dashboard, true),
    Inicio("inicio", "Tarefas e Obras", "Início", Icons.Default.Home, true),
    Materiais("materiais", "Materiais e Estoque", "Materiais", Icons.Default.Inventory2, true),
    Equipe("equipe", "Participantes da Obra", "Equipe", Icons.Default.Groups, true),
    // As abaixo ficam dentro do botão "Mais"
    Ocorrencias("ocorrencias", "Ocorrências e Ausências", "Ocorrências", Icons.Default.ReportProblem, false),
    Historico("historico", "Histórico da Obra", "Histórico", Icons.Default.History, false),
    Perfil("perfil", "Perfil", "Perfil", Icons.Default.Person, false)
}

object DetalheEstoque {
    const val ARG_ID = "itemId"
    const val ROUTE = "estoque/{$ARG_ID}"
    fun rota(itemId: String) = "estoque/$itemId"
}

object FormularioObra {
    const val ARG_ID = "obraId"
    const val ARG_NOVA = "nova"
    const val ROUTE = "obra/{$ARG_ID}/{$ARG_NOVA}"
    fun rota(obraId: String, nova: Boolean) = "obra/$obraId/$nova"
}
