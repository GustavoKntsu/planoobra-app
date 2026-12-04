package com.example.planoobra.data

import android.content.Context
import com.example.planoobra.data.di.OfflineFirstContainer
import com.example.planoobra.data.local.dao.ObraDao
import com.example.planoobra.data.local.dao.OcorrenciaDao
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.firebase.OcorrenciaRepository
import com.example.planoobra.models.Ocorrencia
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Dados de exemplo de ocorrências, gravados no Room uma única vez e só enquanto a API
 * não estiver configurada. Gravam direto no DAO: não entram na fila de sincronização.
 */
object DemoOcorrencias {
    private const val CHAVE = "ocorrencias_demo_gravadas"

    private val mutex = Mutex()

    suspend fun gravarSeNecessario(context: Context) {
        val prefs = context.getSharedPreferences("planoobra", Context.MODE_PRIVATE)
        val container = OfflineFirstContainer.getInstance(context)
        mutex.withLock {
            if (ApiConfig.isConfigured || prefs.getBoolean(CHAVE, false)) return
            val database = container.database
            gravar(
                obraDao = database.obraDao(),
                ocorrenciaDao = database.ocorrenciaDao(),
                ocorrencias = OcorrenciaRepository.ocorrencias.toList()
            )
            prefs.edit().putBoolean(CHAVE, true).apply()
        }
    }

    internal suspend fun gravar(
        obraDao: ObraDao,
        ocorrenciaDao: OcorrenciaDao,
        ocorrencias: List<Ocorrencia>
    ) {
        // atualizadoEm = 0: qualquer dado real vindo da nuvem tem prioridade sobre o exemplo
        ocorrencias.forEach { ocorrencia ->
            if (obraDao.buscarPorId(ocorrencia.obraId) != null && ocorrenciaDao.buscarPorId(ocorrencia.id) == null) {
                ocorrenciaDao.salvar(ocorrencia.toEntity(atualizadoEm = 0L))
            }
        }
    }
}
