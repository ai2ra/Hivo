package com.hivo.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter

@Composable
fun PaymentsScreen(onBack: () -> Unit) {
    val members = rememberMembers()
    val contribs = rememberContributions()
    val weekly = rememberWeeklyAmount()
    val thisSunday = Repo.currentSunday()
    var week by remember { mutableStateOf(thisSunday) }
    val ws = week.toString()
    val thisWeek = contribs.filter { it.weekStart == ws }
    val paidIds = thisWeek.map { it.memberId }.toSet()
    val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onBack) { Text("← Back") }
        Text("Weekly payments", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { week = week.minusWeeks(1) }) { Text("‹ Prev") }
            Text("Week of ${week.format(fmt)}", fontWeight = FontWeight.Bold)
            TextButton(onClick = { week = week.plusWeeks(1) }, enabled = week.isBefore(thisSunday)) { Text("Next ›") }
        }
        Text(
            "Paid ${paidIds.size} / ${members.size}  •  Collected ${rupees(thisWeek.sumOf { it.amountPaise })}",
            color = Color.Gray
        )
        Spacer(Modifier.height(8.dp))
        Text("Tick a member only after you see the payment in the bank statement.", color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(members, key = { it.id }) { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(m.name, fontWeight = FontWeight.Bold)
                        Text(m.phone, color = Color.Gray, fontSize = 13.sp)
                    }
                    Checkbox(checked = m.id in paidIds, onCheckedChange = { Repo.setPaid(m.id, ws, weekly, it) })
                }
                HorizontalDivider()
            }
        }
    }
}
