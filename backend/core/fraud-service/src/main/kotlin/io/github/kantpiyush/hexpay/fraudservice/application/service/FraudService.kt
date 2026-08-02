package io.github.kantpiyush.hexpay.fraudservice.application.service

import io.github.kantpiyush.hexpay.fraudservice.application.port.inbound.FraudCheckUseCase
import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.FraudEventPublisher
import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.SpendHistoryRepository
import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.VelocityTracker
import io.github.kantpiyush.hexpay.fraudservice.domain.FraudCheck
import io.github.kantpiyush.hexpay.fraudservice.domain.FraudDecision
import io.github.kantpiyush.hexpay.fraudservice.domain.FraudRules
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

// APPLICATION SERVICE: gathers the facts (Redis velocity count, TiDB spend
// total), hands them to the pure domain rule for the actual decision,
// records the outcome, and publishes the result. Thin by design, same
// shape as the other services: it orchestrates, FraudRules decides.
@Service
class FraudService(
	private val velocityTracker: VelocityTracker,
	private val spendHistoryRepository: SpendHistoryRepository,
	private val eventPublisher: FraudEventPublisher,
) : FraudCheckUseCase {

	private val log = LoggerFactory.getLogger(javaClass)

	override fun evaluate(paymentId: String, fromWalletId: String, toWalletId: String, amount: Long): FraudCheck {
		log.info("[fraud-service] STEP 1/4 evaluating: paymentId={} from={} amount={}", paymentId, fromWalletId, amount)

		val recentPaymentCount = velocityTracker.recordAndCount(fromWalletId)
		val recentSpendTotal = spendHistoryRepository.recentSpendTotal(fromWalletId)
		log.info(
			"[fraud-service] STEP 2/4 facts gathered: recentPaymentCount={} (Redis) recentSpendTotal={} (TiDB)",
			recentPaymentCount, recentSpendTotal,
		)

		val check = FraudRules.evaluate(paymentId, fromWalletId, amount, recentPaymentCount, recentSpendTotal)
		log.info("[fraud-service] STEP 3/4 decision: {} {}", check.decision, check.reason ?: "")

		spendHistoryRepository.record(check)
		log.info("[fraud-service] STEP 4/4 recorded to TiDB")

		when (check.decision) {
			FraudDecision.APPROVED -> eventPublisher.publishApproved(paymentId, fromWalletId, toWalletId, amount)
			FraudDecision.REJECTED -> eventPublisher.publishRejected(paymentId, check.reason!!)
		}

		return check
	}
}
