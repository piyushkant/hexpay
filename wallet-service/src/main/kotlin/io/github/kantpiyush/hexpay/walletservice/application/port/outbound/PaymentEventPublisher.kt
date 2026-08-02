package io.github.kantpiyush.hexpay.walletservice.application.port.outbound

// OUTBOUND PORT: publishing the saga's result. Wallet Service does not know
// or care that this is Kafka underneath, just that it can announce
// "settled" or "failed" for a payment. See plan.md section 5 for the topic
// names this maps to (payment.settled, payment.failed).
interface PaymentEventPublisher {
	fun publishSettled(paymentId: String)
	fun publishFailed(paymentId: String, reason: String)
}
