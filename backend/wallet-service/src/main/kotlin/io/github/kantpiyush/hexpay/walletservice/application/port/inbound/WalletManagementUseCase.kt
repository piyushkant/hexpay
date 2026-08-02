package io.github.kantpiyush.hexpay.walletservice.application.port.inbound

import io.github.kantpiyush.hexpay.walletservice.domain.Wallet

// A second, separate inbound port: creating and reading wallets. This one IS
// called synchronously over REST (adapter/inbound/web), it's a simple
// management/query operation, not part of the saga. Kept as its own
// interface rather than merged into TransferFundsUseCase, because "manage a
// wallet" and "execute a transfer" are different responsibilities with
// different callers.
interface WalletManagementUseCase {
	fun openWallet(ownerUserId: String, openingBalance: Long): Wallet
	fun getWallet(walletId: String): Wallet?
	fun listWallets(): List<Wallet>
}
