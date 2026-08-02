package io.github.kantpiyush.hexpay.walletservice.application.port.outbound

// OUTBOUND PORT: the EVENT-CONSUMER idempotency mechanism from plan.md
// section 3d / 11. Kafka redelivers at-least-once, so this port lets the
// application service ask "have I already transferred money for this
// paymentId?" and, if not, atomically claim it in the SAME transaction as
// the transfer itself (see WalletService). This is a different idempotency
// concern from a client retrying an HTTP call (that one lives in the BFF /
// Payment Service, keyed by an Idempotency-Key header, not by paymentId).
interface ProcessedPaymentGuard {
	// Returns true if this is the first time this paymentId is being claimed
	// (safe to proceed); false if it was already processed (skip, idempotent
	// no-op). Must be called inside the same transaction as the transfer, a
	// unique constraint underneath makes concurrent claims of the same
	// paymentId mutually exclusive, not just a racy read-then-write.
	fun tryClaim(paymentId: String): Boolean
}
