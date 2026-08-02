package io.github.kantpiyush.hexpay.fraudservice.adapter.inbound.messaging

import io.github.kantpiyush.hexpay.fraudservice.application.port.inbound.FraudCheckUseCase
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

// This service's own view of the message, matching Payment Service's
// outbox payload field-for-field (plan.md: no shared classes between
// services). Phase 2 changes WHO consumes payment.initiated: Wallet
// Service used to (phase 1), now Fraud Service does instead, Wallet
// Service moved to consuming payment.risk-approved (see
// wallet-service's PaymentRiskApprovedListener.kt).
data class PaymentInitiatedMessage(
	val paymentId: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
)

@Component
class PaymentInitiatedListener(
	private val fraudCheckUseCase: FraudCheckUseCase,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@KafkaListener(topics = ["payment.initiated"], groupId = "fraud-service")
	fun onPaymentInitiated(message: PaymentInitiatedMessage) {
		log.info("[fraud-service] <-- Kafka payment.initiated consumed: {}", message)
		fraudCheckUseCase.evaluate(message.paymentId, message.fromWalletId, message.toWalletId, message.amount)
	}
}
