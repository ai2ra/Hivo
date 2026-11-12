package com.hivo.app

import androidx.compose.runtime.*
import com.google.firebase.firestore.FieldValue
import com.hivo.app.domain.PoolCalculator
import java.math.BigDecimal
import java.time.LocalDate

data class Loan(
    val id: String, val memberId: String, val memberName: String,
    val principalPaise: Long, val months: Int, val ratePercent: Double,
    val interestPaise: Long, val status: String, val dueOn: String, val createdSec: Long
)
data class Repayment(val loanId: String, val memberId: String, val amountPaise: Long)
data class InterestShare(val loanId: String, val memberId: String, val sharePaise: Long)

/** Money in the pool = contributions + repayments received - loans handed out. */
fun poolPaise(c: List<Contribution>, r: List<Repayment>, l: List<Loan>): Long =
    c.sumOf { it.amountPaise } + r.sumOf { it.amountPaise } -
        l.filter { it.status == "active" || it.status == "closed" }.sumOf { it.principalPaise }

@Composable
fun rememberLoans(): List<Loan> {
    var list by remember { mutableStateOf(emptyList<Loan>()) }
    DisposableEffect(Unit) {
        val reg = Repo.db().collection("loans").addSnapshotListener { s, _ ->
            if (s != null) list = s.documents.map {
                Loan(
                    it.id, it.getString("memberId") ?: "", it.getString("memberName") ?: "",
                    it.getLong("principalPaise") ?: 0L, (it.getLong("months") ?: 0L).toInt(),
                    it.getDouble("monthlyRatePercent") ?: 0.0, it.getLong("interestPaise") ?: 0L,
                    it.getString("status") ?: "", it.getString("dueOn") ?: "",
                    it.getTimestamp("requestedOn")?.seconds ?: 0L
                )
            }.sortedByDescending { it.createdSec }
        }
        onDispose { reg.remove() }
    }
    return list
}

@Composable
fun rememberRepayments(): List<Repayment> {
    var list by remember { mutableStateOf(emptyList<Repayment>()) }
    DisposableEffect(Unit) {
        val reg = Repo.db().collection("repayments").addSnapshotListener { s, _ ->
            if (s != null) list = s.documents.map {
                Repayment(it.getString("loanId") ?: "", it.getString("memberId") ?: "", it.getLong("amountPaise") ?: 0L)
            }
        }
        onDispose { reg.remove() }
    }
    return list
}

@Composable
fun rememberInterestShares(): List<InterestShare> {
    var list by remember { mutableStateOf(emptyList<InterestShare>()) }
    DisposableEffect(Unit) {
        val reg = Repo.db().collection("interestShares").addSnapshotListener { s, _ ->
            if (s != null) list = s.documents.map {
                InterestShare(it.getString("loanId") ?: "", it.getString("memberId") ?: "", it.getLong("sharePaise") ?: 0L)
            }
        }
        onDispose { reg.remove() }
    }
    return list
}

@Composable
fun rememberRate(): Double {
    var rate by remember { mutableStateOf(2.0) }
    DisposableEffect(Unit) {
        val reg = Repo.db().collection("settings").document("pool").addSnapshotListener { s, _ ->
            rate = s?.getDouble("monthlyRatePercent") ?: 2.0
        }
        onDispose { reg.remove() }
    }
    return rate
}

object LoanRepo {
    private val db get() = Repo.db()

    fun request(me: Member, principalPaise: Long, months: Int, onDone: (String?) -> Unit) {
        db.collection("loans").add(
            mapOf(
                "memberId" to me.id, "memberName" to me.name,
                "principalPaise" to principalPaise, "months" to months,
                "status" to "requested", "requestedOn" to FieldValue.serverTimestamp()
            )
        ).addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(it.localizedMessage ?: "Failed") }
    }

    fun approve(l: Loan, ratePercent: Double) {
        val interest = PoolCalculator.interestPaise(l.principalPaise, BigDecimal.valueOf(ratePercent), l.months)
        db.collection("loans").document(l.id).update(
            mapOf(
                "status" to "active", "monthlyRatePercent" to ratePercent, "interestPaise" to interest,
                "disbursedOn" to FieldValue.serverTimestamp(),
                "dueOn" to LocalDate.now().plusMonths(l.months.toLong()).toString()
            )
        )
    }

    fun reject(l: Loan) {
        db.collection("loans").document(l.id).update("status", "rejected")
    }

    /** One atomic batch: close the loan, record the repayment, share the interest among everyone except the borrower. */
    fun markRepaid(l: Loan, members: List<Member>) {
        val receivers = members.filter { it.id != l.memberId }
        val b = db.batch()
        b.update(
            db.collection("loans").document(l.id),
            mapOf("status" to "closed", "repaidOn" to FieldValue.serverTimestamp())
        )
        b.set(
            db.collection("repayments").document(l.id),
            mapOf(
                "loanId" to l.id, "memberId" to l.memberId,
                "amountPaise" to l.principalPaise + l.interestPaise,
                "interestPaise" to l.interestPaise, "paidOn" to FieldValue.serverTimestamp()
            )
        )
        if (receivers.isNotEmpty() && l.interestPaise > 0) {
            val shares = PoolCalculator.splitInterest(l.interestPaise, members.map { it.id }, l.memberId)
            shares.forEach { (mid, amt) ->
                if (amt > 0) b.set(
                    db.collection("interestShares").document("${l.id}_$mid"),
                    mapOf("loanId" to l.id, "memberId" to mid, "sharePaise" to amt)
                )
            }
        }
        b.commit()
    }
}
