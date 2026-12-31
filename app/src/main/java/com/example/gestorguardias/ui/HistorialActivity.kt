package com.example.gestorguardias.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gestorguardias.R
import com.example.gestorguardias.data.GuardiasDatabase
import com.example.gestorguardias.data.Historial
import com.example.gestorguardias.databinding.ActivityHistorialBinding
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

class HistorialActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistorialBinding
    private val db by lazy { GuardiasDatabase.getInstance(this) }
    private val dao by lazy { db.dao() }
    private val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale("es", "ES"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistorialBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rvHistorial.layoutManager = LinearLayoutManager(this)
        binding.toolbarHistorial.setNavigationOnClickListener { finish() }

        lifecycleScope.launch {
            dao.listarHistorialFlow(200).collect { lista ->
                binding.tvVacioHistorial.visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
                binding.rvHistorial.adapter = HistorialAdapter(lista, fmt)
            }
        }
    }
}

class HistorialAdapter(
    private val items: List<Historial>,
    private val fmt: DateTimeFormatter
) : RecyclerView.Adapter<HistorialAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvFecha: TextView = view.findViewById(R.id.tvFechaHistorial)
        val tvAccion: TextView = view.findViewById(R.id.tvAccionHistorial)
        val tvDetalle: TextView = view.findViewById(R.id.tvDetalleHistorial)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_historial, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val h = items[position]
        holder.tvFecha.text = h.fechaHora.format(fmt)
        holder.tvAccion.text = "${h.accion} · ${h.entidad}"
        holder.tvDetalle.text = h.detalle
    }

    override fun getItemCount() = items.size
}