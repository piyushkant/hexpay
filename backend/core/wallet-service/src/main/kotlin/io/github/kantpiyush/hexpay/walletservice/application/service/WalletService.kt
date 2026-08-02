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
		log.info("[wallet-service] openWallet: owner={} openingBalance={}", ownerUserId, openingBalance)
		val wallet = Wallet(id = UUID.randomUUID().toString(), ownerUserId = ownerUserId, balance = openingBalance)
		val saved = repository.save(wallet)
		log.info("[wallet-service] openWallet: created wallet id={}", saved.id)
		return saved
	}

	override fun getWallet(walletId: String): Wallet? {
		log.info("[wallet-service] getWallet: id={}", walletId)
		return repository.findById(walletId)
	}

	override fun listWallets(): List<Wallet> {
		log.info("[wallet-service] listWallets")
		return repository.findAll()
	}

	// The idempotency claim and the transfer commit together in ONE local
	// transaction (plan.md section 3d: event-consumer idempotency). If the
	// transfer throws (insufficient balance, optimistic lock conflict), the
	// WHOLE transaction rolls back, including the claim, so a genuinely
	// failed attempt can be retried instead of being permanently blocked by
	// its own idempotency marker.
	@Transactional
	override fun transfer(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long): TransferOutcome {
		log.info(
			"[wallet-service] STEP 1/5 transfer received: paymentId={} from={} to={} amount={}",
			paymentId, fromWalletId, toWalletId, amount,
		)

		if (!processedPaymentGuard.tryClaim(paymentId)) {
			log.info("[wallet-service] STEP 2/5 idempotency: paymentId={} already processed, skipping.", paymentId)
			return TransferOutcome.AlreadyProcessed(paymentId)
		}
		log.info("[wallet-service] STEP 2/5 idempotency: paymentId={} claimed, first time seen.", paymentId)

		val from = repository.findById(fromWalletId)
			?: return failed(paymentId, "Source wallet $fromWalletId not found")
		val to = repository.findById(toWalletId)
			?: return failed(paymentId, "Destination wallet $toWalletId not found")
		log.info(
			"[wallet-service] STEP 3/5 loaded wallets: from(balance={}) to(balance={})",
			from.balance, to.balance,
		)

		return try {
			val entries = WalletTransfer.execute(from, to, amount, paymentId)
			log.info(
				"[wallet-service] STEP 4/5 domain rule applied: from(newBalance={}) to(newBalance={})",
				from.balance, to.balance,
			)
			repository.saveTransfer(from, to, entries)
			log.info("[wallet-service] STEP 5/5 saved atomically (wallets + {} ledger entries).", entries.size)
			eventPublisher.publishSettled(paymentId)
			log.info("[wallet-service] published payment.settled for paymentId={}", paymentId)
			TransferOutcome.Settled(paymentId)
		} catch (e: InsufficientBalanceException) {
			failed(paymentId, e.message ?: "Insufficient balance")
		}
	}

	private fun failed(paymentId: String, reason: String): TransferOutcome.Failed {
		log.warn("[wallet-service] transfer FAILED: paymentId={} reason={}", paymentId, reason)
		eventPublisher.publishFailed(paymentId, reason)
		log.info("[wallet-service] published payment.failed for paymentId={}", paymentId)
		return TransferOutcome.Failed(paymentId, reason)
	}
}
