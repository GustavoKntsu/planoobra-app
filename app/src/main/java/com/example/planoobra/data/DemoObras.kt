package com.example.planoobra.data

import android.content.Context
import androidx.room.withTransaction
import com.example.planoobra.data.di.OfflineFirstContainer
import com.example.planoobra.data.local.dao.FuncionarioDao
import com.example.planoobra.data.local.dao.ObraDao
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.firebase.FirebaseRepository
import com.example.planoobra.firebase.ParticipanteRepository
import com.example.planoobra.models.Obra
import com.example.planoobra.models.Participante
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Dados de exemplo de obras e funcionários, gravados no Room uma única vez e só enquanto a API
 * não estiver configurada. Gravam direto nos DAOs: não entram na fila de sincronização.
 */
object DemoObras {
    private const val CHAVE = "obras_demo_gravadas"

    // Vários ViewModels podem pedir a carga ao mesmo tempo
    private val mutex = Mutex()

    suspend fun gravarSeNecessario(context: Context) {
        val prefs = context.getSharedPreferences("planoobra", Context.MODE_PRIVATE)
        val container = OfflineFirstContainer.getInstance(context)
        mutex.withLock {
            if (ApiConfig.isConfigured || prefs.getBoolean(CHAVE, false)) return
            val database = container.database
            database.withTransaction {
                gravar(
                    obraDao = database.obraDao(),
                    funcionarioDao = database.funcionarioDao(),
                    obras = FirebaseRepository.obras.toList(),
                    participantes = ParticipanteRepository.participantes.toList()
                )
            }
            // Só marca depois de gravar: se a carga falhar, é tentada de novo
            prefs.edit().putBoolean(CHAVE, true).apply()
        }
    }

    /**
     * Insere apenas o que ainda não existe, sem alterar registros já gravados. Os funcionários
     * começam sem obra e com id fixo, porque o id da lista em memória muda a cada abertura.
     */
    internal suspend fun gravar(
        obraDao: ObraDao,
        funcionarioDao: FuncionarioDao,
        obras: List<Obra>,
        participantes: List<Participante>
    ) {
        // atualizadoEm = 0: qualquer dado real vindo da nuvem tem prioridade sobre o exemplo
        obras.forEach { obra ->
            if (obraDao.buscarPorId(obra.id) == null) {
                obraDao.salvar(obra.toEntity(atualizadoEm = 0L))
            }
        }
        participantes.forEachIndexed { indice, participante ->
            val id = "func_demo_${indice + 1}"
            if (funcionarioDao.buscarPorId(id) == null) {
                funcionarioDao.salvar(participante.copy(id = id).toEntity(atualizadoEm = 0L))
            }
        }
    }
}
