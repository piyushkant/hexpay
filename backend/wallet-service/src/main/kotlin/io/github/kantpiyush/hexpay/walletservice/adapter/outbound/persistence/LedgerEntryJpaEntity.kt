package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.walletservice.domain.LedgerDirection
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "ledger_entry")
class LedgerEntryJpaEntity(
	@Id
	var id: String = "",

	@Column(nullable = false)
	var walletId: String = "",

	@Column(nullable = false)
	var paymentId: String = "",

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	var direction: LedgerDirection = LedgerDirection.DEBIT,

	@Column(nullable = false)
	var amount: Long = 0,

	@Column(nullable = false)
	var createdAt: Instant = Instant.now(),
)
