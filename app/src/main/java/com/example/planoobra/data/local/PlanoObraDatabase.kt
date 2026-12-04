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
import com.example.planoobra.data.local.dao.ObraFotoDao
import com.example.planoobra.data.local.dao.ObraFuncionarioDao
import com.example.planoobra.data.local.dao.OcorrenciaDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.local.dao.TarefaDao
import com.example.planoobra.data.local.entity.EventoHistoricoEntity
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.local.entity.MaterialEntity
import com.example.planoobra.data.local.entity.MovimentacaoEstoqueEntity
import com.example.planoobra.data.local.entity.ObraEntity
import com.example.planoobra.data.local.entity.ObraFotoEntity
import com.example.planoobra.data.local.entity.ObraFuncionarioEntity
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
        SyncOperationEntity::class,
        ObraFotoEntity::class,
        ObraFuncionarioEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class PlanoObraDatabase : RoomDatabase() {
    abstract fun obraDao(): ObraDao
    abstract fun obraFotoDao(): ObraFotoDao
    abstract fun obraFuncionarioDao(): ObraFuncionarioDao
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `obra_fotos` (
                        `obra_id` TEXT NOT NULL,
                        `arquivo` TEXT NOT NULL,
                        `atualizado_em` INTEGER NOT NULL,
                        PRIMARY KEY(`obra_id`),
                        FOREIGN KEY(`obra_id`) REFERENCES `obras`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `obra_funcionarios` (
                        `obra_id` TEXT NOT NULL,
                        `funcionario_id` TEXT NOT NULL,
                        PRIMARY KEY(`obra_id`, `funcionario_id`),
                        FOREIGN KEY(`obra_id`) REFERENCES `obras`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`funcionario_id`) REFERENCES `funcionarios`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_obra_funcionarios_funcionario_id` ON `obra_funcionarios` (`funcionario_id`)"
                )
                // Os vínculos que já existiam continuam valendo
                db.execSQL(
                    "INSERT INTO `obra_funcionarios` (`obra_id`, `funcionario_id`) " +
                        "SELECT `obra_id`, `id` FROM `funcionarios` WHERE `obra_id` IS NOT NULL"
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
