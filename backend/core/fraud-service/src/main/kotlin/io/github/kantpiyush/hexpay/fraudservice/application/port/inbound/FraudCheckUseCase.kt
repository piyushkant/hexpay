package io.github.kantpiyush.hexpay.fraudservice.application.port.inbound

import io.github.kantpiyush.hexpay.fraudservice.domain.FraudCheck

interface FraudCheckUseCase {
	// toWalletId is not used in the DECISION itself, it plays no part in
	// FraudRules, but it has to be threaded through so the approved event
	// carries everything Wallet Service's transfer needs. Fraud Service does
	// not own a domain concept of "the destination", it is just forwarding
	// data it was handed.
	fun evaluate(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long): FraudCheck
}
