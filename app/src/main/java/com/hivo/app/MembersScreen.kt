package com.hivo.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue

private val Gold = Color(0xFFFFB000)

/** Second Firebase instance, so creating a user does not sign the admin out. */
private fun secondaryAuth(): FirebaseAuth {
    val main = FirebaseApp.getInstance()
    val app = try {
        FirebaseApp.getInstance("secondary")
    } catch (e: IllegalStateException) {
        FirebaseApp.initializeApp(main.applicationContext, main.options, "secondary")
    }
    return FirebaseAuth.getInstance(app)
}

private fun randomPassword(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"
    val r = java.security.SecureRandom()
    return (1..8).map { chars[r.nextInt(chars.length)] }.joinToString("")
}

@Composable
fun MembersScreen(onBack: () -> Unit) {
    val members = rememberMembers()
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var toRemove by remember { mutableStateOf<Member?>(null) }

    fun addMember() {
        val digits = phone.filter { it.isDigit() }
        if (name.isBlank() || digits.length != 10) { message = "Enter a name and a 10-digit phone number."; return }
        val loginEmail = email.trim().ifBlank { "$digits@hivo.app" }
        val password = randomPassword()
        busy = true; message = null
        val auth = secondaryAuth()
        auth.createUserWithEmailAndPassword(loginEmail, password)
            .addOnSuccessListener { res ->
                val uid = res.user!!.uid
                auth.signOut()
                Repo.db().collection("members").document(uid).set(
                    mapOf(
                        "name" to name.trim(), "phone" to digits, "email" to loginEmail,
                        "role" to "member", "joinedOn" to FieldValue.serverTimestamp()
                    )
                ).addOnSuccessListener {
                    busy = false
                    message = "Added ${name.trim()}.\nLogin email: $loginEmail\nTemporary password: $password\n(Share this with them privately.)"
                    name = ""; phone = ""; email = ""
                }.addOnFailureListener { e -> busy = false; message = "Saved login but member record failed: ${e.localizedMessage}" }
            }
            .addOnFailureListener { e -> busy = false; message = "Failed: ${e.localizedMessage}" }
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onBack) { Text("← Back") }
        Text("Members (${members.size})", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = phone, onValueChange = { phone = it }, label = { Text("Phone (10 digits)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Email (optional)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { addMember() }, enabled = !busy, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
        ) { Text(if (busy) "Adding..." else "Add member") }
        message?.let { SelectionContainer { Text(it, color = Color.DarkGray, modifier = Modifier.padding(vertical = 8.dp)) } }
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(members, key = { it.id }) { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(m.name + if (m.role == "admin") " (admin)" else "", fontWeight = FontWeight.Bold)
                        Text(m.phone, color = Color.Gray, fontSize = 13.sp)
                    }
                    if (m.role != "admin") TextButton(onClick = { toRemove = m }) { Text("Remove", color = Color.Red) }
                }
                HorizontalDivider()
            }
        }
    }

    toRemove?.let { m ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Remove ${m.name}?") },
            text = { Text("They will lose access. Their past payment records stay.") },
            confirmButton = {
                TextButton(onClick = { Repo.db().collection("members").document(m.id).delete(); toRemove = null }) { Text("Remove", color = Color.Red) }
            },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Cancel") } }
        )
    }
}
