package io.github.kantpiyush.hexpay.paymentservice.application.port.outbound

import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest

interface PaymentRequestRepository {
	fun findById(id: String): PaymentRequest?
	fun findByIdempotencyKey(idempotencyKey: String): PaymentRequest?
	fun findAll(): List<PaymentRequest>
	fun save(paymentRequest: PaymentRequest): PaymentRequest
}
