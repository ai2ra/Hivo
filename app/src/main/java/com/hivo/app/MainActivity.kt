package com.hivo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

private val Gold = Color(0xFFFFB000)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color.Black, onPrimary = Color.White)) {
                var loggedIn by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }
                if (loggedIn) {
                    HomeScreen(onSignOut = { FirebaseAuth.getInstance().signOut(); loggedIn = false })
                } else {
                    LoginScreen(onLoggedIn = { loggedIn = true })
                }
            }
        }
    }
}

@Composable
fun LoginScreen(onLoggedIn: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Hivo", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
        Text("Save together. Grow together.", color = Color.Gray)
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it },
            label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Color.Red) }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                busy = true; error = null
                FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password)
                    .addOnCompleteListener { task ->
                        busy = false
                        if (task.isSuccessful) onLoggedIn()
                        else error = task.exception?.localizedMessage ?: "Login failed"
                    }
            },
            enabled = !busy && email.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
        ) { Text(if (busy) "Please wait..." else "Login") }
    }
}

@Composable
fun HomeScreen(onSignOut: () -> Unit) {
    val user = FirebaseAuth.getInstance().currentUser
    var status by remember { mutableStateOf("Checking membership...") }
    var isMember by remember { mutableStateOf(false) }

    LaunchedEffect(user?.uid) {
        val uid = user?.uid ?: return@LaunchedEffect
        FirebaseFirestore.getInstance().collection("members").document(uid).get()
            .addOnSuccessListener { d ->
                if (d.exists()) {
                    isMember = true
                    status = "Welcome, ${d.getString("name") ?: ""} (${d.getString("role") ?: "member"})"
                } else status = "No members document found.\nUID: $uid"
            }
            .addOnFailureListener { e -> status = "Error: ${e.localizedMessage}\nUID: $uid" }
    }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("Hivo", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        SelectionContainer { Text(status, color = Color.Gray) }
        if (isMember) {
            StatCard("Pool balance", "₹ 37,500")
            StatCard("My savings", "₹ 1,500")
            StatCard("Interest earned", "₹ 120")
            Button(
                onClick = {}, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
            ) { Text("Pay this week (₹100)") }
            OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Request loan") }
        }
        TextButton(onClick = onSignOut) { Text("Sign out") }
    }
}

@Composable
fun StatCard(label: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Color.DarkGray)
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}
