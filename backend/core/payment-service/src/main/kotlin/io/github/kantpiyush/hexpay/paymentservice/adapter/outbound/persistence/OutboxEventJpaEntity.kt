package io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

// The outbox table itself (plan.md section 3c). `payloadJson` is the exact
// Kafka message body, pre-serialized at write time, so the relay never needs
// to know the domain, it just ships bytes.
@Entity
@Table(name = "outbox_event")
class OutboxEventJpaEntity(
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	var id: Long = 0,

	@Column(nullable = false)
	var aggregateId: String = "",

	@Column(nullable = false)
	var eventType: String = "",

	@Column(nullable = false, columnDefinition = "text")
	var payloadJson: String = "",

	@Column(nullable = false)
	var published: Boolean = false,

	@Column(nullable = false)
	var createdAt: Instant = Instant.now(),
)
