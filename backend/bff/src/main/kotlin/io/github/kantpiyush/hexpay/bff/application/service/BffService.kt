package io.github.kantpiyush.hexpay.bff.application.service

import io.github.kantpiyush.hexpay.bff.application.port.inbound.BffUseCase
import io.github.kantpiyush.hexpay.bff.application.port.inbound.PaymentDetailView
import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentView
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.springframework.stereotype.Service

@Service
class BffService(
	private val walletServiceClient: WalletServiceClient,
	private val paymentServiceClient: PaymentServiceClient,
) : BffUseCase {

	override fun listWallets(): List<WalletView> = walletServiceClient.listWallets()

	override fun getWallet(id: String): WalletView? = walletServiceClient.getWallet(id)

	override fun openWallet(ownerUserId: String, openingBalance: Long): WalletView =
		walletServiceClient.openWallet(ownerUserId, openingBalance)

	// Deliberately NOT enriched with wallet details per item: doing that here
	// would mean N+1 downstream calls (one extra Wallet Service round trip
	// per payment in the list). That is exactly the trap a BFF has to avoid;
	// the aggregation below is scoped to ONE payment at a time for that
	// reason, see getPaymentDetail.
	override fun listPayments(): List<PaymentView> = paymentServiceClient.listPayments()

	override fun initiatePayment(idempotencyKey: String, fromWalletId: String, toWalletId: String, amount: Long): PaymentView =
		paymentServiceClient.initiatePayment(idempotencyKey, fromWalletId, toWalletId, amount)

	// The one real aggregation: one payment needs data from TWO different
	// downstream services (Payment Service for the payment itself, Wallet
	// Service for both wallets). Fetching the two wallets ONE AT A TIME would
	// mean the client waits for both round trips back to back; fetching them
	// CONCURRENTLY (plan.md section 11: "Concurrent fan-out in the BFF")
	// means the client waits only as long as the SLOWER of the two, not the
	// sum. runBlocking + async is the bridge into coroutines from a
	// synchronous Spring MVC controller method; a reactive (WebFlux) BFF
	// would express the same idea with Mono.zip instead.
	override fun getPaymentDetail(id: String): PaymentDetailView? {
		val payment = paymentServiceClient.getPayment(id) ?: return null

		val (fromWallet, toWallet) = runBlocking {
			val fromDeferred = async(Dispatchers.IO) { walletServiceClient.getWallet(payment.fromWalletId) }
			val toDeferred = async(Dispatchers.IO) { walletServiceClient.getWallet(payment.toWalletId) }
			fromDeferred.await() to toDeferred.await()
		}

		return PaymentDetailView(payment, fromWallet, toWallet)
	}
}
