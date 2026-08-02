package io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant

// idempotencyKey has a UNIQUE constraint, this is the CLIENT-FACING
// idempotency mechanism (plan.md section 3d/11): a concurrent or retried
// request with the same key cannot create two rows, the database rejects the
// second insert, not a racy "check then insert" in application code.
@Entity
@Table(name = "payment_request", uniqueConstraints = [UniqueConstraint(columnNames = ["idempotencyKey"])])
class PaymentRequestJpaEntity(
	@Id
	var id: String = "",

	@Column(nullable = false)
	var idempotencyKey: String = "",

	@Column(nullable = false)
	var fromWalletId: String = "",

	@Column(nullable = false)
	var toWalletId: String = "",

	@Column(nullable = false)
	var amount: Long = 0,

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	var status: PaymentStatus = PaymentStatus.INITIATED,

	var failureReason: String? = null,

	@Column(nullable = false)
	var createdAt: Instant = Instant.now(),
)
