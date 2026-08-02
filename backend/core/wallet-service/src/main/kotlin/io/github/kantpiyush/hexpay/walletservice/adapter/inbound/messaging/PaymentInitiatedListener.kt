package io.github.kantpiyush.hexpay.walletservice.adapter.inbound.messaging

import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.TransferFundsUseCase
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

// The message shape THIS SERVICE expects on payment.initiated. Deliberately
// a small, private DTO owned by this adapter, not a shared class imported
// from payment-service, each side of the topic owns its own view of the
// contract, per plan.md's "database-per-service, contract-only coupling"
// rule extended to event contracts.
data class PaymentInitiatedMessage(
	val paymentId: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
)

// INBOUND ADAPTER (driving side): this is the equivalent of a REST controller
// for Wallet Service's transfer use case, except the caller is Kafka instead
// of an HTTP client. It calls the inbound port and does nothing else, no
// business logic here.
@Component
class PaymentInitiatedListener(
	private val transferFundsUseCase: TransferFundsUseCase,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@KafkaListener(topics = ["payment.initiated"], groupId = "wallet-service")
	fun onPaymentInitiated(message: PaymentInitiatedMessage) {
		log.info("[wallet-service] <-- Kafka payment.initiated consumed: {}", message)
		val outcome = transferFundsUseCase.transfer(
			paymentId = message.paymentId,
			fromWalletId = message.fromWalletId,
			toWalletId = message.toWalletId,
			amount = message.amount,
		)
		log.info("[wallet-service] payment.initiated handling complete, outcome={}", outcome)
	}
}
