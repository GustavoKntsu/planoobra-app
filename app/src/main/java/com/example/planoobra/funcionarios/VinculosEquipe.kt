package com.example.planoobra.funcionarios

import com.example.planoobra.data.local.dao.ObraFuncionarioDao
import com.example.planoobra.data.local.entity.ObraFuncionarioEntity
import com.example.planoobra.data.repository.FuncionarioRepository
import kotlinx.coroutines.flow.first

/**
 * A sincronização atual só conhece uma obra por funcionário (`funcionarios.obra_id`). Ela recebe
 * uma das obras vinculadas: a que já estava lá, enquanto continuar valendo.
 */
internal fun obraPrincipal(atual: String?, obras: Set<String>): String? =
    atual?.takeIf { it in obras } ?: obras.minOrNull()

/** Grava os vínculos entre participantes e obras, pelos dois lados. */
class VinculosEquipe(
    private val dao: ObraFuncionarioDao,
    private val funcionarioRepository: FuncionarioRepository
) {

    suspend fun equipeDaObra(obraId: String): Set<String> =
        dao.listarTodos().filter { it.obraId == obraId }.mapTo(HashSet()) { it.funcionarioId }

    private suspend fun obrasDoParticipante(funcionarioId: String): Set<String> =
        dao.listarTodos().filter { it.funcionarioId == funcionarioId }.mapTo(HashSet()) { it.obraId }

    /** [participantes] é a equipe completa: quem ficar de fora é desvinculado. */
    suspend fun definirEquipeDaObra(obraId: String, participantes: Set<String>) {
        val existentes = funcionarioRepository.observarTodos().first().mapTo(HashSet()) { it.id }
        // Quem foi excluído com a página aberta é ignorado
        val novos = participantes.filterTo(HashSet()) { it in existentes }
        val atuais = equipeDaObra(obraId)
        (atuais - novos).forEach { dao.excluir(obraId, it) }
        (novos - atuais).forEach { dao.inserir(ObraFuncionarioEntity(obraId, it)) }
        ((atuais - novos) + (novos - atuais)).forEach { atualizarObraPrincipal(it) }
    }

    /** [obras] é a lista completa de obras do participante. */
    suspend fun definirObrasDoParticipante(funcionarioId: String, obras: Set<String>) {
        val atuais = obrasDoParticipante(funcionarioId)
        (atuais - obras).forEach { dao.excluir(it, funcionarioId) }
        (obras - atuais).forEach { dao.inserir(ObraFuncionarioEntity(it, funcionarioId)) }
    }

    // Pelo repositório, para a mudança entrar na fila de sincronização
    private suspend fun atualizarObraPrincipal(funcionarioId: String) {
        val funcionario = funcionarioRepository.observarTodos().first()
            .firstOrNull { it.id == funcionarioId } ?: return
        val principal = obraPrincipal(funcionario.obraId, obrasDoParticipante(funcionarioId))
        if (principal != funcionario.obraId) {
            funcionarioRepository.salvar(funcionario.copy(obraId = principal)).getOrThrow()
        }
    }
}
