package com.example.gestorguardias.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gestorguardias.R
import com.example.gestorguardias.data.Departamento
import com.example.gestorguardias.data.GuardiasDatabase
import com.example.gestorguardias.data.Persona
import com.example.gestorguardias.databinding.ActivityPersonasBinding
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class PersonasActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPersonasBinding
    private val db by lazy { GuardiasDatabase.getInstance(this) }
    private val dao by lazy { db.dao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPersonasBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rvPersonas.layoutManager = LinearLayoutManager(this)

        binding.btnAgregarPersona.setOnClickListener {
            mostrarDialogoNombre(null)
        }

        binding.toolbarPersonas.setNavigationOnClickListener {
            finish()
        }

        lifecycleScope.launch {
            combine(
                dao.listarPersonas(),
                dao.listarDepartamentosFlow()
            ) { personas, departamentos ->
                val mapa = departamentos.associate { it.id to it.nombre }
                personas to mapa
            }.collect { (lista, mapa) ->
                binding.rvPersonas.adapter = PersonaAdapter(
                    items = lista,
                    nombresDepartamento = mapa,
                    onEditar = { persona -> mostrarDialogoNombre(persona) },
                    onToggle = { persona -> toggleActivo(persona) },
                    onEliminar = { persona -> confirmarEliminar(persona) }
                )
            }
        }
    }

    private fun mostrarDialogoNombre(persona: Persona?) {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_persona, null)
        val etNombre = vista.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etNombre)
        val etTelefono = vista.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etTelefono)
        val spDepartamento = vista.findViewById<Spinner>(R.id.spDepartamentoPersona)

        etNombre.setText(persona?.nombre ?: "")
        etNombre.setSelection(etNombre.text?.length ?: 0)
        etTelefono.setText(persona?.telefono ?: "")

        // Cargar departamentos en el spinner
        lifecycleScope.launch {
            val departamentos = dao.listarDepartamentos()
            val opciones = mutableListOf<Pair<Long?, String>>()
            opciones.add(null to "Sin departamento")
            departamentos.forEach { opciones.add(it.id to it.nombre) }

            val adapter = ArrayAdapter(
                this@PersonasActivity,
                android.R.layout.simple_spinner_item,
                opciones.map { it.second }
            )
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spDepartamento.adapter = adapter

            if (persona?.departamentoId != null) {
                val idx = opciones.indexOfFirst { it.first == persona.departamentoId }
                if (idx >= 0) spDepartamento.setSelection(idx)
            }
        }

        AlertDialog.Builder(this)
            .setTitle(if (persona == null) "Agregar persona" else "Editar persona")
            .setView(vista)
            .setPositiveButton("Guardar") { _, _ ->
                val nombre = etNombre.text?.toString()?.trim().orEmpty()
                val telefono = etTelefono.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }

                if (nombre.isEmpty()) {
                    Toast.makeText(this, "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                lifecycleScope.launch {
                    val departamentos = dao.listarDepartamentos()
                    val opciones = mutableListOf<Long?>(null)
                    departamentos.forEach { opciones.add(it.id) }
                    val seleccion = opciones.getOrNull(spDepartamento.selectedItemPosition)

                    guardarPersona(persona, nombre, telefono, seleccion)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private suspend fun guardarPersona(
        persona: Persona?,
        nombre: String,
        telefono: String?,
        departamentoId: Long?
    ) {
        val existente = dao.buscarPersonaPorNombre(nombre)
        if (existente != null && existente.id != persona?.id) {
            Toast.makeText(this, "Ya existe una persona con ese nombre", Toast.LENGTH_SHORT).show()
            return
        }

        if (persona == null) {
            dao.insertarPersona(
                Persona(
                    nombre = nombre,
                    telefono = telefono,
                    departamentoId = departamentoId
                )
            )
            dao.registrarHistorial("Crear", "Persona", nombre)
        } else {
            dao.actualizarPersona(
                persona.copy(
                    nombre = nombre,
                    telefono = telefono,
                    departamentoId = departamentoId
                )
            )
            dao.registrarHistorial("Editar", "Persona", nombre)
        }
    }

    private fun toggleActivo(persona: Persona) {
        lifecycleScope.launch {
            dao.actualizarPersona(persona.copy(activo = !persona.activo))
            dao.registrarHistorial(if (persona.activo) "Desactivar" else "Activar", "Persona", persona.nombre)
        }
    }

    private fun confirmarEliminar(persona: Persona) {
        lifecycleScope.launch {
            val asignaciones = dao.contarSemanasDePersona(persona.id)
            if (asignaciones > 0) {
                AlertDialog.Builder(this@PersonasActivity)
                    .setTitle("No se puede eliminar")
                    .setMessage(
                        "${persona.nombre} está asignada a $asignaciones semana(s). " +
                                "Puedes desactivarla para que no aparezca en nuevas asignaciones."
                    )
                    .setPositiveButton("OK", null)
                    .show()
            } else {
                AlertDialog.Builder(this@PersonasActivity)
                    .setTitle("Eliminar persona")
                    .setMessage("¿Eliminar a ${persona.nombre}?")
                    .setPositiveButton("Eliminar") { _, _ ->
                        lifecycleScope.launch {
                            dao.eliminarPersona(persona)
                            dao.registrarHistorial("Eliminar", "Persona", persona.nombre)
                        }
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }
}