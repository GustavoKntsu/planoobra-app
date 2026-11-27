package com.example.planoobra.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.planoobra.data.local.dao.EventoHistoricoDao
import com.example.planoobra.data.local.dao.FuncionarioDao
import com.example.planoobra.data.local.dao.MaterialDao
import com.example.planoobra.data.local.dao.MovimentacaoEstoqueDao
import com.example.planoobra.data.local.dao.ObraDao
import com.example.planoobra.data.local.dao.OcorrenciaDao
import com.example.planoobra.data.local.dao.TarefaDao
import com.example.planoobra.data.local.entity.EventoHistoricoEntity
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.local.entity.OcorrenciaEntity
import com.example.planoobra.data.local.entity.TarefaEntity

@Database(
    entities = [
        ObraEntity::class,
        FuncionarioEntity::class,
        MaterialEntity::class,
        MovimentacaoEstoqueEntity::class,
        TarefaEntity::class,
        OcorrenciaEntity::class,
        EventoHistoricoEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PlanoObraDatabase : RoomDatabase() {
    abstract fun obraDao(): ObraDao
    abstract fun funcionarioDao(): FuncionarioDao
    abstract fun materialDao(): MaterialDao
    abstract fun movimentacaoEstoqueDao(): MovimentacaoEstoqueDao
    abstract fun tarefaDao(): TarefaDao
    abstract fun ocorrenciaDao(): OcorrenciaDao
    abstract fun eventoHistoricoDao(): EventoHistoricoDao

    companion object {
        @Volatile
        private var INSTANCE: PlanoObraDatabase? = null

        fun getInstance(context: Context): PlanoObraDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlanoObraDatabase::class.java,
                    "planoobra.db"
                ).build().also { INSTANCE = it }
            }
    }
}
