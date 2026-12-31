package com.example.gestorguardias.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gestorguardias.R
import com.example.gestorguardias.data.Departamento

class DepartamentoAdapter(
    private var items: List<Departamento>,
    private val onEditar: (Departamento) -> Unit,
    private val onEliminar: (Departamento) -> Unit
) : RecyclerView.Adapter<DepartamentoAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvNombre: TextView = view.findViewById(R.id.tvNombreDepartamento)
        val btnEditar: Button = view.findViewById(R.id.btnEditarDepartamento)
        val btnEliminar: Button = view.findViewById(R.id.btnEliminarDepartamento)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_departamento, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val d = items[position]
        holder.tvNombre.text = d.nombre
        holder.btnEditar.setOnClickListener { onEditar(d) }
        holder.btnEliminar.setOnClickListener { onEliminar(d) }
    }

    override fun getItemCount() = items.size
}