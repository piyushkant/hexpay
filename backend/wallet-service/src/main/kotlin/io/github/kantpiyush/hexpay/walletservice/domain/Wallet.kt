package io.github.kantpiyush.hexpay.walletservice.domain

// PURE domain model. No Spring, no JPA. Note there is deliberately no
// "version" field here: optimistic locking is a PERSISTENCE concern (how do
// we detect two concurrent writers touched the same row?), not a business
// rule, so it lives only on the JPA entity in the persistence adapter, never
// on the domain. Money is stored in minor units (e.g. yen has no subunit, but
// keeping this as an integer avoids floating point entirely; a currency with
// cents would store cents the same way).
class Wallet(
	val id: String,
	val ownerUserId: String,
	balance: Long,
) {
	var balance: Long = balance
		private set

	fun debit(amount: Long) {
		require(amount > 0) { "Debit amount must be positive." }
		if (balance < amount) {
			throw InsufficientBalanceException(walletId = id, requested = amount, available = balance)
		}
		balance -= amount
	}

	fun credit(amount: Long) {
		require(amount > 0) { "Credit amount must be positive." }
		balance += amount
	}
}
