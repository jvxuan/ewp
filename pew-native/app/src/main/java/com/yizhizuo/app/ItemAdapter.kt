package com.yizhizuo.app

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class ItemAdapter(
    private val onClick: (ItemEntity) -> Unit,
    private val onToggleDone: (ItemEntity, Boolean) -> Unit,
    private val onMove: (String, Int) -> Unit
) : RecyclerView.Adapter<ItemAdapter.VH>() {

    private val items = mutableListOf<ItemEntity>()
    private var overview = false
    private var sortMode = false

    fun submit(list: List<ItemEntity>, overview: Boolean, sortMode: Boolean) {
        items.clear()
        items.addAll(list)
        this.overview = overview
        this.sortMode = sortMode
        notifyDataSetChanged()
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val index: TextView = view.findViewById(R.id.item_index)
        val title: TextView = view.findViewById(R.id.item_title)
        val body: TextView = view.findViewById(R.id.item_body)
        val category: TextView = view.findViewById(R.id.item_category)
        val check: CheckBox = view.findViewById(R.id.chk_done)
        val moveCtrl: View = view.findViewById(R.id.move_ctrl)
        val moveUp: ImageButton = view.findViewById(R.id.move_up)
        val moveDown: ImageButton = view.findViewById(R.id.move_down)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_row, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val ctx = holder.itemView.context
        val locked = sortMode && (item.pinned || item.done)

        holder.index.text = (position + 1).toString()
        holder.index.visibility = if (item.done) View.GONE else View.VISIBLE

        // 总览隐藏勾选；排序态下可排序条目隐藏勾选，锁定条目保留。
        val showCheck = when {
            overview -> false
            sortMode -> locked
            else -> true
        }
        holder.check.visibility = if (showCheck) View.VISIBLE else View.GONE
        holder.check.setOnCheckedChangeListener(null)
        holder.check.isChecked = item.done

        val titleText = item.title.ifBlank { item.body }
        holder.title.text = titleText.ifBlank { ctx.getString(R.string.card_untitled) }
        holder.body.text = item.body
        holder.body.visibility = if (item.body.isBlank()) View.GONE else View.VISIBLE
        holder.category.text = CatLabels.label(ctx, item.category)
        holder.category.visibility = if (overview) View.VISIBLE else View.GONE

        if (item.done) {
            holder.title.paintFlags = holder.title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            holder.title.setTextColor(ContextCompat.getColor(ctx, R.color.muted))
        } else {
            holder.title.paintFlags = holder.title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            holder.title.setTextColor(ContextCompat.getColor(ctx, R.color.text))
        }

        // 排序态：非锁定显示上下箭头，黄边框；锁定保持默认。
        if (sortMode && !overview) {
            holder.moveCtrl.visibility = if (locked) View.GONE else View.VISIBLE
            holder.itemView.background = if (!locked) {
                ctx.getDrawable(R.drawable.card_bg_sort)
            } else {
                ctx.getDrawable(R.drawable.card_bg)
            }
            if (!locked) {
                val prev = items.getOrNull(position - 1)
                val next = items.getOrNull(position + 1)
                val upBlocked = prev == null || prev.pinned || prev.done
                val downBlocked = next == null || next.pinned || next.done
                holder.moveUp.isEnabled = !upBlocked
                holder.moveDown.isEnabled = !downBlocked
                holder.moveUp.alpha = if (upBlocked) 0.35f else 1f
                holder.moveDown.alpha = if (downBlocked) 0.35f else 1f
                holder.moveUp.setOnClickListener { onMove(item.id, -1) }
                holder.moveDown.setOnClickListener { onMove(item.id, 1) }
            }
        } else {
            holder.moveCtrl.visibility = View.GONE
            val bg = when {
                item.done -> R.drawable.card_bg_done
                overview -> R.drawable.card_bg_overview
                position == 0 -> R.drawable.card_bg_first
                else -> R.drawable.card_bg
            }
            holder.itemView.background = ctx.getDrawable(bg)
        }

        holder.check.setOnCheckedChangeListener { _, checked ->
            onToggleDone(item, checked)
        }
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}
