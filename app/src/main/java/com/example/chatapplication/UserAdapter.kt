package com.example.chatapplication

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

class UserAdapter(
    private val context: Context,
    private val users: List<User>
) : BaseAdapter() {

    override fun getCount(): Int = users.size

    override fun getItem(position: Int): Any = users[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.user_item, parent, false)

        val name = view.findViewById<TextView>(R.id.userName)
        val message = view.findViewById<TextView>(R.id.lastMessage)

        val user = users[position]

        name.text = user.name
        message.text = user.lastMessage

        return view
    }
}