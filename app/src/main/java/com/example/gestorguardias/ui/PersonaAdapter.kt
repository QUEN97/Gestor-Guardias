package com.example.gestorguardias.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gestorguardias.R
import com.example.gestorguardias.data.Persona

class PersonaAdapter(
    private var items: List<Persona>,
    private val nombresDepartamento: Map<Long, String>,
    private val onEditar: (Persona) -> Unit,
    private val onToggle: (Persona) -> Unit,
    private val onEliminar: (Persona) -> Unit
) : RecyclerView.Adapter<PersonaAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvNombre: TextView = view.findViewById(R.id.tvNombrePersona)
        val tvEstado: TextView = view.findViewById(R.id.tvEstadoPersona)
        val tvInfo: TextView = view.findViewById(R.id.tvInfoPersona)
        val btnEditar: Button = view.findViewById(R.id.btnEditarPersona)
        val btnToggle: Button = view.findViewById(R.id.btnTogglePersona)
        val btnEliminar: Button = view.findViewById(R.id.btnEliminarPersona)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_persona, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = items[position]
        holder.tvNombre.text = p.nombre
        holder.tvEstado.text = if (p.activo) "Activo" else "Inactivo"
        holder.btnToggle.text = if (p.activo) "Desactivar" else "Activar"

        val depto = p.departamentoId?.let { nombresDepartamento[it] }
        val partes = mutableListOf<String>()
        if (depto != null) partes.add("🏢 $depto")
        if (!p.telefono.isNullOrBlank()) partes.add("📞 ${p.telefono}")
        holder.tvInfo.text = if (partes.isEmpty()) "Sin departamento ni teléfono" else partes.joinToString("  ·  ")

        holder.btnEditar.setOnClickListener { onEditar(p) }
        holder.btnToggle.setOnClickListener { onToggle(p) }
        holder.btnEliminar.setOnClickListener { onEliminar(p) }
    }

    override fun getItemCount() = items.size
}