package com.example.gestorguardias.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gestorguardias.AdminPin
import com.example.gestorguardias.R
import com.example.gestorguardias.data.Departamento
import com.example.gestorguardias.data.GuardiasDatabase
import com.example.gestorguardias.databinding.ActivityMainBinding
import com.example.gestorguardias.excel.ExcelExporter
import com.example.gestorguardias.excel.ExcelImporter
import com.example.gestorguardias.notif.NotificacionWorker
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val db by lazy { GuardiasDatabase.getInstance(this) }
    private val dao by lazy { db.dao() }
    private val formatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale("es", "ES"))

    private var departamentosActuales: List<Departamento> = emptyList()
    private var departamentoSeleccionadoId: Long? = null
    private var esAdmin = false

    private val prefs by lazy { getSharedPreferences("gestor_guardias", MODE_PRIVATE) }

    private val selectorExcel = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) reimportarDesdeUri(uri)
    }

    private val crearDocumento = registerForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri: Uri? ->
        if (uri != null) exportarA(uri)
    }

    private fun programarNotificacion() {
        val request = androidx.work.PeriodicWorkRequestBuilder<NotificacionWorker>(
            24, java.util.concurrent.TimeUnit.HOURS
        ).build()

        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "cambio_guardia",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private var fechaConsulta: LocalDate = LocalDate.now()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        binding.rvProximas.layoutManager = LinearLayoutManager(this)

        binding.btnImportar.setOnClickListener {
            selectorExcel.launch(arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-excel"
            ))
        }

        binding.btnExportar.setOnClickListener {
            crearDocumento.launch("guardias_export.xlsx")
        }

        binding.btnPersonas.setOnClickListener {
            startActivity(Intent(this, PersonasActivity::class.java))
        }

        binding.btnSemanas.setOnClickListener {
            startActivity(Intent(this, SemanasActivity::class.java))
        }

        binding.btnDepartamentos.setOnClickListener {
            startActivity(Intent(this, DepartamentosActivity::class.java))
        }

        binding.btnCambiarFecha.setOnClickListener {
            mostrarDatePicker(fechaConsulta) { nueva ->
                fechaConsulta = nueva
                lifecycleScope.launch {
                    mostrarGuardiaDeHoy()
                    observarProximas()
                }
            }
        }

        binding.btnAdmin.setOnClickListener {
            if (esAdmin) {
                // Ya está desbloqueado: mostrar menú de opciones admin
                mostrarMenuAdmin()
            } else {
                // Bloqueado: pedir PIN
                pedirPin()
            }
        }

        // Estado inicial: bloqueado
        esAdmin = false
        aplicarEstadoAdmin()

        lifecycleScope.launch {
            importarSiEsNecesario()
            cargarDepartamentosYSeleccionar()
        }

        lifecycleScope.launch {
            dao.listarDepartamentosFlow().collect { lista ->
                val cambio = lista.map { it.id } != departamentosActuales.map { it.id }
                if (cambio) {
                    departamentosActuales = lista
                    actualizarSpinnerDepartamentos()
                }
            }
        }

        programarNotificacion()
    }

    private fun aplicarEstadoAdmin() {
        binding.barraAdmin.visibility = if (esAdmin) View.VISIBLE else View.GONE
        binding.btnAdmin.setImageResource(if (esAdmin) R.drawable.ic_lock_open else R.drawable.ic_lock)
    }

    private fun pedirPin() {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_pin, null)
        val etPin = vista.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etPin)

        AlertDialog.Builder(this)
            .setTitle("Ingresar PIN de administrador")
            .setView(vista)
            .setPositiveButton("Entrar") { _, _ ->
                val pin = etPin.text?.toString()?.trim().orEmpty()
                if (AdminPin.verificar(this, pin)) {
                    esAdmin = true
                    aplicarEstadoAdmin()
                    Toast.makeText(this, "Modo administrador activado", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "PIN incorrecto", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarMenuAdmin() {
        AlertDialog.Builder(this)
            .setTitle("Modo administrador activo")
            .setItems(arrayOf("Ver historial", "Cambiar PIN", "Cerrar sesión admin")) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(this, HistorialActivity::class.java))
                    1 -> mostrarDialogoCambiarPin()
                    2 -> {
                        esAdmin = false
                        aplicarEstadoAdmin()
                        Toast.makeText(this, "Modo administrador cerrado", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoCambiarPin() {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_cambiar_pin, null)
        val etPinActual = vista.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etPinActual)
        val etPinNuevo = vista.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etPinNuevo)

        AlertDialog.Builder(this)
            .setTitle("Cambiar PIN")
            .setView(vista)
            .setPositiveButton("Guardar") { _, _ ->
                val actual = etPinActual.text?.toString()?.trim().orEmpty()
                val nuevo = etPinNuevo.text?.toString()?.trim().orEmpty()

                if (actual.isEmpty() || nuevo.isEmpty()) {
                    Toast.makeText(this, "Debes llenar ambos campos", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (!AdminPin.verificar(this, actual)) {
                    Toast.makeText(this, "PIN actual incorrecto", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (nuevo.length < 4) {
                    Toast.makeText(this, "El PIN nuevo debe tener al menos 4 dígitos", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (nuevo == actual) {
                    Toast.makeText(this, "El PIN nuevo no puede ser igual al actual", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                AdminPin.cambiar(this, nuevo)
                Toast.makeText(this, "PIN actualizado", Toast.LENGTH_SHORT).show()
                lifecycleScope.launch { dao.registrarHistorial("Cambiar PIN", "Sistema", "PIN actualizado") }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private suspend fun cargarDepartamentosYSeleccionar() {
        val lista = dao.listarDepartamentos()
        departamentosActuales = lista

        val guardado = prefs.getLong("depto_seleccionado", -1L)
        departamentoSeleccionadoId = when {
            guardado > 0 && lista.any { it.id == guardado } -> guardado
            lista.isNotEmpty() -> lista.first().id
            else -> null
        }

        actualizarSpinnerDepartamentos()
        mostrarGuardiaDeHoy()
        observarProximas()
    }

    private fun actualizarSpinnerDepartamentos() {
        val opciones = departamentosActuales.map { it.nombre }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, opciones)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spDepartamentoMain.adapter = adapter

        val idx = departamentosActuales.indexOfFirst { it.id == departamentoSeleccionadoId }
        if (idx >= 0) binding.spDepartamentoMain.setSelection(idx)

        binding.spDepartamentoMain.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val depto = departamentosActuales.getOrNull(position) ?: return
                if (depto.id != departamentoSeleccionadoId) {
                    departamentoSeleccionadoId = depto.id
                    prefs.edit().putLong("depto_seleccionado", depto.id).apply()
                    lifecycleScope.launch {
                        mostrarGuardiaDeHoy()
                        observarProximas()
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun mostrarDatePicker(actual: LocalDate, onSelect: (LocalDate) -> Unit) {
        android.app.DatePickerDialog(
            this,
            { _, y, m, d -> onSelect(LocalDate.of(y, m + 1, d)) },
            actual.year, actual.monthValue - 1, actual.dayOfMonth
        ).show()
    }

    private suspend fun importarSiEsNecesario() {
        if (dao.contarSemanas() > 0) return
        assets.open("guardias_2027.xlsx").use { input ->
            ExcelImporter.importar(this, input, dao, anioBase = 2027)
        }
    }

    private fun reimportarDesdeUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                dao.borrarTodo()
                contentResolver.openInputStream(uri)?.use { input ->
                    val insertadas = ExcelImporter.importar(this@MainActivity, input, dao, anioBase = 2027)
                    Toast.makeText(
                        this@MainActivity,
                        "Importadas $insertadas semanas",
                        Toast.LENGTH_SHORT
                    ).show()
                    dao.registrarHistorial("Importar", "Sistema", "Importadas $insertadas semanas")
                } ?: Toast.makeText(
                    this@MainActivity,
                    "No se pudo abrir el archivo",
                    Toast.LENGTH_SHORT
                ).show()

                cargarDepartamentosYSeleccionar()
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Error al importar: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun exportarA(uri: Uri) {
        lifecycleScope.launch {
            try {
                contentResolver.openOutputStream(uri)?.use { output ->
                    val filas = ExcelExporter.exportar(dao, output)
                    Toast.makeText(
                        this@MainActivity,
                        "Exportadas $filas semanas",
                        Toast.LENGTH_SHORT
                    ).show()
                } ?: Toast.makeText(
                    this@MainActivity,
                    "No se pudo abrir el archivo destino",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Error al exportar: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private suspend fun mostrarGuardiaDeHoy() {
        val hoy = fechaConsulta
        binding.tvFechaHoy.text = "Hoy: ${hoy.format(formatter)}"

        val deptoId = departamentoSeleccionadoId
        if (deptoId == null) {
            binding.tvRangoSemana.text = "Sin departamentos. Activa el modo admin para crear uno."
            binding.tvNocturna.text = "—"
            binding.tvMatutina.text = "—"
            ocultarBotonesContacto()
            return
        }

        val semana = dao.semanaActualPorDepartamento(hoy.toString(), deptoId)
        if (semana == null) {
            binding.tvRangoSemana.text = "No hay guardia registrada para esta fecha"
            binding.tvNocturna.text = "—"
            binding.tvMatutina.text = "—"
            ocultarBotonesContacto()
            return
        }

        val fmtCorto = DateTimeFormatter.ofPattern("d MMM", Locale("es", "ES"))
        val fmtLargo = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES"))
        binding.tvRangoSemana.text =
            "${semana.fechaInicio.format(fmtCorto)} al ${semana.fechaFin.format(fmtLargo)}"
        binding.tvNocturna.text = semana.guardiaNocturna
        binding.tvMatutina.text = semana.guardiaMatutina

        configurarBotonesContacto(
            telefono = semana.telefonoNocturna,
            btnLlamar = binding.btnLlamarNocturna,
            btnWhatsapp = binding.btnWhatsappNocturna
        )
        configurarBotonesContacto(
            telefono = semana.telefonoMatutina,
            btnLlamar = binding.btnLlamarMatutina,
            btnWhatsapp = binding.btnWhatsappMatutina
        )
    }

    private fun ocultarBotonesContacto() {
        binding.btnLlamarNocturna.visibility = View.GONE
        binding.btnWhatsappNocturna.visibility = View.GONE
        binding.btnLlamarMatutina.visibility = View.GONE
        binding.btnWhatsappMatutina.visibility = View.GONE
    }

    private fun configurarBotonesContacto(
        telefono: String?,
        btnLlamar: android.widget.ImageButton,
        btnWhatsapp: android.widget.ImageButton
    ) {
        if (telefono.isNullOrBlank()) {
            btnLlamar.visibility = View.GONE
            btnWhatsapp.visibility = View.GONE
            return
        }
        btnLlamar.visibility = View.VISIBLE
        btnWhatsapp.visibility = View.VISIBLE

        btnLlamar.setOnClickListener {
            val intent = Intent(
                Intent.ACTION_DIAL,
                Uri.parse("tel:${telefono.filter { it.isDigit() || it == '+' }}")
            )
            try {
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "No hay app para llamar", Toast.LENGTH_SHORT).show()
            }
        }

        btnWhatsapp.setOnClickListener {
            val soloDigitos = telefono.filter { it.isDigit() }
            val numero = if (soloDigitos.startsWith("52")) soloDigitos else "52$soloDigitos"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$numero"))
            try {
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "WhatsApp no está instalado", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun observarProximas() {
        val deptoId = departamentoSeleccionadoId
        if (deptoId == null) {
            binding.rvProximas.adapter = SemanaAdapter(emptyList())
            return
        }
        val hoy = fechaConsulta
        lifecycleScope.launch {
            dao.proximasSemanasPorDepartamento(hoy.toString(), deptoId, 8).collect { lista ->
                binding.rvProximas.adapter = SemanaAdapter(lista)
            }
        }
    }
}