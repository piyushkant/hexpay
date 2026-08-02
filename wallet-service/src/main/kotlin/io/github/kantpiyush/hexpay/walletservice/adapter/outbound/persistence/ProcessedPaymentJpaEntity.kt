package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.persistence

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

// The idempotency marker table (plan.md section 3d, event-consumer
// idempotency). paymentId is the @Id, so a unique-constraint violation, not
// a racy "check then insert", is what makes a concurrent double-claim of the
// same paymentId impossible: two threads inserting the same id, only one
// wins at the database level.
@Entity
@Table(name = "processed_payment")
class ProcessedPaymentJpaEntity(
	@Id
	var paymentId: String = "",

	var processedAt: Instant = Instant.now(),
)
