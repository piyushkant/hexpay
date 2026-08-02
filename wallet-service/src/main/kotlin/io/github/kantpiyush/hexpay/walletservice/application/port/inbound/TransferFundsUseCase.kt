package io.github.kantpiyush.hexpay.walletservice.application.port.inbound

// INBOUND PORT: what Wallet Service offers. Note the inbound ADAPTER that
// calls this is a Kafka consumer (adapter/inbound/messaging), not a REST
// controller, the wallet transfer is triggered by a `payment.initiated`
// event from Payment Service, per the saga in plan.md section 3b. This is
// the same shape of port as stashbox's use case interfaces; only the
// adapter calling it is different.
interface TransferFundsUseCase {
	fun transfer(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long): TransferOutcome
}

sealed interface TransferOutcome {
	data class Settled(val paymentId: String) : TransferOutcome
	data class Failed(val paymentId: String, val reason: String) : TransferOutcome
	// The event for this paymentId was already processed (idempotent retry).
	// Same shape as the original outcome, but represents a no-op skip.
	data class AlreadyProcessed(val paymentId: String) : TransferOutcome
}
