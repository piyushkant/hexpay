package io.github.kantpiyush.hexpay.bff.application.port.inbound

import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentView
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletView

// The one genuine aggregation this BFF does: a payment plus the wallets
// involved, combined into one response so the client doesn't have to make
// three separate calls itself. This is the real reason a BFF exists (section
// 2a: "aggregation, response shaping"), not just a thinner proxy.
data class PaymentDetailView(
	val payment: PaymentView,
	val fromWallet: WalletView?,
	val toWallet: WalletView?,
)

// INBOUND PORT: deliberately thin, mostly pass-through plus the one
// aggregation above. No business RULES live here, those stay in Wallet
// Service and Payment Service; this is orchestration only.
interface BffUseCase {
	fun listWallets(): List<WalletView>
	fun getWallet(id: String): WalletView?
	fun openWallet(ownerUserId: String, openingBalance: Long): WalletView

	fun listPayments(): List<PaymentView>
	fun getPaymentDetail(id: String): PaymentDetailView?
	fun initiatePayment(idempotencyKey: String, fromWalletId: String, toWalletId: String, amount: Long): PaymentView
}
