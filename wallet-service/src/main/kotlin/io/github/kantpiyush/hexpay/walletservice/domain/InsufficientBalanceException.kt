package io.github.kantpiyush.hexpay.walletservice.domain

// A domain exception, not an HTTP or Kafka concept. The application service
// catches this and turns it into a PaymentFailed event; the domain itself
// knows nothing about events or HTTP status codes.
class InsufficientBalanceException(
	val walletId: String,
	val requested: Long,
	val available: Long,
) : RuntimeException("Wallet $walletId has $available but $requested was requested.")
