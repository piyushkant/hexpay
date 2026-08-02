package io.github.kantpiyush.hexpay.paymentservice.adapter.inbound.web

import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest
import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentStatus
import java.time.Instant

// idempotencyKey is REQUIRED, not generated server-side: client-facing
// idempotency (plan.md section 3d) only works if the CLIENT holds a stable
// key across a retry. If the server generated it, a retried request would
// get a fresh key every time and the whole point would be lost.
data class InitiatePaymentRequest(
	val idempotencyKey: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
)

data class PaymentResponse(
	val id: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
	val status: PaymentStatus,
	val failureReason: String?,
	val createdAt: Instant,
)

fun PaymentRequest.toResponse(): PaymentResponse = PaymentResponse(
	id = id,
	fromWalletId = fromWalletId,
	toWalletId = toWalletId,
	amount = amount,
	status = status,
	failureReason = failureReason,
	createdAt = createdAt,
)
