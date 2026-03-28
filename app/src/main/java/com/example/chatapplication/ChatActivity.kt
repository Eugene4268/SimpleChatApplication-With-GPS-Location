package com.example.chatapplication

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import android.location.Geocoder
import android.location.LocationManager
import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import android.location.Location
import java.util.Locale


class ChatActivity : AppCompatActivity() {


    private lateinit var recyclerView: RecyclerView
    private lateinit var editTextMessage: EditText
    private lateinit var buttonSend: Button
    private lateinit var chatAdapter: ChatAdapter

    private lateinit var chatTitle: TextView

    private val messages = mutableListOf<ChatMessage>()

    private val firestore = FirebaseFirestore.getInstance()

    private lateinit var userName: String
    private lateinit var receiverName: String
    private lateinit var chatRoomId: String

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var chatLocation: TextView

    private val messagesCollection
        get() = firestore.collection("chats")
            .document(chatRoomId)
            .collection("messages")

    private fun getLocation() {

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->

                if (location != null) {

                    val geocoder = Geocoder(this, Locale.getDefault())

                    val addresses = try {
                        geocoder.getFromLocation(
                            location.latitude,
                            location.longitude,
                            1
                        )
                    } catch (e: Exception) {
                        null
                    }

                    if (!addresses.isNullOrEmpty()) {

                        val address = addresses[0]

                        val area = address.subLocality ?: ""
                        val city = address.locality ?: ""

                        val text = when {
                            area.isNotEmpty() && city.isNotEmpty() -> "📍 $area • $city"
                            city.isNotEmpty() -> "📍 $city"
                            else -> "📍 Unknown"
                        }

                        // Update Firestore so the receiver can see your location
                        firestore.collection("users")
                            .document(userName)
                            .update("location", text)
                    }
                }
            }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 1 && grantResults.isNotEmpty()
            && grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            getLocation()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        // 1. Initialize Views
        chatTitle = findViewById(R.id.chatTitle)
        chatLocation = findViewById(R.id.chatLocation)
        recyclerView = findViewById(R.id.recyclerView)
        editTextMessage = findViewById(R.id.editTextMessage)
        buttonSend = findViewById(R.id.buttonSend)

        // 2. Initialize Data FROM INTENT
        userName = intent.getStringExtra("USER_NAME") ?: "Anonymous"
        receiverName = intent.getStringExtra("RECEIVER_NAME") ?: "Unknown"

        chatTitle.text = receiverName
        chatRoomId = if (userName < receiverName) "${userName}_${receiverName}" else "${receiverName}_${userName}"

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // 3. Setup Components
        setupRecyclerView()
        fetchExistingMessages()
        listenForNewMessages()

        // 4. Handle Location
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
        } else {
            getLocation()
            loadReceiverLocation()
        }

        buttonSend.setOnClickListener {
            sendMessage()
        }
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(messages, userName)
        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true
        recyclerView.layoutManager = layoutManager
        recyclerView.adapter = chatAdapter
    }

    private fun sendMessage() {
        val messageText = editTextMessage.text.toString().trim()
        if (messageText.isEmpty()) return

        val messageId = messagesCollection.document().id
        val message = ChatMessage(
            id = messageId,
            message = messageText,
            senderId = userName,
            timestamp = System.currentTimeMillis()
        )

        messagesCollection.document(messageId).set(message)
            .addOnSuccessListener {
                firestore.collection("chats").document(chatRoomId).set(
                    mapOf("lastMessage" to message.message, "lastTimestamp" to message.timestamp)
                )
                editTextMessage.text.clear()
            }
    }

    private fun fetchExistingMessages() {
        messagesCollection.orderBy("timestamp", Query.Direction.ASCENDING).get()
            .addOnSuccessListener { snapshot ->
                messages.clear()
                for (document in snapshot.documents) {
                    val message = document.toObject(ChatMessage::class.java)
                    if (message != null) messages.add(message)
                }
                chatAdapter.notifyDataSetChanged()
                if (messages.isNotEmpty()) recyclerView.smoothScrollToPosition(messages.size - 1)
            }
    }

    private fun loadReceiverLocation() {
        firestore.collection("users").document(receiverName)
            .addSnapshotListener { doc, _ ->
                val loc = doc?.getString("location")
                if (loc != null) {
                    chatLocation.text = "📍 $receiverName • ${loc.replace("📍 ", "")}"
                } else {
                    chatLocation.text = "📍 $receiverName • Location hidden"
                }
            }
    }

    private fun listenForNewMessages() {
        messagesCollection.orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (snapshot != null) {
                    messages.clear()
                    for (document in snapshot.documents) {
                        val message = document.toObject(ChatMessage::class.java)
                        if (message != null) messages.add(message)
                    }
                    chatAdapter.notifyDataSetChanged()
                    if (messages.isNotEmpty()) recyclerView.smoothScrollToPosition(messages.size - 1)
                }
            }
    }
}