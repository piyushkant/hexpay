package io.github.kantpiyush.hexpay.fraudservice.adapter.outbound.messaging

import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.FraudEventPublisher
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component

// payment.risk-approved is the NEW topic Wallet Service now listens to
// (phase 2 replaces its old payment.initiated subscription with this,
// see wallet-service's PaymentRiskApprovedListener.kt). payment.risk-rejected
// is consumed by Payment Service, same shape as its existing payment.failed
// handling, just a different cause.
data class PaymentRiskApprovedMessage(
	val paymentId: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
)
data class PaymentRiskRejectedMessage(val paymentId: String, val reason: String)

@Component
class KafkaFraudEventPublisher(
	private val kafkaTemplate: KafkaTemplate<String, Any>,
) : FraudEventPublisher {

	private val log = LoggerFactory.getLogger(javaClass)

	override fun publishApproved(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long) {
		log.info("[fraud-service] --> Kafka payment.risk-approved: paymentId={}", paymentId)
		kafkaTemplate.send(
			"payment.risk-approved", paymentId,
			PaymentRiskApprovedMessage(paymentId, fromWalletId, toWalletId, amount),
		)
	}

	override fun publishRejected(paymentId: String, reason: String) {
		log.info("[fraud-service] --> Kafka payment.risk-rejected: paymentId={} reason={}", paymentId, reason)
		kafkaTemplate.send("payment.risk-rejected", paymentId, PaymentRiskRejectedMessage(paymentId, reason))
	}
}
