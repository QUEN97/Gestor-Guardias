package com.example.gestorguardias.excel

import com.example.gestorguardias.data.GuardiasDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dhatim.fastexcel.Workbook
import java.io.OutputStream
import java.time.LocalDate
import java.time.Month

object ExcelExporter {

    private val meses = mapOf(
        Month.JANUARY to "enero",
        Month.FEBRUARY to "febrero",
        Month.MARCH to "marzo",
        Month.APRIL to "abril",
        Month.MAY to "mayo",
        Month.JUNE to "junio",
        Month.JULY to "julio",
        Month.AUGUST to "agosto",
        Month.SEPTEMBER to "septiembre",
        Month.OCTOBER to "octubre",
        Month.NOVEMBER to "noviembre",
        Month.DECEMBER to "diciembre"
    )

    /**
     * Exporta la BD a un .xlsx con dos hojas:
     *  - Hoja 1: Fechas | Guardia nocturna | Guardia matutina
     *  - Hoja "Personas": Nombre | Departamento | Teléfono
     *
     * Devuelve el número de semanas exportadas.
     */
    suspend fun exportar(dao: GuardiasDao, output: OutputStream): Int = withContext(Dispatchers.IO) {
        val semanas = dao.listarSemanasParaExportar()
        val personas = dao.listarTodasPersonas()
        val departamentos = dao.listarDepartamentos()

        val mapaPersonas = personas.associate { it.id to it.nombre }
        val mapaDepartamentos = departamentos.associate { it.id to it.nombre }

        var filas = 0

        Workbook(output, "GestorGuardias", "1.0").use { wb ->
            // Hoja 1: semanas
            val hoja = wb.newWorksheet("Hoja1")
            hoja.value(0, 0, "Fechas")
            hoja.value(0, 1, "Guardia nocturna")
            hoja.value(0, 2, "Guardia matutina")

            semanas.forEachIndexed { index, semana ->
                val fila = index + 1
                hoja.value(fila, 0, formatearRango(semana.fechaInicio, semana.fechaFin))
                hoja.value(fila, 1, mapaPersonas[semana.guardiaNocturnaId] ?: "")
                hoja.value(fila, 2, mapaPersonas[semana.guardiaMatutinaId] ?: "")
                filas++
            }

            // Hoja 2: personas
            val hojaPersonas = wb.newWorksheet("Personas")
            hojaPersonas.value(0, 0, "Nombre")
            hojaPersonas.value(0, 1, "Departamento")
            hojaPersonas.value(0, 2, "Teléfono")

            personas.forEachIndexed { index, persona ->
                val fila = index + 1
                hojaPersonas.value(fila, 0, persona.nombre)
                hojaPersonas.value(
                    fila, 1,
                    persona.departamentoId?.let { mapaDepartamentos[it] } ?: ""
                )
                hojaPersonas.value(fila, 2, persona.telefono ?: "")
            }
        }
        filas
    }

    private fun formatearRango(inicio: LocalDate, fin: LocalDate): String {
        val mismoMes = inicio.month == fin.month && inicio.year == fin.year
        val mismoAnio = inicio.year == fin.year

        return if (mismoMes) {
            "${inicio.dayOfMonth}–${fin.dayOfMonth} ${meses[inicio.month]}"
        } else if (mismoAnio) {
            "${inicio.dayOfMonth} ${meses[inicio.month]}–${fin.dayOfMonth} ${meses[fin.month]}"
        } else {
            "${inicio.dayOfMonth} ${meses[inicio.month]}–${fin.dayOfMonth} ${meses[fin.month]} ${fin.year}"
        }
    }
}