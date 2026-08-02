package io.github.kantpiyush.hexpay.fraudservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.fraudservice.domain.FraudDecision
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

// One row per check. This table is read TWO different ways (plan.md
// section 4's HTAP rationale): a transactional INSERT here, one per
// payment, and an analytical SUM aggregate in
// FraudCheckJpaRepository.recentSpendTotal, over the same table, same
// data, no separate pipeline.
@Entity
@Table(name = "fraud_check")
class FraudCheckJpaEntity(
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	var id: Long = 0,

	@Column(nullable = false)
	var paymentId: String = "",

	@Column(nullable = false)
	var fromWalletId: String = "",

	@Column(nullable = false)
	var amount: Long = 0,

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	var decision: FraudDecision = FraudDecision.APPROVED,

	var reason: String? = null,

	@Column(nullable = false)
	var checkedAt: Instant = Instant.now(),
)
