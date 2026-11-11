package com.hivo.app

import androidx.compose.runtime.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class Member(val id: String, val name: String, val phone: String, val role: String)
data class Contribution(val memberId: String, val weekStart: String, val amountPaise: Long)

fun rupees(paise: Long): String =
    "₹ " + NumberFormat.getIntegerInstance(Locale("en", "IN")).format(paise / 100)

object Repo {
    private val db get() = FirebaseFirestore.getInstance()

    fun currentSunday(): LocalDate =
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

    fun setPaid(memberId: String, weekStart: String, amountPaise: Long, paid: Boolean) {
        val ref = db.collection("contributions").document("${weekStart}_$memberId")
        if (paid) {
            ref.set(
                mapOf(
                    "memberId" to memberId,
                    "weekStart" to weekStart,
                    "amountPaise" to amountPaise,
                    "status" to "paid",
                    "paidOn" to FieldValue.serverTimestamp()
                )
            )
        } else ref.delete()
    }

    fun db() = db
}

@Composable
fun rememberMembers(): List<Member> {
    var list by remember { mutableStateOf(emptyList<Member>()) }
    DisposableEffect(Unit) {
        val reg = Repo.db().collection("members").addSnapshotListener { s, _ ->
            if (s != null) list = s.documents.map {
                Member(it.id, it.getString("name") ?: "", it.getString("phone") ?: "", it.getString("role") ?: "member")
            }.sortedBy { it.name.lowercase() }
        }
        onDispose { reg.remove() }
    }
    return list
}

@Composable
fun rememberContributions(): List<Contribution> {
    var list by remember { mutableStateOf(emptyList<Contribution>()) }
    DisposableEffect(Unit) {
        val reg = Repo.db().collection("contributions").addSnapshotListener { s, _ ->
            if (s != null) list = s.documents.map {
                Contribution(it.getString("memberId") ?: "", it.getString("weekStart") ?: "", it.getLong("amountPaise") ?: 0L)
            }
        }
        onDispose { reg.remove() }
    }
    return list
}

@Composable
fun rememberWeeklyAmount(): Long {
    var amount by remember { mutableStateOf(10000L) }
    DisposableEffect(Unit) {
        val reg = Repo.db().collection("settings").document("pool").addSnapshotListener { s, _ ->
            amount = s?.getLong("weeklyAmountPaise") ?: 10000L
        }
        onDispose { reg.remove() }
    }
    return amount
}
