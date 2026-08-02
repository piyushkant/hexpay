package io.github.kantpiyush.hexpay.bff.adapter.inbound.web

import io.github.kantpiyush.hexpay.bff.application.port.inbound.PaymentDetailView
import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentView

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
	val status: String,
	val failureReason: String?,
	val createdAt: String,
)

// The aggregated shape (GET /payments/{id} only, see BffService's comment on
// why the list endpoint stays unenriched). This is client-shaped: exactly
// what a payment detail screen needs, one call, not three.
data class PaymentDetailResponse(
	val payment: PaymentResponse,
	val fromWallet: WalletResponse?,
	val toWallet: WalletResponse?,
)

fun PaymentView.toResponse() = PaymentResponse(id, fromWalletId, toWalletId, amount, status, failureReason, createdAt)

fun PaymentDetailView.toResponse() = PaymentDetailResponse(
	payment = payment.toResponse(),
	fromWallet = fromWallet?.toResponse(),
	toWallet = toWallet?.toResponse(),
)
