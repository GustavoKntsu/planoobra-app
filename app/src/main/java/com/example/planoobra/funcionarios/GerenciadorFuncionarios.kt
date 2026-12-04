package com.example.planoobra.funcionarios

import com.example.planoobra.data.FotoStorage
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.repository.FuncionarioRepository
import com.example.planoobra.data.repository.ObraRepository
import com.example.planoobra.obras.MudancaFoto
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class DadosFuncionario(
    val nome: String,
    val funcao: String,
    /** vazio = sem obra */
    val obraIds: Set<String> = emptySet()
)

/** Regras de gravação e exclusão de funcionários, sem dependência do Android para poderem ser testadas. */
class GerenciadorFuncionarios(
    private val funcionarioRepository: FuncionarioRepository,
    private val obraRepository: ObraRepository,
    private val equipe: VinculosEquipe,
    private val fotoStorage: FotoStorage
) {

    /** Cria ou edita um funcionário. O [id] vem do formulário, para repetir não criar um segundo. */
    suspend fun salvar(
        id: String,
        novo: Boolean,
        dados: DadosFuncionario,
        foto: MudancaFoto
    ): FuncionarioEntity {
        require(id.isNotBlank()) { "Participante sem identificador." }
        val nome = dados.nome.trim()
        val funcao = dados.funcao.trim()
        require(nome.isNotEmpty()) { "Informe o nome do participante." }
        require(funcao.isNotEmpty()) { "Informe a função." }
        val atual = buscar(id)
        check(novo || atual != null) { "Este participante não existe mais." }
        check(dados.obraIds.all { obraRepository.buscarPorId(it) != null }) {
            "Uma das obras escolhidas não existe mais."
        }

        // A foto é copiada antes: se a leitura falhar, nada é gravado
        val novoArquivo = (foto as? MudancaFoto.Nova)?.let {
            fotoStorage.salvar(it.abrir).getOrElse { causa ->
                throw IllegalStateException("Não foi possível ler a foto. Escolha outra imagem.", causa)
            }
        }
        var gravado = false
        try {
            // Parte do registro atual para não perder a presença nem a foto
            val base = atual ?: FuncionarioEntity(id = id, nome = nome, funcao = funcao)
            val salvo = funcionarioRepository.salvar(
                base.copy(
                    nome = nome,
                    funcao = funcao,
                    obraId = obraPrincipal(base.obraId, dados.obraIds),
                    fotoUrl = when (foto) {
                        MudancaFoto.Manter -> base.fotoUrl
                        MudancaFoto.Remover -> ""
                        is MudancaFoto.Nova -> novoArquivo.orEmpty()
                    }
                )
            ).getOrThrow()
            gravado = true
            // Só depois de o banco apontar para a foto nova
            if (foto != MudancaFoto.Manter) fotoStorage.apagar(atual?.fotoUrl)
            equipe.definirObrasDoParticipante(id, dados.obraIds)
            return salvo
        } finally {
            if (!gravado && novoArquivo != null) {
                // A falha pode ter vindo depois da escrita no banco: aí o arquivo está em uso
                withContext(NonCancellable) {
                    if (buscar(id)?.fotoUrl != novoArquivo) fotoStorage.apagar(novoArquivo)
                }
            }
        }
    }

    suspend fun excluir(id: String) {
        val atual = buscar(id) ?: return
        equipe.definirObrasDoParticipante(id, emptySet())
        funcionarioRepository.excluir(id).getOrThrow()
        fotoStorage.apagar(atual.fotoUrl)
    }

    private suspend fun buscar(id: String) =
        funcionarioRepository.observarTodos().first().firstOrNull { it.id == id }
}
