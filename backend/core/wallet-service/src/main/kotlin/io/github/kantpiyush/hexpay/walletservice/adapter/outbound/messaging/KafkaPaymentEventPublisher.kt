package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.messaging

import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.PaymentEventPublisher
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component

data class PaymentSettledMessage(val paymentId: String)
data class PaymentFailedMessage(val paymentId: String, val reason: String)

// OUTBOUND ADAPTER: implements PaymentEventPublisher over Kafka. The key
// argument to `send(topic, key, value)` is the paymentId, this is what
// plan.md section 11 means by "Kafka partitioned by entity ID": Kafka routes
// messages with the same key to the same partition, so every event for one
// payment (and, by construction here, one wallet pair) is processed in order
// by a single consumer, while different payments spread across partitions
// and are processed in parallel.
@Component
class KafkaPaymentEventPublisher(
	private val kafkaTemplate: KafkaTemplate<String, Any>,
) : PaymentEventPublisher {

	private val log = LoggerFactory.getLogger(javaClass)

	override fun publishSettled(paymentId: String) {
		log.info("[wallet-service] --> Kafka payment.settled: paymentId={}", paymentId)
		kafkaTemplate.send("payment.settled", paymentId, PaymentSettledMessage(paymentId))
	}

	override fun publishFailed(paymentId: String, reason: String) {
		log.info("[wallet-service] --> Kafka payment.failed: paymentId={} reason={}", paymentId, reason)
		kafkaTemplate.send("payment.failed", paymentId, PaymentFailedMessage(paymentId, reason))
	}
}
