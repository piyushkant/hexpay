package io.github.kantpiyush.hexpay.walletservice.domain

import java.time.Instant
import java.util.UUID

enum class LedgerDirection { DEBIT, CREDIT }

// One row of a double-entry bookkeeping record. Every transfer produces
// exactly two of these: a DEBIT on the source wallet and a CREDIT on the
// destination wallet, both tied to the same paymentId so the transfer can be
// reconstructed and audited later.
class LedgerEntry(
	val id: String = UUID.randomUUID().toString(),
	val walletId: String,
	val paymentId: String,
	val direction: LedgerDirection,
	val amount: Long,
	val createdAt: Instant = Instant.now(),
)
