# Hivo data model (Firestore, money in paise)
- members/{uid}: name, phone, role (admin|member), joinedOn
- contributions/{id}: memberId, weekStart (Sunday), amountPaise, status (paid|pending), paidOn
- loans/{id}: memberId, principalPaise, monthlyRatePercent, months, startDate, status (requested|approved|active|closed)
- repayments/{id}: loanId, amountPaise, interestPaise, paidOn
- interestShares/{id}: repaymentId, memberId, sharePaise
- settings/pool: weeklyAmountPaise, maxLoanPercentOfPool
