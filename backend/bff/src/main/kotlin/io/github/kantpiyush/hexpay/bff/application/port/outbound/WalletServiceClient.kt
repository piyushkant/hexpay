package io.github.kantpiyush.hexpay.bff.application.port.outbound

// OUTBOUND PORT: what the BFF needs from Wallet Service, in the BFF's OWN
// vocabulary (WalletView), not Wallet Service's wire shape. This is what
// section 2a's diagram means by "PaymentServiceClient / outbound port": the
// adapter implementing this is an HTTP client, not a database, that is the
// whole difference between a BFF's hexagon and a core service's.
data class WalletView(
	val id: String,
	val ownerUserId: String,
	val balance: Long,
)

interface WalletServiceClient {
	fun listWallets(): List<WalletView>
	fun getWallet(id: String): WalletView?
	fun openWallet(ownerUserId: String, openingBalance: Long): WalletView
}
