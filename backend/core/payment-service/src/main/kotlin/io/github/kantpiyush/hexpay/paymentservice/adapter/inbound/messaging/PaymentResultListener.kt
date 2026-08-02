package io.github.kantpiyush.hexpay.paymentservice.adapter.inbound.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import io.github.kantpiyush.hexpay.paymentservice.application.port.inbound.PaymentUseCase
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

// This service's own view of the two upstream result messages: Wallet
// Service's (PaymentSettledMessage/PaymentFailedMessage in
// wallet-service's KafkaPaymentEventPublisher.kt) and, since phase 2, Fraud
// Service's rejection (PaymentRiskRejectedMessage in
// fraud-service's KafkaFraudEventPublisher.kt). Each defined independently
// here (plan.md: no shared classes between services), even though the
// rejected shape happens to match PaymentFailedPayload field-for-field,
// that is a coincidence of the current payloads, not a coupling.
private data class PaymentSettledPayload(val paymentId: String)
private data class PaymentFailedPayload(val paymentId: String, val reason: String)
private data class PaymentRiskRejectedPayload(val paymentId: String, val reason: String)

// INBOUND ADAPTER: closes the saga loop (plan.md section 3b, steps 5-6).
// Consumes as a plain String and parses manually rather than using Spring
// Kafka's typed JsonDeserializer, because this listener has to handle TWO
// different message shapes on two different topics, one default type
// wouldn't cover both.
@Component
class PaymentResultListener(
	private val paymentUseCase: PaymentUseCase,
	private val objectMapper: ObjectMapper,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@KafkaListener(topics = ["payment.settled"], groupId = "payment-service")
	fun onPaymentSettled(payload: String) {
		val message = objectMapper.readValue(payload, PaymentSettledPayload::class.java)
		log.info("[payment-service] <-- Kafka payment.settled consumed: paymentId={}", message.paymentId)
		paymentUseCase.recordSettled(message.paymentId)
	}

	@KafkaListener(topics = ["payment.failed"], groupId = "payment-service")
	fun onPaymentFailed(payload: String) {
		val message = objectMapper.readValue(payload, PaymentFailedPayload::class.java)
		log.info("[payment-service] <-- Kafka payment.failed consumed: paymentId={} reason={}", message.paymentId, message.reason)
		paymentUseCase.recordFailed(message.paymentId, message.reason)
	}

	// Phase 2: a payment can now fail for a second, earlier reason, Fraud
	// Service rejecting it before it ever reaches Wallet Service. Reuses the
	// same recordFailed() as an insufficient-balance failure: from
	// PaymentRequest's state machine's point of view (domain/PaymentRequest.kt)
	// it is the same transition, INITIATED -> FAILED with a reason, only the
	// reason and which service decided it differ.
	@KafkaListener(topics = ["payment.risk-rejected"], groupId = "payment-service")
	fun onPaymentRiskRejected(payload: String) {
		val message = objectMapper.readValue(payload, PaymentRiskRejectedPayload::class.java)
		log.info("[payment-service] <-- Kafka payment.risk-rejected consumed: paymentId={} reason={}", message.paymentId, message.reason)
		paymentUseCase.recordFailed(message.paymentId, message.reason)
	}
}
