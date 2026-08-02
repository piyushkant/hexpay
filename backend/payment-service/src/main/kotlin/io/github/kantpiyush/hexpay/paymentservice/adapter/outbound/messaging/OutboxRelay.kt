package io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence.OutboxEventJpaEntity
import io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence.OutboxEventJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

// The OTHER HALF of the outbox pattern (see OutboxPersistenceAdapter for the
// write side). This is an independent process, not called by any use case:
// it wakes up on a timer, claims a batch of unpublished rows (SKIP LOCKED,
// see JpaRepositories.kt), publishes each to Kafka, then marks them
// published. If it fails midway between publish and mark, a row can be
// published TWICE on the next poll, at-least-once delivery, not
// exactly-once. That is fine here specifically because Wallet Service's
// consumer is already idempotent (plan.md section 3d): a duplicate
// payment.initiated is a safe, cheap no-op on that side, not a double
// transfer.
@Component
class OutboxRelay(
	private val outboxJpa: OutboxEventJpaRepository,
	private val kafkaTemplate: KafkaTemplate<String, Any>,
	private val objectMapper: ObjectMapper,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@Transactional
	@Scheduled(fixedDelayString = "\${hexpay.outbox.poll-interval-ms:300}")
	fun relayUnpublishedEvents() {
		val batch = outboxJpa.claimUnpublishedBatch(20)
		if (batch.isEmpty()) return

		log.info("[payment-service] outbox relay: publishing {} event(s)", batch.size)
		for (event in batch) {
			publish(event)
			event.published = true
			outboxJpa.save(event)
			log.info(
				"[payment-service] outbox relay: published {} for aggregateId={} (outbox id={})",
				event.eventType, event.aggregateId, event.id,
			)
		}
	}

	private fun publish(event: OutboxEventJpaEntity) {
		// The stored payloadJson is already a JSON object as text. Parse it
		// back into a Map rather than sending the raw String through
		// kafkaTemplate: the configured JsonSerializer would otherwise
		// re-serialize a String as a JSON-escaped quoted string ("{...}"),
		// double-encoding it. Parsing to a Map first means the serializer
		// writes a plain JSON object, byte-for-byte what
		// PaymentInitiatedPayload would have produced directly.
		val payload: Map<*, *> = objectMapper.readValue(event.payloadJson, Map::class.java)
		// The topic name IS the event type by convention here (payment.initiated,
		// etc.); the key is the aggregate id (paymentId), which is what gives
		// per-payment ordering across Kafka partitions (plan.md section 11).
		kafkaTemplate.send(event.eventType, event.aggregateId, payload)
	}
}
