package io.github.kantpiyush.hexpay.fraudservice.domain

// PURE domain service: the actual fraud DECISION, given facts already
// gathered elsewhere. This class knows nothing about Redis or TiDB, only
// numbers and thresholds, that split is deliberate: FETCHING the facts
// (recentPaymentCount from Redis, recentSpendTotal from TiDB) is outbound
// port work in the application service; DECIDING what they mean is a pure,
// fast, fully unit-testable rule.
//
// Two rules, matching plan.md's two-layer fraud design:
//   1. Velocity (Redis-backed): too many payments too fast from one wallet.
//   2. Spend threshold (TiDB-backed): this payment would push the wallet's
//      recent spend over a limit.
object FraudRules {

	const val VELOCITY_LIMIT = 3 // max payments allowed in the tracking window
	const val SPEND_THRESHOLD = 500L // max total spend allowed in the tracking window

	fun evaluate(
		paymentId: String,
		fromWalletId: String,
		amount: Long,
		recentPaymentCount: Long,
		recentSpendTotal: Long,
	): FraudCheck {
		if (recentPaymentCount > VELOCITY_LIMIT) {
			return FraudCheck(
				paymentId, fromWalletId, amount, FraudDecision.REJECTED,
				reason = "Velocity limit exceeded: $recentPaymentCount payments in the tracking window (limit $VELOCITY_LIMIT).",
			)
		}
		val projectedSpend = recentSpendTotal + amount
		if (projectedSpend > SPEND_THRESHOLD) {
			return FraudCheck(
				paymentId, fromWalletId, amount, FraudDecision.REJECTED,
				reason = "Spend threshold exceeded: $projectedSpend would exceed the limit of $SPEND_THRESHOLD in the tracking window.",
			)
		}
		return FraudCheck(paymentId, fromWalletId, amount, FraudDecision.APPROVED, reason = null)
	}
}
