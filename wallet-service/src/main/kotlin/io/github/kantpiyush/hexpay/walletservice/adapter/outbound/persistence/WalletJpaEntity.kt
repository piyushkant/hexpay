package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version

// The DATABASE shape. @Version is Hibernate's optimistic locking column: on
// every UPDATE, Hibernate adds "AND version = ?" to the WHERE clause and
// checks the row count. If another transaction already committed a change
// (bumping the version), zero rows match, and Hibernate throws
// ObjectOptimisticLockingFailureException, which WalletPersistenceAdapter
// translates into the port-level OptimisticLockConflictException. The
// DOMAIN Wallet class knows nothing about any of this; version is a
// persistence-only concept.
@Entity
@Table(name = "wallet")
class WalletJpaEntity(
	@Id
	var id: String = "",

	@Column(nullable = false)
	var ownerUserId: String = "",

	@Column(nullable = false)
	var balance: Long = 0,

	@Version
	var version: Long = 0,
)
