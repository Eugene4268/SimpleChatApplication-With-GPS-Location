package com.example.chatapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    private lateinit var nameInput: EditText
    private lateinit var enterButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        nameInput = findViewById(R.id.nameInput)
        enterButton = findViewById(R.id.enterButton)

        enterButton.setOnClickListener {

            val name = nameInput.text.toString().trim()

            val firestore = FirebaseFirestore.getInstance()

            firestore.collection("users")
                .document(name)
                .set(mapOf("name" to name))

            if (name.isNotEmpty()) {

                val intent = Intent(this, UserListActivity::class.java)

                intent.putExtra("USER_NAME", name)

                startActivity(intent)

            }
        }
    }
}