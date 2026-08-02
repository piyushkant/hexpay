package io.github.kantpiyush.hexpay.walletservice.application.service

import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.TransferFundsUseCase
import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.TransferOutcome
import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.WalletManagementUseCase
import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.PaymentEventPublisher
import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.ProcessedPaymentGuard
import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.WalletRepository
import io.github.kantpiyush.hexpay.walletservice.domain.InsufficientBalanceException
import io.github.kantpiyush.hexpay.walletservice.domain.Wallet
import io.github.kantpiyush.hexpay.walletservice.domain.WalletTransfer
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

// APPLICATION SERVICE: implements both inbound ports, orchestrates domain +
// outbound ports. Thin by design, the transfer RULE (sufficient balance)
// lives in WalletTransfer/Wallet; this class only sequences the steps and
// talks to ports.
@Service
class WalletService(
	private val repository: WalletRepository,
	private val processedPaymentGuard: ProcessedPaymentGuard,
	private val eventPublisher: PaymentEventPublisher,
) : TransferFundsUseCase, WalletManagementUseCase {

	private val log = LoggerFactory.getLogger(javaClass)

	override fun openWallet(ownerUserId: String, openingBalance: Long): Wallet {
		val wallet = Wallet(id = UUID.randomUUID().toString(), ownerUserId = ownerUserId, balance = openingBalance)
		return repository.save(wallet)
	}

	override fun getWallet(walletId: String): Wallet? = repository.findById(walletId)

	// The idempotency claim and the transfer commit together in ONE local
	// transaction (plan.md section 3d: event-consumer idempotency). If the
	// transfer throws (insufficient balance, optimistic lock conflict), the
	// WHOLE transaction rolls back, including the claim, so a genuinely
	// failed attempt can be retried instead of being permanently blocked by
	// its own idempotency marker.
	@Transactional
	override fun transfer(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long): TransferOutcome {
		if (!processedPaymentGuard.tryClaim(paymentId)) {
			log.info("Payment {} already processed, skipping (idempotent redelivery).", paymentId)
			return TransferOutcome.AlreadyProcessed(paymentId)
		}

		val from = repository.findById(fromWalletId)
			?: return failed(paymentId, "Source wallet $fromWalletId not found")
		val to = repository.findById(toWalletId)
			?: return failed(paymentId, "Destination wallet $toWalletId not found")

		return try {
			val entries = WalletTransfer.execute(from, to, amount, paymentId)
			repository.saveTransfer(from, to, entries)
			eventPublisher.publishSettled(paymentId)
			TransferOutcome.Settled(paymentId)
		} catch (e: InsufficientBalanceException) {
			failed(paymentId, e.message ?: "Insufficient balance")
		}
	}

	private fun failed(paymentId: String, reason: String): TransferOutcome.Failed {
		eventPublisher.publishFailed(paymentId, reason)
		return TransferOutcome.Failed(paymentId, reason)
	}
}
