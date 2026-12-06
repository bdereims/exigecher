package com.b2r1s.exigecher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val onItemClick: (AppInfo) -> Unit,
    private val onItemLongClick: (AppInfo) -> Unit,
    private val itemLayoutResId: Int = R.layout.item_app_grid
) : RecyclerView.Adapter<AppAdapter.ViewHolder>() {

    private var appList: List<AppInfo> = emptyList()

    fun submitList(newList: List<AppInfo>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = appList.size
            override fun getNewListSize(): Int = newList.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldApp = appList[oldItemPosition]
                val newApp = newList[newItemPosition]
                return oldApp.packageName == newApp.packageName &&
                        oldApp.activityName == newApp.activityName
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldApp = appList[oldItemPosition]
                val newApp = newList[newItemPosition]
                return oldApp.label == newApp.label
            }
        }

        val diffResult = DiffUtil.calculateDiff(diffCallback)
        appList = newList.toList()
        diffResult.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(itemLayoutResId, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(appList[position])
    }

    override fun getItemCount(): Int = appList.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgAppIcon: ImageView = itemView.findViewById(R.id.imgAppIcon)
        private val tvAppLabel: TextView = itemView.findViewById(R.id.tvAppLabel)

        fun bind(app: AppInfo) {
            tvAppLabel.text = app.label
            if (app.icon != null) {
                imgAppIcon.setImageDrawable(app.icon)
            } else {
                imgAppIcon.setImageResource(android.R.drawable.sym_def_app_icon)
            }

            itemView.setOnClickListener { onItemClick(app) }
            itemView.setOnLongClickListener {
                onItemLongClick(app)
                true
            }
        }
    }
}
