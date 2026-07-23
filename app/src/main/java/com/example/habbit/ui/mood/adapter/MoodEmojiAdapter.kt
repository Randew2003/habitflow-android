package com.example.habbit.ui.mood.adapter

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.AbsListView
import android.widget.TextView
import com.example.habbit.R

class MoodEmojiAdapter(
    private val emojis: List<String>,
    private val onEmojiClick: (String) -> Unit
) : BaseAdapter() {

    override fun getCount(): Int = emojis.size
    override fun getItem(position: Int): String = emojis[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val size = (48 * parent.resources.displayMetrics.density).toInt()
        val textView = (convertView as? TextView) ?: TextView(parent.context).apply {
            layoutParams = AbsListView.LayoutParams(size, size)
            gravity = Gravity.CENTER
            textSize = 24f
            setBackgroundResource(R.drawable.bg_chip)
        }
        val emoji = emojis[position]
        textView.text = emoji
        textView.setOnClickListener { onEmojiClick(emoji) }
        return textView
    }
}
