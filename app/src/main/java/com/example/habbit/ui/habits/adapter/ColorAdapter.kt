package com.example.habbit.ui.habits.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.AbsListView

class ColorAdapter(
    private val colors: List<String>,
    private val onColorSelected: (String) -> Unit
) : BaseAdapter() {

    override fun getCount(): Int = colors.size
    override fun getItem(position: Int): String = colors[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val density = parent.resources.displayMetrics.density
        val size = (38 * density).toInt()
        val inset = (5 * density).toInt()
        val container = (convertView as? FrameLayout) ?: FrameLayout(parent.context).apply {
            layoutParams = AbsListView.LayoutParams(size, size)
            setPadding(inset, inset, inset, inset)
        }

        val color = colors[position]
        container.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(color))
        }
        container.setOnClickListener { onColorSelected(color) }
        return container
    }
}
