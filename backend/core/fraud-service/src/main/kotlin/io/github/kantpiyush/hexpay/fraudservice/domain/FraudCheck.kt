package io.github.kantpiyush.hexpay.fraudservice.domain

import java.time.Instant

// PURE domain: the outcome of one risk check, no Spring, no JPA, no Redis.
class FraudCheck(
	val paymentId: String,
	val fromWalletId: String,
	val amount: Long,
	val decision: FraudDecision,
	val reason: String?,
	val checkedAt: Instant = Instant.now(),
)
