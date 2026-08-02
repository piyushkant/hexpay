package io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.paymentservice.application.port.outbound.PaymentRequestRepository
import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest
import org.springframework.stereotype.Component

@Component
class PaymentRequestPersistenceAdapter(
	private val jpa: PaymentRequestJpaRepository,
) : PaymentRequestRepository {

	override fun findById(id: String): PaymentRequest? =
		jpa.findById(id).orElse(null)?.toDomain()

	override fun findByIdempotencyKey(idempotencyKey: String): PaymentRequest? =
		jpa.findByIdempotencyKey(idempotencyKey)?.toDomain()

	override fun findAll(): List<PaymentRequest> =
		jpa.findAll().map { it.toDomain() }

	override fun save(paymentRequest: PaymentRequest): PaymentRequest =
		jpa.save(paymentRequest.toJpaEntity()).toDomain()
}
