package io.github.kantpiyush.hexpay.paymentservice.domain

import java.time.Instant
import java.util.UUID

// PURE domain: the saga's own record of a payment, as Payment Service (the
// orchestrator, plan.md section 1) sees it. No Spring, no JPA. This is a
// SEPARATE thing from Wallet Service's Wallet/LedgerEntry, and deliberately
// so: each service owns its own view of the world, plan.md's
// database-per-service rule.
class PaymentRequest(
	val id: String = UUID.randomUUID().toString(),
	val idempotencyKey: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
	status: PaymentStatus = PaymentStatus.INITIATED,
	failureReason: String? = null,
	val createdAt: Instant = Instant.now(),
) {
	var status: PaymentStatus = status
		private set

	var failureReason: String? = failureReason
		private set

	// The saga's state machine (plan.md section 3b): a payment only moves
	// forward from INITIATED, once. Settling or failing an already-finished
	// payment would mean two conflicting Kafka results arrived for the same
	// paymentId, which should never happen, but the domain refuses it rather
	// than silently overwriting the outcome.
	fun markSettled() {
		require(status == PaymentStatus.INITIATED) {
			"Cannot settle payment $id from status $status."
		}
		status = PaymentStatus.SETTLED
	}

	fun markFailed(reason: String) {
		require(status == PaymentStatus.INITIATED) {
			"Cannot fail payment $id from status $status."
		}
		status = PaymentStatus.FAILED
		failureReason = reason
	}
}
