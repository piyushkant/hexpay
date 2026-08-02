package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.walletservice.domain.Wallet

// Maps domain <-> JPA entity. The domain Wallet has no version field (see
// WalletJpaEntity's comment); the mapper is the seam where that persistence
// detail is added back in on the way to the database and dropped on the way
// out.
fun Wallet.toJpaEntity(existingVersion: Long): WalletJpaEntity = WalletJpaEntity(
	id = id,
	ownerUserId = ownerUserId,
	balance = balance,
	version = existingVersion,
)

fun WalletJpaEntity.toDomain(): Wallet = Wallet(
	id = id,
	ownerUserId = ownerUserId,
	balance = balance,
)
