package io.github.kantpiyush.hexpay.fraudservice.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// Pure domain test: no Spring, no Redis, no TiDB, milliseconds. The facts
// (recentPaymentCount, recentSpendTotal) are just passed in directly,
// exactly the payoff of keeping the DECISION separate from FETCHING them.
class FraudRulesTest {

	@Test
	fun `approves when within both velocity and spend limits`() {
		val check = FraudRules.evaluate(
			paymentId = "p1", fromWalletId = "w1", amount = 50,
			recentPaymentCount = 1, recentSpendTotal = 0,
		)
		assertEquals(FraudDecision.APPROVED, check.decision)
		assertNull(check.reason)
	}

	@Test
	fun `rejects when the velocity limit is exceeded`() {
		val check = FraudRules.evaluate(
			paymentId = "p1", fromWalletId = "w1", amount = 10,
			recentPaymentCount = (FraudRules.VELOCITY_LIMIT + 1).toLong(), recentSpendTotal = 0,
		)
		assertEquals(FraudDecision.REJECTED, check.decision)
		assertNotNull(check.reason)
	}

	@Test
	fun `rejects when this payment would push spend over the threshold`() {
		val check = FraudRules.evaluate(
			paymentId = "p1", fromWalletId = "w1", amount = 100,
			recentPaymentCount = 1, recentSpendTotal = FraudRules.SPEND_THRESHOLD,
		)
		assertEquals(FraudDecision.REJECTED, check.decision)
		assertNotNull(check.reason)
	}

	@Test
	fun `approves exactly at the spend threshold, not over it`() {
		val check = FraudRules.evaluate(
			paymentId = "p1", fromWalletId = "w1", amount = FraudRules.SPEND_THRESHOLD,
			recentPaymentCount = 1, recentSpendTotal = 0,
		)
		assertEquals(FraudDecision.APPROVED, check.decision)
	}
}
