package com.example.gestorguardias.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import java.time.LocalDateTime

class Converters {
    @TypeConverter
    fun deLocalDate(valor: LocalDate?): String? = valor?.toString()

    @TypeConverter
    fun aLocalDate(valor: String?): LocalDate? = valor?.let { LocalDate.parse(it) }

    @TypeConverter
    fun deLocalDateTime(valor: LocalDateTime?): String? = valor?.toString()

    @TypeConverter
    fun aLocalDateTime(valor: String?): LocalDateTime? = valor?.let { LocalDateTime.parse(it) }
}

@Database(
    entities = [Persona::class, Semana::class, Departamento::class, Historial::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class GuardiasDatabase : RoomDatabase() {
    abstract fun dao(): GuardiasDao

    companion object {
        @Volatile private var INSTANCE: GuardiasDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `departamentos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nombre` TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_departamentos_nombre` ON `departamentos` (`nombre`)")

                db.execSQL("ALTER TABLE `personas` ADD COLUMN `telefono` TEXT")
                db.execSQL("ALTER TABLE `personas` ADD COLUMN `departamentoId` INTEGER")

                db.execSQL("ALTER TABLE `semanas` ADD COLUMN `departamentoId` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_semanas_departamentoId` ON `semanas` (`departamentoId`)")

                db.execSQL("INSERT OR IGNORE INTO `departamentos` (`id`, `nombre`) VALUES (1, 'General')")
                db.execSQL("UPDATE `semanas` SET `departamentoId` = 1 WHERE `departamentoId` = 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `historial` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fechaHora` TEXT NOT NULL,
                        `accion` TEXT NOT NULL,
                        `entidad` TEXT NOT NULL,
                        `detalle` TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun getInstance(context: Context): GuardiasDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GuardiasDatabase::class.java,
                    "guardias.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}