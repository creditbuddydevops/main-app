package `in`.org.creditbuddy.app.utils

import kotlin.math.roundToInt

object LoanMath {
    /**
     * Calculates flat 5% annualized equivalent proportional interest for Personal Cash Loan:
     * Interest = round(Amount * 0.05 * (TenureDays / 30))
     */
    fun calculatePersonalInterest(amount: Double, tenureDays: Int): Double {
        val interest = amount * 0.05 * (tenureDays.toDouble() / 30.0)
        return interest.roundToInt().toDouble()
    }

    /**
     * Calculates 10-day extension penalty:
     * Penalty = round(RemainingAmount * 0.02 * (ExtendDays / 7))
     */
    fun calculateExtensionPenalty(remainingAmount: Double, extendDays: Int = 10): Double {
        val penalty = remainingAmount * 0.02 * (extendDays.toDouble() / 7.0)
        return penalty.roundToInt().toDouble()
    }

    /**
     * Calculates APR for Key Fact Statement:
     * APR = (Total Interest + Fees) / Disbursed Amount * (365 / TenureDays) * 100
     */
    fun calculateApr(amount: Double, interest: Double, processingFee: Double, tenureDays: Int): Double {
        val netDisbursed = (amount - interest - processingFee).coerceAtLeast(1.0)
        val apr = ((interest + processingFee) / netDisbursed) * (365.0 / tenureDays.toDouble()) * 100.0
        return (apr * 10.0).roundToInt() / 10.0
    }
}
