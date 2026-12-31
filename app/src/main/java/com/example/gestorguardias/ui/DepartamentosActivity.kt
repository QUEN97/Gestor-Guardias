package com.example.gestorguardias.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gestorguardias.R
import com.example.gestorguardias.data.Departamento
import com.example.gestorguardias.data.GuardiasDatabase
import com.example.gestorguardias.databinding.ActivityDepartamentosBinding
import kotlinx.coroutines.launch

class DepartamentosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDepartamentosBinding
    private val db by lazy { GuardiasDatabase.getInstance(this) }
    private val dao by lazy { db.dao() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDepartamentosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rvDepartamentos.layoutManager = LinearLayoutManager(this)

        binding.toolbarDepartamentos.setNavigationOnClickListener { finish() }

        binding.btnAgregarDepartamento.setOnClickListener {
            mostrarDialogoDepartamento(null)
        }

        lifecycleScope.launch {
            dao.listarDepartamentosFlow().collect { lista ->
                binding.tvVacioDepartamentos.visibility =
                    if (lista.isEmpty()) View.VISIBLE else View.GONE
                binding.rvDepartamentos.adapter = DepartamentoAdapter(
                    items = lista,
                    onEditar = { d -> mostrarDialogoDepartamento(d) },
                    onEliminar = { d -> confirmarEliminar(d) }
                )
            }
        }
    }

    private fun mostrarDialogoDepartamento(existente: Departamento?) {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_departamento, null)
        val etNombre = vista.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etNombreDepartamento)

        etNombre.setText(existente?.nombre ?: "")
        etNombre.setSelection(etNombre.text?.length ?: 0)

        AlertDialog.Builder(this)
            .setTitle(if (existente == null) "Agregar departamento" else "Editar departamento")
            .setView(vista)
            .setPositiveButton("Guardar") { _, _ ->
                val nombre = etNombre.text?.toString()?.trim().orEmpty()
                if (nombre.isEmpty()) {
                    Toast.makeText(this, "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                lifecycleScope.launch {
                    guardarDepartamento(existente, nombre)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private suspend fun guardarDepartamento(existente: Departamento?, nombre: String) {
        val duplicado = dao.buscarDepartamentoPorNombre(nombre)
        if (duplicado != null && duplicado.id != existente?.id) {
            Toast.makeText(this, "Ya existe un departamento con ese nombre", Toast.LENGTH_SHORT).show()
            return
        }
        if (existente == null) {
            dao.insertarDepartamento(Departamento(nombre = nombre))
        } else {
            dao.actualizarDepartamento(existente.copy(nombre = nombre))
        }
        dao.registrarHistorial(if (existente == null) "Crear" else "Editar", "Departamento", nombre)
    }

    private fun confirmarEliminar(departamento: Departamento) {
        lifecycleScope.launch {
            val semanas = dao.contarSemanasDeDepartamento(departamento.id)
            val personas = dao.contarPersonasDeDepartamento(departamento.id)
            if (semanas > 0 || personas > 0) {
                AlertDialog.Builder(this@DepartamentosActivity)
                    .setTitle("No se puede eliminar")
                    .setMessage(
                        "El departamento '${departamento.nombre}' está asignado a " +
                                "$semanas semana(s) y $personas persona(s). " +
                                "Reasígnalos antes de eliminarlo."
                    )
                    .setPositiveButton("OK", null)
                    .show()
            } else {
                AlertDialog.Builder(this@DepartamentosActivity)
                    .setTitle("Eliminar departamento")
                    .setMessage("¿Eliminar '${departamento.nombre}'?")
                    .setPositiveButton("Eliminar") { _, _ ->
                        lifecycleScope.launch {
                            dao.eliminarDepartamento(departamento)
                            dao.registrarHistorial("Eliminar", "Departamento", departamento.nombre)
                        }
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }
}