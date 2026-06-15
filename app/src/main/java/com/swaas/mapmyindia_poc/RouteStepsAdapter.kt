package com.swaas.mapmyindia_poc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class RouteStepsAdapter(
    private val steps: List<RouteStepModel>
) : RecyclerView.Adapter<RouteStepsAdapter.StepViewHolder>() {

    class StepViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvInstruction: TextView =
            itemView.findViewById(R.id.tvInstruction)

        val tvRoadName: TextView =
            itemView.findViewById(R.id.tvRoadName)

        val tvStepDistance: TextView =
            itemView.findViewById(R.id.tvStepDistance)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): StepViewHolder {
        val view = LayoutInflater
            .from(parent.context)
            .inflate(
                R.layout.item_route_step,
                parent,
                false
            )

        return StepViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: StepViewHolder,
        position: Int
    ) {
        val item = steps[position]

        holder.tvInstruction.text = item.instruction
        holder.tvRoadName.text = item.roadName
        holder.tvStepDistance.text =
            "${item.distance} • ${item.duration}"
    }

    override fun getItemCount(): Int = steps.size
}