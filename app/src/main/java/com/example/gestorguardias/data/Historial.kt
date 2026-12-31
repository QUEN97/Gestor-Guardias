package com.example.gestorguardias.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "historial")
data class Historial(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaHora: LocalDateTime,
    val accion: String,        // "Crear", "Editar", "Eliminar", "Importar", "Exportar", "Cambiar PIN"
    val entidad: String,       // "Persona", "Semana", "Departamento", "Sistema"
    val detalle: String        // texto descriptivo: "Edgar Jesús Valdés Couoh", "4–10 enero → ...", etc.
)