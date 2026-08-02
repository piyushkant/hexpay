package io.github.kantpiyush.hexpay.walletservice.adapter.inbound.messaging

import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.TransferFundsUseCase
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

// Phase 2 changes WHO triggers a transfer: Wallet Service used to consume
// payment.initiated directly (phase 1). Now Fraud Service sits between
// Payment Service and Wallet Service in the saga (plan.md's Phase 2
// description: "inserted into the saga as a risk-check step between
// INITIATED and the wallet transfer"), so this listens to
// payment.risk-approved instead, published only once Fraud Service has
// cleared the payment. A rejected payment never reaches this listener at
// all, Fraud Service publishes payment.risk-rejected straight back to
// Payment Service instead (see fraud-service's KafkaFraudEventPublisher and
// payment-service's PaymentRiskRejectedListener).
data class PaymentRiskApprovedMessage(
	val paymentId: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
)

@Component
class PaymentRiskApprovedListener(
	private val transferFundsUseCase: TransferFundsUseCase,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@KafkaListener(topics = ["payment.risk-approved"], groupId = "wallet-service")
	fun onPaymentRiskApproved(message: PaymentRiskApprovedMessage) {
		log.info("[wallet-service] <-- Kafka payment.risk-approved consumed: {}", message)
		val outcome = transferFundsUseCase.transfer(
			paymentId = message.paymentId,
			fromWalletId = message.fromWalletId,
			toWalletId = message.toWalletId,
			amount = message.amount,
		)
		log.info("[wallet-service] payment.risk-approved handling complete, outcome={}", outcome)
	}
}
