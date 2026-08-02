package io.github.kantpiyush.hexpay.walletservice.domain

// A DOMAIN SERVICE: business logic that doesn't belong to a single Wallet,
// because it spans two of them. A method can't naturally live on Wallet
// itself (which wallet's method would it be, the sender's or the
// receiver's?), so it lives here instead, as a pure function, still with no
// framework imports.
//
// This is also the atomic unit that plan.md section 3b calls out: debiting
// `from` and crediting `to` happen together in memory here, and the caller
// (the application service) persists both changes in ONE database
// transaction. No saga is needed for this step, both wallets live in the
// same service's consistency boundary.
object WalletTransfer {

	fun execute(from: Wallet, to: Wallet, amount: Long, paymentId: String): List<LedgerEntry> {
		from.debit(amount) // throws InsufficientBalanceException if short; nothing committed yet
		to.credit(amount)
		return listOf(
			LedgerEntry(walletId = from.id, paymentId = paymentId, direction = LedgerDirection.DEBIT, amount = amount),
			LedgerEntry(walletId = to.id, paymentId = paymentId, direction = LedgerDirection.CREDIT, amount = amount),
		)
	}
}
