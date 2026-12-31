package com.example.gestorguardias.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "personas",
    indices = [Index(value = ["nombre"], unique = true)]
)
data class Persona(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val activo: Boolean = true,
    val telefono: String? = null,
    val departamentoId: Long? = null
)