package com.example.chatapplication

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class UserListActivity : AppCompatActivity() {

    private lateinit var listView: ListView

    private lateinit var userName: String

    private val firestore = FirebaseFirestore.getInstance()

    private val users = mutableListOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_user_list)

        listView = findViewById(R.id.userListView)

        userName = intent.getStringExtra("USER_NAME") ?: "Anonymous"

        loadUsers()
    }

    private fun loadUsers() {

        firestore.collection("users")
            .get()
            .addOnSuccessListener { snapshot ->

                users.clear()

                for (document in snapshot.documents) {

                    val name = document.getString("name") ?: continue

                    // don't show yourself in list
                    if (name != userName) {
                        users.add(User(name, "Start chat"))
                    }
                }

                val adapter = UserAdapter(this, users)
                listView.adapter = adapter

                listView.setOnItemClickListener { _, _, position, _ ->

                    val receiver = users[position].name

                    val intent = Intent(this, ChatActivity::class.java)
                    intent.putExtra("RECEIVER_NAME", receiver)
                    intent.putExtra("USER_NAME", userName)

                    startActivity(intent)
                }
            }
    }
}