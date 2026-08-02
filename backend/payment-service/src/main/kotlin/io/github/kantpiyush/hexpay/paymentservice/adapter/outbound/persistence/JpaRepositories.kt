package io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface PaymentRequestJpaRepository : JpaRepository<PaymentRequestJpaEntity, String> {
	fun findByIdempotencyKey(idempotencyKey: String): PaymentRequestJpaEntity?
}

interface OutboxEventJpaRepository : JpaRepository<OutboxEventJpaEntity, Long> {

	// The "concurrency-safe outbox polling" mechanism from plan.md section 11:
	// FOR UPDATE SKIP LOCKED lets multiple relay instances (once Payment
	// Service runs more than one replica, phase 6) each grab a DIFFERENT
	// batch of unpublished rows, instead of blocking on each other or, worse,
	// both publishing the same row twice. A plain SELECT + application-level
	// "is it published" check has a race window this does not.
	@Query(
		value = "SELECT * FROM outbox_event WHERE published = false ORDER BY created_at LIMIT :batchSize FOR UPDATE SKIP LOCKED",
		nativeQuery = true,
	)
	fun claimUnpublishedBatch(@Param("batchSize") batchSize: Int): List<OutboxEventJpaEntity>
}
