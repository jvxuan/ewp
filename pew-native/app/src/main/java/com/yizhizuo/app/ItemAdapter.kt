package com.yizhizuo.app

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ItemAdapter(
    private val onClick: (ItemEntity) -> Unit,
    private val onToggleDone: (ItemEntity, Boolean) -> Unit
) : RecyclerView.Adapter<ItemAdapter.VH>() {

    private val items = mutableListOf<ItemEntity>()

    fun submit(list: List<ItemEntity>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val index: TextView = view.findViewById(R.id.item_index)
        val title: TextView = view.findViewById(R.id.item_title)
        val body: TextView = view.findViewById(R.id.item_body)
        val category: TextView = view.findViewById(R.id.item_category)
        val check: CheckBox = view.findViewById(R.id.chk_done)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_row, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val ctx = holder.itemView.context

        holder.index.text = (position + 1).toString()
        holder.check.setOnCheckedChangeListener(null)
        holder.check.isChecked = item.done

        val titleText = item.title.ifBlank { item.body }
        holder.title.text = titleText.ifBlank { ctx.getString(R.string.card_untitled) }
        holder.body.text = item.body
        holder.body.visibility = if (item.body.isBlank()) View.GONE else View.VISIBLE
        holder.category.text = CatLabels.label(ctx, item.category)

        if (item.done) {
            holder.title.paintFlags = holder.title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            holder.title.setTextColor(ctx.getColor(R.color.muted))
        } else {
            holder.title.paintFlags = holder.title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            holder.title.setTextColor(ctx.getColor(R.color.text))
        }

        holder.itemView.background = if (position == 0) {
            ctx.getDrawable(R.drawable.card_bg_first)
        } else {
            ctx.getDrawable(R.drawable.card_bg)
        }

        holder.check.setOnCheckedChangeListener { _, checked ->
            onToggleDone(item, checked)
        }
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
