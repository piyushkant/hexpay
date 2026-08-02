package io.github.kantpiyush.hexpay.fraudservice.application.port.outbound

// OUTBOUND PORT: the saga continues here. approved -> Wallet Service
// performs the transfer; rejected -> Payment Service marks the payment
// FAILED with the reason, the same shape as an insufficient-balance
// failure, just from a different cause and a different service.
interface FraudEventPublisher {
	fun publishApproved(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long)
	fun publishRejected(paymentId: String, reason: String)
}
