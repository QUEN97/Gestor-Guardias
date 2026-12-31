package com.example.gestorguardias.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gestorguardias.R
import com.example.gestorguardias.data.SemanaConNombres
import java.time.format.DateTimeFormatter
import java.util.Locale

class SemanaAdapter(private val items: List<SemanaConNombres>) :
    RecyclerView.Adapter<SemanaAdapter.VH>() {

    private val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES"))

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvRango: TextView = view.findViewById(R.id.tvRangoItem)
        val tvNocturna: TextView = view.findViewById(R.id.tvNocturnaItem)
        val tvMatutina: TextView = view.findViewById(R.id.tvMatutinaItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_semana, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val s = items[position]
        holder.tvRango.text = "${s.fechaInicio.format(fmt)} – ${s.fechaFin.format(fmt)}"
        holder.tvNocturna.text = s.guardiaNocturna
        holder.tvMatutina.text = s.guardiaMatutina
    }

    override fun getItemCount() = items.size
}