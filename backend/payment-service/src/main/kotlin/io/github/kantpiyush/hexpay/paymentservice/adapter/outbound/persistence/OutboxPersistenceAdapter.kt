package io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence

import com.fasterxml.jackson.databind.ObjectMapper
import io.github.kantpiyush.hexpay.paymentservice.application.port.outbound.OutboxWriter
import org.springframework.stereotype.Component

// The payload shape the relay will publish, mirroring exactly what Wallet
// Service's PaymentInitiatedListener expects. This is the wire contract
// between the two services; each side defines its own copy of it
// deliberately (plan.md: no shared domain classes between services).
private data class PaymentInitiatedPayload(
	val paymentId: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
)

@Component
class OutboxPersistenceAdapter(
	private val jpa: OutboxEventJpaRepository,
	private val objectMapper: ObjectMapper,
) : OutboxWriter {

	override fun writePaymentInitiated(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long) {
		val payload = PaymentInitiatedPayload(paymentId, fromWalletId, toWalletId, amount)
		jpa.save(
			OutboxEventJpaEntity(
				aggregateId = paymentId,
				eventType = "payment.initiated",
				payloadJson = objectMapper.writeValueAsString(payload),
				published = false,
			),
		)
	}
}
