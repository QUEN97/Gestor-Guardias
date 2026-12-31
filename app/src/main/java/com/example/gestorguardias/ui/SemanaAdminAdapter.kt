package com.example.gestorguardias.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gestorguardias.R
import com.example.gestorguardias.data.Semana
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.LocalDate

class SemanaAdminAdapter(
    private var items: List<Semana>,
    private val nombresPorId: Map<Long, String>,
    private val onEditar: (Semana) -> Unit,
    private val onEliminar: (Semana) -> Unit,
    private val hoy: LocalDate = LocalDate.now()
) : RecyclerView.Adapter<SemanaAdminAdapter.VH>() {

    private val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES"))

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvRango: TextView = view.findViewById(R.id.tvRangoAdmin)
        val tvNocturna: TextView = view.findViewById(R.id.tvNocturnaAdmin)
        val tvMatutina: TextView = view.findViewById(R.id.tvMatutinaAdmin)
        val btnEditar: Button = view.findViewById(R.id.btnEditarSemana)
        val btnEliminar: Button = view.findViewById(R.id.btnEliminarSemana)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_semana_admin, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val s = items[position]
        val esActual = !hoy.isBefore(s.fechaInicio) && !hoy.isAfter(s.fechaFin)

        holder.tvRango.text = "${s.fechaInicio.format(fmt)} – ${s.fechaFin.format(fmt)}" +
                if (esActual) "  ← actual" else ""
        holder.tvRango.setTextColor(
            if (esActual) 0xFF556B2F.toInt() else 0xFF6E6E6E.toInt()
        )
        holder.tvNocturna.text = nombresPorId[s.guardiaNocturnaId] ?: "(desconocida)"
        holder.tvMatutina.text = nombresPorId[s.guardiaMatutinaId] ?: "(desconocida)"

        holder.btnEditar.setOnClickListener { onEditar(s) }
        holder.btnEliminar.setOnClickListener { onEliminar(s) }
    }

    override fun getItemCount() = items.size
}