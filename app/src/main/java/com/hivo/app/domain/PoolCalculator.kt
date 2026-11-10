package com.hivo.app.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** All money is stored in paise (Long). Never use Double for money. */
object PoolCalculator {

    /** Simple interest = principal x monthly rate% x months */
    fun interestPaise(principalPaise: Long, monthlyRatePercent: BigDecimal, months: Int): Long =
        BigDecimal(principalPaise)
            .multiply(monthlyRatePercent)
            .multiply(BigDecimal(months))
            .divide(BigDecimal(100), 0, RoundingMode.HALF_UP)
            .toLong()

    /** Split interest equally among all members except the borrower.
     *  Leftover paise go to the first members so the total always matches. */
    fun splitInterest(interestPaise: Long, memberIds: List<String>, borrowerId: String): Map<String, Long> {
        val receivers = memberIds.filter { it != borrowerId }
        require(receivers.isNotEmpty()) { "No members to share interest" }
        val base = interestPaise / receivers.size
        val extra = (interestPaise % receivers.size).toInt()
        return receivers.mapIndexed { i, id -> id to (base + if (i < extra) 1 else 0) }.toMap()
    }
}
