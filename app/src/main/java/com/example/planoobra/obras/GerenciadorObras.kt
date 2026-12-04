package com.example.planoobra.obras

import com.example.planoobra.data.FotoStorage
import com.example.planoobra.data.local.dao.ObraFotoDao
import com.example.planoobra.data.local.entity.ObraFotoEntity
import com.example.planoobra.funcionarios.VinculosEquipe
import com.example.planoobra.data.repository.MaterialRepository
import com.example.planoobra.data.repository.ObraRepository
import com.example.planoobra.data.repository.OcorrenciaRepository
import com.example.planoobra.models.Obra
import com.example.planoobra.models.ehItemDeEstoque
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.InputStream

data class DadosObra(
    val titulo: String,
    val descricao: String,
    val localizacao: String,
    val status: String
)

sealed interface MudancaFoto {
    data object Manter : MudancaFoto
    data object Remover : MudancaFoto
    class Nova(val abrir: () -> InputStream?) : MudancaFoto
}

/** O que está ligado a uma obra e é afetado quando ela é excluída. */
data class VinculosObra(
    val funcionarios: Int = 0,
    val pedidos: Int = 0,
    val itensEstoque: Int = 0,
    val tarefas: Int = 0,
    val ocorrencias: Int = 0
)

/** Dados que ainda vivem só na memória e, por isso, o banco não apaga sozinho. */
interface PendenciasEmMemoria {
    fun contarTarefas(obraId: String): Int
    fun remover(obraId: String)
}

/** Regras de gravação e exclusão de obras, sem dependência do Android para poderem ser testadas. */
class GerenciadorObras(
    private val obraRepository: ObraRepository,
    private val equipe: VinculosEquipe,
    private val materialRepository: MaterialRepository,
    private val ocorrenciaRepository: OcorrenciaRepository,
    private val fotoDao: ObraFotoDao,
    private val fotoStorage: FotoStorage,
    private val pendencias: PendenciasEmMemoria
) {

    /**
     * Cria ou edita uma obra. O [id] vem do formulário também nas obras novas, para que tentar
     * de novo depois de uma falha não crie uma segunda obra. [participantes] é a equipe completa
     * da obra; null mantém a atual.
     */
    suspend fun salvar(
        id: String,
        nova: Boolean,
        dados: DadosObra,
        foto: MudancaFoto,
        participantes: Set<String>? = null
    ): Obra {
        require(id.isNotBlank()) { "Obra sem identificador." }
        val titulo = dados.titulo.trim()
        require(titulo.isNotEmpty()) { "Informe o nome da obra." }
        check(nova || obraRepository.buscarPorId(id) != null) { "Esta obra não existe mais." }

        // A foto é copiada antes: se a leitura falhar, nada é gravado
        val novoArquivo = (foto as? MudancaFoto.Nova)?.let {
            fotoStorage.salvar(it.abrir).getOrElse { causa ->
                throw IllegalStateException("Não foi possível ler a foto. Escolha outra imagem.", causa)
            }
        }
        var fotoRegistrada = false
        try {
            val salva = obraRepository.salvar(
                Obra(
                    id = id,
                    titulo = titulo,
                    descricao = dados.descricao.trim(),
                    localizacao = dados.localizacao.trim(),
                    status = dados.status
                )
            ).getOrThrow()

            if (foto != MudancaFoto.Manter) {
                val antiga = fotoDao.buscarPorObra(id)?.arquivo
                if (novoArquivo != null) {
                    fotoDao.salvar(ObraFotoEntity(obraId = id, arquivo = novoArquivo))
                    fotoRegistrada = true
                } else {
                    fotoDao.excluirPorObra(id)
                }
                // Só depois de o banco apontar para a foto nova
                fotoStorage.apagar(antiga)
            }
            if (participantes != null) equipe.definirEquipeDaObra(id, participantes)
            return salva
        } finally {
            if (!fotoRegistrada) withContext(NonCancellable) { fotoStorage.apagar(novoArquivo) }
        }
    }

    suspend fun contarVinculos(obraId: String): VinculosObra {
        val materiais = materialRepository.observarEntidadesPorObra(obraId).first()
        return VinculosObra(
            funcionarios = equipe.equipeDaObra(obraId).size,
            pedidos = materiais.count { !it.ehItemDeEstoque },
            itensEstoque = materiais.count { it.ehItemDeEstoque },
            tarefas = pendencias.contarTarefas(obraId),
            ocorrencias = ocorrenciaRepository.observarPorObra(obraId).first().size
        )
    }

    /**
     * A obra é excluída por último: se algo falhar no meio, ela continua na lista e a exclusão
     * pode ser repetida. Não envolver numa transação externa, porque `excluirMaterial` obtém um
     * Mutex antes de abrir a própria transação.
     */
    suspend fun excluir(obraId: String) {
        // Pelo repositório, para a mudança de cada funcionário e material entrar na fila
        equipe.definirEquipeDaObra(obraId, emptySet())
        materialRepository.observarEntidadesPorObra(obraId).first().forEach {
            materialRepository.excluirMaterial(it.id).getOrThrow()
        }
        ocorrenciaRepository.observarPorObra(obraId).first().forEach {
            ocorrenciaRepository.excluir(it.id).getOrThrow()
        }
        val arquivo = fotoDao.buscarPorObra(obraId)?.arquivo
        obraRepository.excluir(obraId).getOrThrow()

        fotoDao.excluirPorObra(obraId)
        pendencias.remover(obraId)
        fotoStorage.apagar(arquivo)
    }
}
