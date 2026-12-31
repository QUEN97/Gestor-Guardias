package com.example.gestorguardias.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class SemanaConNombres(
    val id: Long,
    val fechaInicio: LocalDate,
    val fechaFin: LocalDate,
    val guardiaNocturna: String,
    val guardiaMatutina: String,
    val telefonoNocturna: String? = null,
    val telefonoMatutina: String? = null
)

@Dao
@TypeConverters(Converters::class)
interface GuardiasDao {

    // ===== Personas =====

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarPersona(persona: Persona): Long

    @Query("SELECT * FROM personas WHERE nombre = :nombre LIMIT 1")
    suspend fun buscarPersonaPorNombre(nombre: String): Persona?

    @Query("SELECT * FROM personas WHERE id = :id LIMIT 1")
    suspend fun obtenerPersona(id: Long): Persona?

    @Query("SELECT * FROM personas ORDER BY activo DESC, nombre ASC")
    fun listarPersonas(): Flow<List<Persona>>

    @Query("SELECT * FROM personas ORDER BY activo DESC, nombre ASC")
    fun listarTodasPersonasFlow(): Flow<List<Persona>>

    @Query("SELECT * FROM personas ORDER BY activo DESC, nombre ASC")
    suspend fun listarTodasPersonas(): List<Persona>

    @Query("SELECT * FROM personas WHERE activo = 1 ORDER BY nombre ASC")
    suspend fun listarPersonasActivas(): List<Persona>

    @Query("SELECT * FROM personas WHERE departamentoId = :departamentoId ORDER BY nombre ASC")
    suspend fun listarPersonasPorDepartamento(departamentoId: Long): List<Persona>

    @Update
    suspend fun actualizarPersona(persona: Persona)

    @Delete
    suspend fun eliminarPersona(persona: Persona)

    @Query("SELECT COUNT(*) FROM personas")
    suspend fun contarPersonas(): Int

    @Query("SELECT COUNT(*) FROM semanas WHERE guardiaNocturnaId = :personaId OR guardiaMatutinaId = :personaId")
    suspend fun contarSemanasDePersona(personaId: Long): Int

    // ===== Departamentos =====

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarDepartamento(departamento: Departamento): Long

    @Update
    suspend fun actualizarDepartamento(departamento: Departamento)

    @Delete
    suspend fun eliminarDepartamento(departamento: Departamento)

    @Query("SELECT * FROM departamentos ORDER BY nombre ASC")
    fun listarDepartamentosFlow(): Flow<List<Departamento>>

    @Query("SELECT * FROM departamentos ORDER BY nombre ASC")
    suspend fun listarDepartamentos(): List<Departamento>

    @Query("SELECT * FROM departamentos WHERE id = :id LIMIT 1")
    suspend fun obtenerDepartamento(id: Long): Departamento?

    @Query("SELECT * FROM departamentos WHERE nombre = :nombre LIMIT 1")
    suspend fun buscarDepartamentoPorNombre(nombre: String): Departamento?

    @Query("SELECT COUNT(*) FROM semanas WHERE departamentoId = :departamentoId")
    suspend fun contarSemanasDeDepartamento(departamentoId: Long): Int

    @Query("SELECT COUNT(*) FROM personas WHERE departamentoId = :departamentoId")
    suspend fun contarPersonasDeDepartamento(departamentoId: Long): Int

    // ===== Semanas =====

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarSemana(semana: Semana): Long

    @Update
    suspend fun actualizarSemana(semana: Semana)

    @Delete
    suspend fun eliminarSemana(semana: Semana)

    @Query("SELECT * FROM semanas WHERE id = :id LIMIT 1")
    suspend fun obtenerSemana(id: Long): Semana?

    @Query("SELECT * FROM semanas ORDER BY fechaInicio ASC")
    fun listarSemanasAdmin(): Flow<List<Semana>>

    @Query("SELECT * FROM semanas ORDER BY fechaInicio ASC")
    suspend fun listarSemanasParaExportar(): List<Semana>

    @Query("SELECT COUNT(*) FROM semanas")
    suspend fun contarSemanas(): Int

    @Query("""
        SELECT COUNT(*) FROM semanas
        WHERE id != :excluirId
          AND fechaInicio <= :fechaFin
          AND fechaFin >= :fechaInicio
    """)
    suspend fun contarSemanasSolapadas(
        fechaInicio: String,
        fechaFin: String,
        excluirId: Long
    ): Int

    @Query("""
        SELECT COUNT(*) FROM semanas
        WHERE id != :excluirId
          AND departamentoId = :departamentoId
          AND fechaInicio <= :fechaFin
          AND fechaFin >= :fechaInicio
    """)
    suspend fun contarSemanasSolapadasPorDepartamento(
        fechaInicio: String,
        fechaFin: String,
        excluirId: Long,
        departamentoId: Long
    ): Int

    // ===== Historial =====

    @Insert
    suspend fun insertarHistorial(historial: Historial): Long

    @Query("SELECT * FROM historial ORDER BY fechaHora DESC LIMIT :limite")
    fun listarHistorialFlow(limite: Int = 200): Flow<List<Historial>>

    @Query("DELETE FROM historial")
    suspend fun borrarHistorial()

    suspend fun registrarHistorial(accion: String, entidad: String, detalle: String) {
        insertarHistorial(
            Historial(
                fechaHora = java.time.LocalDateTime.now(),
                accion = accion,
                entidad = entidad,
                detalle = detalle
            )
        )
    }

    // ===== Consultas combinadas para la pantalla principal =====

    @Transaction
    @Query("""
        SELECT s.id, s.fechaInicio, s.fechaFin,
               pn.nombre AS guardiaNocturna,
               pm.nombre AS guardiaMatutina,
               pn.telefono AS telefonoNocturna,
               pm.telefono AS telefonoMatutina
        FROM semanas s
        INNER JOIN personas pn ON pn.id = s.guardiaNocturnaId
        INNER JOIN personas pm ON pm.id = s.guardiaMatutinaId
        WHERE :hoy BETWEEN s.fechaInicio AND s.fechaFin
        LIMIT 1
    """)
    suspend fun semanaActual(hoy: String): SemanaConNombres?

    @Transaction
    @Query("""
        SELECT s.id, s.fechaInicio, s.fechaFin,
               pn.nombre AS guardiaNocturna,
               pm.nombre AS guardiaMatutina,
               pn.telefono AS telefonoNocturna,
               pm.telefono AS telefonoMatutina
        FROM semanas s
        INNER JOIN personas pn ON pn.id = s.guardiaNocturnaId
        INNER JOIN personas pm ON pm.id = s.guardiaMatutinaId
        WHERE :hoy BETWEEN s.fechaInicio AND s.fechaFin
          AND s.departamentoId = :departamentoId
        LIMIT 1
    """)
    suspend fun semanaActualPorDepartamento(
        hoy: String,
        departamentoId: Long
    ): SemanaConNombres?

    @Transaction
    @Query("""
        SELECT s.id, s.fechaInicio, s.fechaFin,
               pn.nombre AS guardiaNocturna,
               pm.nombre AS guardiaMatutina,
               pn.telefono AS telefonoNocturna,
               pm.telefono AS telefonoMatutina
        FROM semanas s
        INNER JOIN personas pn ON pn.id = s.guardiaNocturnaId
        INNER JOIN personas pm ON pm.id = s.guardiaMatutinaId
        WHERE s.fechaInicio >= :desde
        ORDER BY s.fechaInicio ASC
        LIMIT :limite
    """)
    fun proximasSemanas(desde: String, limite: Int): Flow<List<SemanaConNombres>>

    @Transaction
    @Query("""
        SELECT s.id, s.fechaInicio, s.fechaFin,
               pn.nombre AS guardiaNocturna,
               pm.nombre AS guardiaMatutina,
               pn.telefono AS telefonoNocturna,
               pm.telefono AS telefonoMatutina
        FROM semanas s
        INNER JOIN personas pn ON pn.id = s.guardiaNocturnaId
        INNER JOIN personas pm ON pm.id = s.guardiaMatutinaId
        WHERE s.fechaInicio >= :desde
          AND s.departamentoId = :departamentoId
        ORDER BY s.fechaInicio ASC
        LIMIT :limite
    """)
    fun proximasSemanasPorDepartamento(
        desde: String,
        departamentoId: Long,
        limite: Int
    ): Flow<List<SemanaConNombres>>

    // ===== Borrado total (reimportación) =====

    @Query("DELETE FROM semanas")
    suspend fun borrarSemanas()

    @Query("DELETE FROM personas")
    suspend fun borrarPersonas()

    @Query("DELETE FROM departamentos")
    suspend fun borrarDepartamentos()

    @Transaction
    suspend fun borrarTodo() {
        borrarSemanas()
        borrarPersonas()
        borrarDepartamentos()
        borrarHistorial()
    }
}