package com.example.gestorguardias.excel

import android.content.Context
import com.example.gestorguardias.data.Departamento
import com.example.gestorguardias.data.GuardiasDao
import com.example.gestorguardias.data.Persona
import com.example.gestorguardias.data.Semana
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.dhatim.fastexcel.reader.Sheet
import java.io.InputStream
import java.time.LocalDate
import java.time.Month
import java.util.Locale

object ExcelImporter {

    private const val ANIO_BASE = 2027

    private val meses = mapOf(
        "enero" to Month.JANUARY,
        "febrero" to Month.FEBRUARY,
        "marzo" to Month.MARCH,
        "abril" to Month.APRIL,
        "mayo" to Month.MAY,
        "junio" to Month.JUNE,
        "julio" to Month.JULY,
        "agosto" to Month.AUGUST,
        "septiembre" to Month.SEPTEMBER,
        "octubre" to Month.OCTOBER,
        "noviembre" to Month.NOVEMBER,
        "diciembre" to Month.DECEMBER
    )

    suspend fun importar(
        contexto: Context,
        input: InputStream,
        dao: GuardiasDao,
        anioBase: Int = ANIO_BASE
    ): Int = withContext(Dispatchers.IO) {
        var insertadas = 0
        val cachePersonas = mutableMapOf<String, Long>()
        val cacheDepartamentos = mutableMapOf<String, Long>()

        // Helper local para obtener o crear departamento
        suspend fun obtenerOCrearDepartamento(nombre: String): Long {
            val limpio = nombre.trim()
            if (limpio.isEmpty()) {
                val general = dao.buscarDepartamentoPorNombre("General")
                    ?: run {
                        val id = dao.insertarDepartamento(Departamento(nombre = "General"))
                        dao.obtenerDepartamento(id)!!
                    }
                return general.id
            }
            cacheDepartamentos[limpio]?.let { return it }
            val existente = dao.buscarDepartamentoPorNombre(limpio)
            val id = existente?.id ?: dao.insertarDepartamento(Departamento(nombre = limpio))
            cacheDepartamentos[limpio] = id
            return id
        }

        // Helper local para obtener o crear persona
        suspend fun obtenerOCrearPersona(nombre: String): Long {
            cachePersonas[nombre]?.let { return it }
            val existente = dao.buscarPersonaPorNombre(nombre)
            val id = existente?.id ?: dao.insertarPersona(Persona(nombre = nombre))
            cachePersonas[nombre] = id
            return id
        }

        ReadableWorkbook(input).use { workbook ->
            // 1. Detectar y leer hoja "Personas" si existe
            var hojaPersonas: Sheet? = null
            val it = workbook.sheets.iterator()
            while (it.hasNext()) {
                val sheet = it.next()
                if (sheet.name.trim().equals("Personas", ignoreCase = true)) {
                    hojaPersonas = sheet
                    break
                }
            }
            if (hojaPersonas != null) {
                hojaPersonas.openStream().use { filas ->
                    var esEncabezado = true
                    val iterador = filas.iterator()
                    while (iterador.hasNext()) {
                        val fila = iterador.next()
                        if (esEncabezado) { esEncabezado = false; continue }

                        val nombre = fila.getCellText(0)?.trim() ?: continue
                        if (nombre.isEmpty()) continue
                        val deptoTexto = fila.getCellText(1)?.trim().orEmpty()
                        val telefono = fila.getCellText(2)?.trim()?.takeIf { it.isNotEmpty() }

                        val deptoId = if (deptoTexto.isEmpty()) null else obtenerOCrearDepartamento(deptoTexto)

                        val personaExistente = dao.buscarPersonaPorNombre(nombre)
                        val personaActualizada = if (personaExistente == null) {
                            Persona(
                                nombre = nombre,
                                telefono = telefono,
                                departamentoId = deptoId
                            )
                        } else {
                            personaExistente.copy(
                                telefono = telefono ?: personaExistente.telefono,
                                departamentoId = deptoId ?: personaExistente.departamentoId
                            )
                        }

                        val id = if (personaExistente == null) {
                            dao.insertarPersona(personaActualizada)
                        } else {
                            dao.actualizarPersona(personaActualizada)
                            personaExistente.id
                        }
                        cachePersonas[nombre] = id
                    }
                }
            }

            // 2. Leer hoja principal de semanas (la primera hoja)
            val hojaSemanas = workbook.firstSheet
            hojaSemanas.openStream().use { filas ->
                var esEncabezado = true
                val iterador = filas.iterator()
                while (iterador.hasNext()) {
                    val fila = iterador.next()
                    if (esEncabezado) { esEncabezado = false; continue }

                    val textoFecha = fila.getCellText(0)?.trim() ?: continue
                    val nocturna = fila.getCellText(1)?.trim() ?: continue
                    val matutina = fila.getCellText(2)?.trim() ?: continue
                    if (textoFecha.isEmpty() || nocturna.isEmpty() || matutina.isEmpty()) continue

                    val (inicio, fin) = parsearRangoFechas(textoFecha, anioBase) ?: continue

                    // Departamento de la fila (columna D, si existe)
                    val deptoTexto = fila.getCellText(3)?.trim().orEmpty()
                    val deptoId = if (deptoTexto.isEmpty()) {
                        obtenerOCrearDepartamento("") // -> "General"
                    } else {
                        obtenerOCrearDepartamento(deptoTexto)
                    }

                    val idNocturna = obtenerOCrearPersona(nocturna)
                    val idMatutina = obtenerOCrearPersona(matutina)

                    dao.insertarSemana(
                        Semana(
                            fechaInicio = inicio,
                            fechaFin = fin,
                            guardiaNocturnaId = idNocturna,
                            guardiaMatutinaId = idMatutina,
                            departamentoId = deptoId
                        )
                    )
                    insertadas++
                }
            }
        }
        insertadas
    }

    private fun parsearRangoFechas(texto: String, anioBase: Int): Pair<LocalDate, LocalDate>? {
        val normalizado = texto
            .replace('–', '-')
            .replace('—', '-')
            .replace("  ", " ")
            .trim()
            .lowercase(Locale.ROOT)

        val anioExplicito = Regex("""(\d{4})\s*$""").find(normalizado)?.groupValues?.get(1)?.toInt()

        val partes = normalizado.split("-").map { it.trim() }.filter { it.isNotEmpty() }
        if (partes.size != 2) return null

        val (parteInicio, parteFin) = partes

        val tokensInicio = parteInicio.split(" ").filter { it.isNotEmpty() }
        val tokensFin = parteFin.split(" ").filter { it.isNotEmpty() }

        val inicio: LocalDate
        val fin: LocalDate

        if (tokensInicio.size >= 2) {
            inicio = parsearParte(parteInicio, anioBase) ?: return null
            fin = parsearParte(parteFin, anioExplicito ?: anioBase) ?: return null
        } else {
            val diaInicio = tokensInicio[0].toIntOrNull() ?: return null
            val diaFin = tokensFin.getOrNull(0)?.toIntOrNull() ?: return null
            val mes = meses[tokensFin.getOrNull(1) ?: return null] ?: return null
            val anio = tokensFin.getOrNull(2)?.toIntOrNull() ?: anioExplicito ?: anioBase
            inicio = LocalDate.of(anio, mes, diaInicio)
            fin = LocalDate.of(anio, mes, diaFin)
        }

        val finAjustado = if (fin.isBefore(inicio)) fin.plusYears(1) else fin
        return inicio to finAjustado
    }

    private fun parsearParte(parte: String, anioPorDefecto: Int): LocalDate? {
        val tokens = parte.split(" ").filter { it.isNotEmpty() }
        if (tokens.size < 2) return null

        val dia = tokens[0].toIntOrNull() ?: return null
        val mes = meses[tokens[1]] ?: return null
        val anio = tokens.getOrNull(2)?.toIntOrNull() ?: anioPorDefecto

        return try {
            LocalDate.of(anio, mes, dia)
        } catch (e: Exception) {
            null
        }
    }
}