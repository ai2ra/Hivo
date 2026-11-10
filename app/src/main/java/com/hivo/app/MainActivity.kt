package com.hivo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF000000), onPrimary = Color.White)) { HomeScreen() } }
    }
}

@Composable
fun HomeScreen() {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Hivo", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        Text("Save together. Grow together.", color = Color.Gray)
        StatCard("Pool balance", "₹ 37,500")
        StatCard("My savings", "₹ 1,500")
        StatCard("Interest earned", "₹ 120")
        Button(onClick = {}, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB000), contentColor = Color.Black)) { Text("Pay this week (₹100)") }
        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Request loan") }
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
