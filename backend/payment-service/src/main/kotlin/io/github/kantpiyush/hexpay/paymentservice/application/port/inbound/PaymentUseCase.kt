package io.github.kantpiyush.hexpay.paymentservice.application.port.inbound

import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest

// INBOUND PORT: what Payment Service offers. `initiate` is called by the web
// adapter (and, once it exists, the BFF); `recordSettled`/`recordFailed` are
// called by the Kafka listener consuming Wallet Service's result events.
// Same interface either way, the saga orchestrator doesn't care who's asking.
interface PaymentUseCase {
	fun initiate(idempotencyKey: String, fromWalletId: String, toWalletId: String, amount: Long): PaymentRequest
	fun getPayment(id: String): PaymentRequest?
	fun listPayments(): List<PaymentRequest>
	fun recordSettled(paymentId: String)
	fun recordFailed(paymentId: String, reason: String)
}
