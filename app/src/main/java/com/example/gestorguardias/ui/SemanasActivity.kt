package com.example.gestorguardias.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gestorguardias.R
import com.example.gestorguardias.data.GuardiasDatabase
import com.example.gestorguardias.data.Semana
import com.example.gestorguardias.databinding.ActivitySemanasBinding
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class SemanasActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySemanasBinding
    private val db by lazy { GuardiasDatabase.getInstance(this) }
    private val dao by lazy { db.dao() }
    private val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES"))
    private val fmtBusqueda = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES"))

    private val textoBusqueda = MutableStateFlow("")

    private val coroutineHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("SemanasActivity", "Error en corrutina", throwable)
        Toast.makeText(this, "Error: ${throwable.message}", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySemanasBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rvSemanasAdmin.layoutManager = LinearLayoutManager(this)

        binding.btnAgregarSemana.setOnClickListener {
            mostrarDialogoSemana(null)
        }

        binding.toolbarSemanas.setNavigationOnClickListener {
            finish()
        }

        binding.etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                textoBusqueda.value = s?.toString()?.trim()?.lowercase(Locale.ROOT) ?: ""
            }
        })

        observarSemanas()
    }

    private fun observarSemanas() {
        lifecycleScope.launch(coroutineHandler) {
            combine(
                dao.listarSemanasAdmin(),
                dao.listarTodasPersonasFlow(),
                textoBusqueda
            ) { semanas, personas, filtro ->
                val mapa = personas.associate { it.id to it.nombre }
                val filtradas = if (filtro.isEmpty()) {
                    semanas
                } else {
                    semanas.filter { s ->
                        val rango = "${s.fechaInicio.format(fmtBusqueda)} ${s.fechaFin.format(fmtBusqueda)}".lowercase(Locale.ROOT)
                        val nocturna = (mapa[s.guardiaNocturnaId] ?: "").lowercase(Locale.ROOT)
                        val matutina = (mapa[s.guardiaMatutinaId] ?: "").lowercase(Locale.ROOT)
                        rango.contains(filtro) || nocturna.contains(filtro) || matutina.contains(filtro)
                    }
                }
                Triple(filtradas, mapa, semanas.isEmpty())
            }.collect { (filtradas, mapa, vaciaTotal) ->
                binding.tvVacioSemanas.visibility = if (vaciaTotal) View.VISIBLE else View.GONE
                binding.rvSemanasAdmin.adapter = SemanaAdminAdapter(
                    items = filtradas,
                    nombresPorId = mapa,
                    onEditar = { semana -> mostrarDialogoSemana(semana) },
                    onEliminar = { semana -> confirmarEliminar(semana) }
                )
            }
        }
    }

    private fun mostrarDialogoSemana(existente: Semana?) {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_semana, null)
        val tvInicio = vista.findViewById<TextView>(R.id.tvFechaInicio)
        val tvFin = vista.findViewById<TextView>(R.id.tvFechaFin)
        val spNocturna = vista.findViewById<Spinner>(R.id.spNocturna)
        val spMatutina = vista.findViewById<Spinner>(R.id.spMatutina)
        val spDepartamento = vista.findViewById<Spinner>(R.id.spDepartamento)
        val btnSelInicio = vista.findViewById<Button>(R.id.btnSelInicio)
        val btnSelFin = vista.findViewById<Button>(R.id.btnSelFin)

        var fechaInicio = existente?.fechaInicio ?: LocalDate.now()
        var fechaFin = existente?.fechaFin ?: fechaInicio.plusDays(6)

        tvInicio.text = fechaInicio.format(fmt)
        tvFin.text = fechaFin.format(fmt)

        lifecycleScope.launch(coroutineHandler) {
            val departamentos = dao.listarDepartamentos()
            if (departamentos.isEmpty()) {
                Toast.makeText(this@SemanasActivity, "Primero crea un departamento", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val nombresDeptos = departamentos.map { it.nombre }
            val adapterD = ArrayAdapter(this@SemanasActivity, android.R.layout.simple_spinner_item, nombresDeptos)
            adapterD.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spDepartamento.adapter = adapterD

            val personas = if (existente == null) dao.listarPersonasActivas() else dao.listarTodasPersonas()
            if (personas.isEmpty()) {
                Toast.makeText(this@SemanasActivity, "No hay personas registradas", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val nombres = personas.map { it.nombre }

            val adapterN = ArrayAdapter(this@SemanasActivity, android.R.layout.simple_spinner_item, nombres)
            adapterN.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spNocturna.adapter = adapterN

            val adapterM = ArrayAdapter(this@SemanasActivity, android.R.layout.simple_spinner_item, nombres)
            adapterM.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spMatutina.adapter = adapterM

            if (existente != null) {
                val idxN = personas.indexOfFirst { it.id == existente.guardiaNocturnaId }
                val idxM = personas.indexOfFirst { it.id == existente.guardiaMatutinaId }
                if (idxN >= 0) spNocturna.setSelection(idxN)
                if (idxM >= 0) spMatutina.setSelection(idxM)

                val idxD = departamentos.indexOfFirst { it.id == existente.departamentoId }
                if (idxD >= 0) spDepartamento.setSelection(idxD)
            }
        }

        btnSelInicio.setOnClickListener {
            mostrarDatePicker(fechaInicio) { nueva ->
                fechaInicio = nueva
                tvInicio.text = fechaInicio.format(fmt)
            }
        }
        btnSelFin.setOnClickListener {
            mostrarDatePicker(fechaFin) { nueva ->
                fechaFin = nueva
                tvFin.text = fechaFin.format(fmt)
            }
        }

        AlertDialog.Builder(this)
            .setTitle(if (existente == null) "Agregar semana" else "Editar semana")
            .setView(vista)
            .setPositiveButton("Guardar") { _, _ ->
                val nombreN = spNocturna.selectedItem?.toString() ?: ""
                val nombreM = spMatutina.selectedItem?.toString() ?: ""
                val nombreD = spDepartamento.selectedItem?.toString() ?: ""

                if (nombreN.isEmpty() || nombreM.isEmpty() || nombreD.isEmpty()) {
                    Toast.makeText(this, "Debes seleccionar departamento y ambas personas", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                lifecycleScope.launch(coroutineHandler) {
                    val pN = dao.buscarPersonaPorNombre(nombreN)
                    val pM = dao.buscarPersonaPorNombre(nombreM)
                    val depto = dao.buscarDepartamentoPorNombre(nombreD)
                    if (pN == null || pM == null || depto == null) {
                        Toast.makeText(this@SemanasActivity, "Datos no encontrados", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    guardarSemana(existente, fechaInicio, fechaFin, pN.id, pM.id, depto.id)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDatePicker(actual: LocalDate, onSelect: (LocalDate) -> Unit) {
        DatePickerDialog(
            this,
            { _, y, m, d -> onSelect(LocalDate.of(y, m + 1, d)) },
            actual.year, actual.monthValue - 1, actual.dayOfMonth
        ).show()
    }

    private suspend fun guardarSemana(
        existente: Semana?,
        inicio: LocalDate,
        fin: LocalDate,
        idNocturna: Long,
        idMatutina: Long,
        departamentoId: Long
    ) {
        if (fin.isBefore(inicio)) {
            Toast.makeText(this, "La fecha fin no puede ser anterior a la de inicio", Toast.LENGTH_SHORT).show()
            return
        }
        if (idNocturna == idMatutina) {
            Toast.makeText(this, "La misma persona no puede estar en ambos turnos", Toast.LENGTH_SHORT).show()
            return
        }

        // Validar solapamiento SOLO dentro del mismo departamento
        val solapadas = dao.contarSemanasSolapadasPorDepartamento(
            inicio.toString(),
            fin.toString(),
            existente?.id ?: 0L,
            departamentoId
        )
        if (solapadas > 0) {
            Toast.makeText(this, "Se solapa con otra semana del mismo departamento", Toast.LENGTH_SHORT).show()
            return
        }

        if (existente == null) {
            dao.insertarSemana(
                Semana(
                    fechaInicio = inicio,
                    fechaFin = fin,
                    guardiaNocturnaId = idNocturna,
                    guardiaMatutinaId = idMatutina,
                    departamentoId = departamentoId
                )
            )
            dao.registrarHistorial("Crear", "Semana", "Semana del $inicio al $fin")
        } else {
            dao.actualizarSemana(
                existente.copy(
                    fechaInicio = inicio,
                    fechaFin = fin,
                    guardiaNocturnaId = idNocturna,
                    guardiaMatutinaId = idMatutina,
                    departamentoId = departamentoId
                )
            )
            dao.registrarHistorial("Editar", "Semana", "Semana del $inicio al $fin")
        }
    }

    private fun confirmarEliminar(semana: Semana) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar semana")
            .setMessage("¿Eliminar la semana del ${semana.fechaInicio.format(fmt)} al ${semana.fechaFin.format(fmt)}?")
            .setPositiveButton("Eliminar") { _, _ ->
                lifecycleScope.launch(coroutineHandler) {
                    dao.eliminarSemana(semana)
                    dao.registrarHistorial("Eliminar", "Semana", "Semana del ${semana.fechaInicio} al ${semana.fechaFin}")
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}