package com.kelvin.karhutla

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.kelvin.karhutla.databinding.RowIncidentBinding

class ReportAdapter(private val onClick:(Incident)->Unit):RecyclerView.Adapter<ReportAdapter.Holder>() {
    private var reports:List<Incident> = emptyList()
    fun submit(values:List<Incident>){reports=values.toList();notifyDataSetChanged()}
    override fun getItemCount()=reports.size
    override fun onCreateViewHolder(parent:ViewGroup,viewType:Int) = Holder(RowIncidentBinding.inflate(LayoutInflater.from(parent.context),parent,false))
    override fun onBindViewHolder(holder:Holder,position:Int){holder.bind(reports[position])}
    inner class Holder(private val b:RowIncidentBinding):RecyclerView.ViewHolder(b.root) {
        fun bind(report:Incident){
            b.rowKind.text=report.kind
            b.rowStatus.text=report.status
            b.rowDescription.text=report.description
            b.rowMeta.text="#${report.id}  •  ${report.createdAt}  •  ${AppUi.formatCoords(report.latitude,report.longitude)}"
            val pair=AppUi.statusColor(report.status)
            b.rowStatus.setTextColor(ContextCompat.getColor(b.root.context,pair.second))
            b.rowStatus.background?.mutate()?.setTint(ContextCompat.getColor(b.root.context,pair.first))
            b.card.setOnClickListener { onClick(report) }
        }
    }
}
