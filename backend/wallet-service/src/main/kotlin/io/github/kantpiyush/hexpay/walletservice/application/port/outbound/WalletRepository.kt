package io.github.kantpiyush.hexpay.walletservice.application.port.outbound

import io.github.kantpiyush.hexpay.walletservice.domain.LedgerEntry
import io.github.kantpiyush.hexpay.walletservice.domain.Wallet

// OUTBOUND PORT: what Wallet Service needs from persistence, speaking only in
// domain objects. The JPA adapter implements this and hides the fact that
// optimistic locking (a @Version column) is happening underneath.
interface WalletRepository {
	fun findById(id: String): Wallet?
	fun findAll(): List<Wallet>
	fun save(wallet: Wallet): Wallet

	// Persists both wallets and both ledger entries as ONE atomic unit. The
	// adapter implements this as a single database transaction; that's the
	// "local ACID transaction" plan.md section 3b refers to for a transfer.
	fun saveTransfer(from: Wallet, to: Wallet, entries: List<LedgerEntry>)
}
