package io.github.kantpiyush.hexpay.walletservice.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

// Pure domain test: no Spring, no database, milliseconds. Same payoff as
// stashbox's StashItemTest, proving the transfer rule works in isolation.
class WalletTransferTest {

	@Test
	fun `transfer moves balance and produces a debit and a credit ledger entry`() {
		val from = Wallet(id = "w1", ownerUserId = "u1", balance = 1000)
		val to = Wallet(id = "w2", ownerUserId = "u2", balance = 500)

		val entries = WalletTransfer.execute(from, to, amount = 300, paymentId = "p1")

		assertEquals(700, from.balance)
		assertEquals(800, to.balance)
		assertEquals(2, entries.size)
		assertEquals(LedgerDirection.DEBIT, entries[0].direction)
		assertEquals(300, entries[0].amount)
		assertEquals(LedgerDirection.CREDIT, entries[1].direction)
		assertEquals(300, entries[1].amount)
	}

	@Test
	fun `transfer throws and changes nothing when the source wallet is short`() {
		val from = Wallet(id = "w1", ownerUserId = "u1", balance = 100)
		val to = Wallet(id = "w2", ownerUserId = "u2", balance = 500)

		assertThrows(InsufficientBalanceException::class.java) {
			WalletTransfer.execute(from, to, amount = 300, paymentId = "p1")
		}

		// Nothing partially applied: from was never credited before the debit
		// check ran, so both balances are untouched.
		assertEquals(100, from.balance)
		assertEquals(500, to.balance)
	}
}
