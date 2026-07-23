package com.example.habbit.ui.habits.adapter

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.AbsListView
import android.widget.TextView
import com.example.habbit.R

class HabitIconAdapter(
    private val icons: List<String>
) : BaseAdapter() {

    override fun getCount(): Int = icons.size
    override fun getItem(position: Int): String = icons[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val size = (46 * parent.resources.displayMetrics.density).toInt()
        val textView = (convertView as? TextView) ?: TextView(parent.context).apply {
            layoutParams = AbsListView.LayoutParams(size, size)
            gravity = Gravity.CENTER
            textSize = 23f
            setBackgroundResource(R.drawable.bg_chip)
        }
        textView.text = icons[position]
        return textView
    }
}
