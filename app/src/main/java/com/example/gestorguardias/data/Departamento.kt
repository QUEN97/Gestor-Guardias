package com.example.gestorguardias.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "departamentos",
    indices = [Index(value = ["nombre"], unique = true)]
)
data class Departamento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String
)