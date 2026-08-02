package io.github.kantpiyush.hexpay.paymentservice.application.port.outbound

// OUTBOUND PORT: the OUTBOX pattern (plan.md section 3c). This does NOT
// publish to Kafka. It writes an unpublished event row, in the SAME local
// transaction as the PaymentRequest save. A separate relay (not part of this
// port, see adapter/outbound/messaging/OutboxRelay.kt) reads unpublished rows
// afterward and publishes them. That split is the whole point: the
// use case only ever needs a database write to succeed, which is exactly
// as reliable as the PaymentRequest write it commits alongside.
interface OutboxWriter {
	fun writePaymentInitiated(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long)
}
