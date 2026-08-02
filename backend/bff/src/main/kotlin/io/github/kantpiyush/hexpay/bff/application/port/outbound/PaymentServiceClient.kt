package io.github.kantpiyush.hexpay.bff.application.port.outbound

data class PaymentView(
	val id: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
	val status: String,
	val failureReason: String?,
	val createdAt: String,
)

interface PaymentServiceClient {
	fun listPayments(): List<PaymentView>
	fun getPayment(id: String): PaymentView?

	// idempotencyKey is REQUIRED here too, and the BFF does NOT check it
	// itself, no store, no port for it. It only forwards what the client
	// sent straight through to Payment Service, which owns the real
	// uniqueness constraint. plan.md section 10: "forwards the idempotency
	// key rather than re-implementing the check."
	fun initiatePayment(idempotencyKey: String, fromWalletId: String, toWalletId: String, amount: Long): PaymentView
}
