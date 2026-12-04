package com.example.planoobra.screens.telasscreens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.planoobra.components.AvatarParticipante
import com.example.planoobra.components.ParticipanteBottomSheet
import com.example.planoobra.funcionarios.FuncionariosViewModel
import com.example.planoobra.funcionarios.ParticipanteItem
import com.example.planoobra.obras.DadosObra
import com.example.planoobra.obras.ObraItem
import com.example.planoobra.obras.ObrasViewModel
import java.util.UUID

private const val TAMANHO_MAXIMO_TITULO = 80
private const val ABA_DADOS = 0
private const val ABA_PARTICIPANTES = 1
private val statusObra = listOf("Em andamento", "Pausada", "Concluída")

/** Página de cadastro e edição de uma obra, com os dados e a equipe em abas. */
@Composable
fun ObraFormScreen(
    obraId: String,
    nova: Boolean,
    obrasViewModel: ObrasViewModel,
    funcionariosViewModel: FuncionariosViewModel,
    onFechar: () -> Unit
) {
    val estadoObras by obrasViewModel.estado.collectAsState()
    val estadoEquipe by funcionariosViewModel.estado.collectAsState()
    val salvamento by obrasViewModel.salvamento.collectAsState()

    LaunchedEffect(salvamento.idConcluido) {
        if (salvamento.idConcluido == obraId) {
            obrasViewModel.limparSalvamento()
            onFechar()
        }
    }

    val item = estadoObras.obras.firstOrNull { it.obra.id == obraId }
    val carregando = estadoObras.carregando || estadoEquipe.carregando
    LaunchedEffect(carregando, item == null) {
        // A obra em edição deixou de existir
        if (!carregando && !nova && item == null) onFechar()
    }

    // Os campos só são criados com os dados carregados, para nascerem preenchidos
    if (carregando || (!nova && item == null)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    FormularioDaObra(
        obraId = obraId,
        item = if (nova) null else item,
        participantes = estadoEquipe.participantes,
        obrasPorId = estadoEquipe.obras.associate { it.id to it.titulo },
        salvando = salvamento.salvando,
        erro = salvamento.erro,
        funcionariosViewModel = funcionariosViewModel,
        onSalvar = { dados, fotoNova, removerFoto, equipe ->
            obrasViewModel.salvar(obraId, nova, dados, fotoNova, removerFoto, equipe)
        },
        onFechar = {
            obrasViewModel.limparSalvamento()
            onFechar()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormularioDaObra(
    obraId: String,
    item: ObraItem?,
    participantes: List<ParticipanteItem>,
    obrasPorId: Map<String, String>,
    salvando: Boolean,
    erro: String?,
    funcionariosViewModel: FuncionariosViewModel,
    onSalvar: (dados: DadosObra, fotoNova: String?, removerFoto: Boolean, equipe: Set<String>) -> Unit,
    onFechar: () -> Unit
) {
    val obra = item?.obra
    val equipeAtual = participantes.filter { obraId in it.obraIds }.mapTo(HashSet()) { it.funcionario.id }

    // rememberSaveable: o que foi digitado sobrevive a girar a tela e a voltar da galeria
    var aba by rememberSaveable { mutableIntStateOf(ABA_DADOS) }
    var titulo by rememberSaveable { mutableStateOf(obra?.titulo.orEmpty()) }
    var descricao by rememberSaveable { mutableStateOf(obra?.descricao.orEmpty()) }
    var localizacao by rememberSaveable { mutableStateOf(obra?.localizacao.orEmpty()) }
    var status by rememberSaveable { mutableStateOf(obra?.status ?: statusObra.first()) }
    var fotoNova by rememberSaveable { mutableStateOf<String?>(null) }
    var removerFoto by rememberSaveable { mutableStateOf(false) }
    var marcados by rememberSaveable { mutableStateOf(ArrayList(equipeAtual)) }
    var busca by rememberSaveable { mutableStateOf("") }
    var novoParticipanteId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmarDescarte by rememberSaveable { mutableStateOf(false) }

    val salvamentoParticipante by funcionariosViewModel.salvamento.collectAsState()
    val aviso by funcionariosViewModel.aviso.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Participante criado nesta página já volta marcado
    LaunchedEffect(salvamentoParticipante.idConcluido) {
        val concluido = salvamentoParticipante.idConcluido ?: return@LaunchedEffect
        if (concluido == novoParticipanteId) {
            marcados = ArrayList(marcados + concluido)
            novoParticipanteId = null
        }
        funcionariosViewModel.limparSalvamento()
    }
    LaunchedEffect(aviso) {
        val mensagem = aviso ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(mensagem)
        funcionariosViewModel.avisoExibido()
    }

    val existentes = participantes.mapTo(HashSet()) { it.funcionario.id }
    val equipeMarcada = marcados.filterTo(HashSet()) { it in existentes }

    val alterado = titulo != obra?.titulo.orEmpty() ||
        descricao != obra?.descricao.orEmpty() ||
        localizacao != obra?.localizacao.orEmpty() ||
        status != (obra?.status ?: statusObra.first()) ||
        fotoNova != null || removerFoto ||
        equipeMarcada != equipeAtual

    fun voltar() {
        when {
            salvando -> Unit
            alterado -> confirmarDescarte = true
            else -> onFechar()
        }
    }
    BackHandler { voltar() }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            fotoNova = uri.toString()
            removerFoto = false
        }
    }
    val previa: Any? = fotoNova?.let(Uri::parse) ?: item?.foto.takeUnless { removerFoto }

    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(if (obra == null) "Nova obra" else "Editar obra") },
                    navigationIcon = {
                        IconButton(onClick = { voltar() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                )
                PrimaryTabRow(selectedTabIndex = aba) {
                    Tab(
                        selected = aba == ABA_DADOS,
                        onClick = { aba = ABA_DADOS },
                        text = { Text("Dados") }
                    )
                    Tab(
                        selected = aba == ABA_PARTICIPANTES,
                        onClick = { aba = ABA_PARTICIPANTES },
                        text = { Text("Equipe (${equipeMarcada.size})") }
                    )
                }
            }
        },
        bottomBar = {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                val motivo = erro ?: "Informe o nome da obra na aba Dados.".takeIf { titulo.isBlank() }
                motivo?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = {
                        onSalvar(
                            DadosObra(titulo, descricao, localizacao, status),
                            fotoNova,
                            removerFoto,
                            equipeMarcada
                        )
                    },
                    enabled = titulo.isNotBlank() && !salvando,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = if (salvando) "Salvando…" else "Salvar obra",
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    ) { padding ->
        if (aba == ABA_DADOS) {
            AbaDados(
                titulo = titulo,
                onTitulo = { titulo = it.take(TAMANHO_MAXIMO_TITULO) },
                descricao = descricao,
                onDescricao = { descricao = it },
                localizacao = localizacao,
                onLocalizacao = { localizacao = it },
                status = status,
                onStatus = { status = it },
                previa = previa,
                podeEditar = !salvando,
                onEscolherFoto = {
                    galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemoverFoto = {
                    fotoNova = null
                    removerFoto = true
                },
                modifier = Modifier.padding(padding)
            )
        } else {
            AbaEquipe(
                obraId = obraId,
                participantes = participantes,
                marcados = equipeMarcada,
                obrasPorId = obrasPorId,
                busca = busca,
                onBusca = { busca = it },
                onMarcar = { id, marcar ->
                    marcados = ArrayList(if (marcar) marcados + id else marcados - id)
                },
                onNovo = {
                    funcionariosViewModel.limparSalvamento()
                    novoParticipanteId = "func_${UUID.randomUUID()}"
                },
                modifier = Modifier.padding(padding)
            )
        }
    }

    novoParticipanteId?.let { id ->
        ParticipanteBottomSheet(
            id = id,
            participante = null,
            fotoAtual = null,
            obras = emptyList(),
            obrasIniciais = emptySet(),
            mostrarObras = false,
            salvando = salvamentoParticipante.salvando,
            erro = salvamentoParticipante.erro,
            onDismissRequest = { novoParticipanteId = null },
            onSalvar = { dados, foto, remover ->
                funcionariosViewModel.salvar(id, true, dados, foto, remover)
            }
        )
    }

    if (confirmarDescarte) {
        AlertDialog(
            onDismissRequest = { confirmarDescarte = false },
            title = { Text("Descartar alterações?") },
            text = { Text("O que foi alterado nesta obra não será salvo.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarDescarte = false
                        onFechar()
                    }
                ) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDescarte = false }) { Text("Continuar editando") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbaDados(
    titulo: String,
    onTitulo: (String) -> Unit,
    descricao: String,
    onDescricao: (String) -> Unit,
    localizacao: String,
    onLocalizacao: (String) -> Unit,
    status: String,
    onStatus: (String) -> Unit,
    previa: Any?,
    podeEditar: Boolean,
    onEscolherFoto: () -> Unit,
    onRemoverFoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            // O ícone fica por baixo e aparece se não houver foto ou se ela não abrir
            Icon(
                Icons.Default.Apartment,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            if (previa != null) {
                AsyncImage(
                    model = previa,
                    contentDescription = "Foto da obra",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onEscolherFoto, enabled = podeEditar) { Text("Escolher da galeria") }
            if (previa != null) {
                TextButton(onClick = onRemoverFoto, enabled = podeEditar) { Text("Remover foto") }
            }
        }
        OutlinedTextField(
            value = titulo,
            onValueChange = onTitulo,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nome da obra") },
            shape = MaterialTheme.shapes.large,
            singleLine = true
        )
        OutlinedTextField(
            value = descricao,
            onValueChange = onDescricao,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Descrição") },
            shape = MaterialTheme.shapes.large,
            minLines = 3
        )
        OutlinedTextField(
            value = localizacao,
            onValueChange = onLocalizacao,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Localização") },
            shape = MaterialTheme.shapes.large,
            singleLine = true
        )
        Text("Status")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            statusObra.forEach { opcao ->
                FilterChip(
                    selected = status == opcao,
                    onClick = { onStatus(opcao) },
                    label = { Text(opcao) }
                )
            }
        }
    }
}

@Composable
private fun AbaEquipe(
    obraId: String,
    participantes: List<ParticipanteItem>,
    marcados: Set<String>,
    obrasPorId: Map<String, String>,
    busca: String,
    onBusca: (String) -> Unit,
    onMarcar: (String, Boolean) -> Unit,
    onNovo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val termo = busca.trim()
    val visiveis = participantes.filter {
        it.funcionario.nome.contains(termo, ignoreCase = true) ||
            it.funcionario.funcao.contains(termo, ignoreCase = true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = busca,
                    onValueChange = onBusca,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar por nome ou função") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = MaterialTheme.shapes.large,
                    singleLine = true
                )
                OutlinedButton(onClick = onNovo, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Novo participante", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        if (visiveis.isEmpty()) {
            item {
                MensagemVazia(
                    texto = if (participantes.isEmpty()) {
                        "Nenhum participante cadastrado."
                    } else {
                        "Nenhum participante encontrado."
                    }
                )
            }
        }
        items(visiveis, key = { it.funcionario.id }) { item ->
            val funcionario = item.funcionario
            val marcado = funcionario.id in marcados
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = marcado, role = Role.Checkbox) { onMarcar(funcionario.id, it) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Checkbox(checked = marcado, onCheckedChange = null)
                AvatarParticipante(nome = funcionario.nome, foto = item.foto, tamanho = 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        funcionario.nome,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        funcionario.funcao,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val outras = item.obraIds.filter { it != obraId }.mapNotNull(obrasPorId::get).sorted()
                    if (outras.isNotEmpty()) {
                        Text(
                            "Também em: ${outras.joinToString()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
