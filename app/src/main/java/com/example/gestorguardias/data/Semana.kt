package com.example.gestorguardias.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "semanas",
    foreignKeys = [
        ForeignKey(
            entity = Persona::class,
            parentColumns = ["id"],
            childColumns = ["guardiaNocturnaId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = Persona::class,
            parentColumns = ["id"],
            childColumns = ["guardiaMatutinaId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = Departamento::class,
            parentColumns = ["id"],
            childColumns = ["departamentoId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("fechaInicio"),
        Index("guardiaNocturnaId"),
        Index("guardiaMatutinaId"),
        Index("departamentoId")
    ]
)
data class Semana(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaInicio: LocalDate,
    val fechaFin: LocalDate,
    val guardiaNocturnaId: Long,
    val guardiaMatutinaId: Long,
    val departamentoId: Long
)