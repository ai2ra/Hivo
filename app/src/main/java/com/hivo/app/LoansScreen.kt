package com.hivo.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hivo.app.domain.PoolCalculator
import java.math.BigDecimal

private val Gold = Color(0xFFFFB000)

@Composable
fun LoansScreen(me: Member, onBack: () -> Unit) {
    val loans = rememberLoans()
    val contribs = rememberContributions()
    val repayments = rememberRepayments()
    val members = rememberMembers()
    val rate = rememberRate()
    val pool = poolPaise(contribs, repayments, loans)
    val isAdmin = me.role == "admin"
    val visible = if (isAdmin) loans else loans.filter { it.memberId == me.id }

    var amount by remember { mutableStateOf("") }
    var months by remember { mutableStateOf("3") }
    var msg by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Loan?>(null) }

    val a = amount.toLongOrNull()
    val m = months.toIntOrNull()

    LazyColumn(Modifier.fillMaxSize().padding(20.dp)) {
        item {
            Spacer(Modifier.height(24.dp))
            TextButton(onClick = onBack) { Text("← Back") }
            Text("Loans", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text("Available to lend: ${rupees(pool)}  •  Rate: $rate% per month", color = Color.Gray)
            Spacer(Modifier.height(12.dp))
            Text("Request a loan", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() } },
                label = { Text("Amount (₹)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = months, onValueChange = { months = it.filter { c -> c.isDigit() } },
                label = { Text("Duration (months, 1-24)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            if (a != null && a > 0 && m != null && m in 1..24) {
                val est = PoolCalculator.interestPaise(a * 100, BigDecimal.valueOf(rate), m)
                Text("Estimated interest: ${rupees(est)}  •  Total to repay: ${rupees(a * 100 + est)}", color = Color.DarkGray)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (a == null || a <= 0 || m == null || m !in 1..24) msg = "Enter an amount and 1-24 months."
                    else if (a * 100 > pool) msg = "Only ${rupees(pool)} is available to lend."
                    else if (loans.any { it.memberId == me.id && (it.status == "requested" || it.status == "active") })
                        msg = "You already have an open loan or request."
                    else LoanRepo.request(me, a * 100, m) { err ->
                        msg = err ?: "Request sent to the admin."
                        if (err == null) amount = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
            ) { Text("Send request") }
            msg?.let { Text(it, color = Color.DarkGray, modifier = Modifier.padding(vertical = 8.dp)) }
            Spacer(Modifier.height(16.dp))
            Text(if (isAdmin) "All loans" else "My loans", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            HorizontalDivider()
        }
        items(visible, key = { it.id }) { l ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(l.memberName, fontWeight = FontWeight.Bold)
                    Text(
                        l.status.replaceFirstChar { it.uppercase() },
                        color = when (l.status) {
                            "active" -> Color(0xFFB36B00); "closed" -> Color(0xFF2E7D32)
                            "rejected" -> Color.Red; else -> Color.Gray
                        }
                    )
                }
                val showInterest = l.status == "active" || l.status == "closed"
                Text("${rupees(l.principalPaise)} for ${l.months} months" + if (showInterest) "  •  interest ${rupees(l.interestPaise)}" else "")
                if (l.status == "active") Text("Due by ${l.dueOn}  •  total ${rupees(l.principalPaise + l.interestPaise)}", color = Color.Gray)
                if (isAdmin && l.status == "requested") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (l.principalPaise > pool) msg = "Not enough in the pool for ${l.memberName}'s request."
                                else LoanRepo.approve(l, rate)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
                        ) { Text("Approve") }
                        OutlinedButton(onClick = { LoanRepo.reject(l) }) { Text("Reject") }
                    }
                }
                if (isAdmin && l.status == "active") {
                    OutlinedButton(onClick = { confirm = l }) { Text("Mark repaid") }
                }
            }
            HorizontalDivider()
        }
    }

    confirm?.let { l ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Confirm repayment") },
            text = {
                Text(
                    "${l.memberName} repaid ${rupees(l.principalPaise + l.interestPaise)} into the bank account? " +
                        "The interest ${rupees(l.interestPaise)} will be shared equally among the other ${members.count { it.id != l.memberId }} members."
                )
            },
            confirmButton = { TextButton(onClick = { LoanRepo.markRepaid(l, members); confirm = null }) { Text("Yes, confirm") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } }
        )
    }
}
