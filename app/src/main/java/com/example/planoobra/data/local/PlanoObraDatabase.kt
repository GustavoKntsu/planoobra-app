package com.example.planoobra.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.planoobra.data.local.dao.EventoHistoricoDao
import com.example.planoobra.data.local.dao.FuncionarioDao
import com.example.planoobra.data.local.dao.MaterialDao
import com.example.planoobra.data.local.dao.MovimentacaoEstoqueDao
import com.example.planoobra.data.local.dao.ObraDao
import com.example.planoobra.data.local.dao.OcorrenciaDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.local.dao.TarefaDao
import com.example.planoobra.data.local.entity.EventoHistoricoEntity
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.local.entity.OcorrenciaEntity
import com.example.planoobra.data.local.entity.SyncOperationEntity
import com.example.planoobra.data.local.entity.TarefaEntity

@Database(
    entities = [
        ObraEntity::class,
        FuncionarioEntity::class,
        MaterialEntity::class,
        MovimentacaoEstoqueEntity::class,
        TarefaEntity::class,
        OcorrenciaEntity::class,
        EventoHistoricoEntity::class,
        SyncOperationEntity::class
    ],
    version = 2,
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
    abstract fun syncOperationDao(): SyncOperationDao

    companion object {
        @Volatile
        private var INSTANCE: PlanoObraDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `fila_sincronizacao` (
                        `id` TEXT NOT NULL,
                        `entidade` TEXT NOT NULL,
                        `registro_id` TEXT NOT NULL,
                        `obra_id` TEXT,
                        `operacao` TEXT NOT NULL,
                        `payload_json` TEXT NOT NULL,
                        `criado_em` INTEGER NOT NULL,
                        `atualizado_em` INTEGER NOT NULL,
                        `tentativas` INTEGER NOT NULL,
                        `ultimo_erro` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_fila_sincronizacao_entidade_registro_id` ON `fila_sincronizacao` (`entidade`, `registro_id`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_fila_sincronizacao_criado_em` ON `fila_sincronizacao` (`criado_em`)"
                )
            }
        }

        fun getInstance(context: Context): PlanoObraDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlanoObraDatabase::class.java,
                    "planoobra.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
