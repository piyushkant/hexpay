package io.github.kantpiyush.hexpay.fraudservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.SpendHistoryRepository
import io.github.kantpiyush.hexpay.fraudservice.domain.FraudCheck
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.temporal.ChronoUnit

@Component
class SpendHistoryPersistenceAdapter(
	private val jpa: FraudCheckJpaRepository,
	@Value("\${hexpay.fraud.spend-window-minutes:5}") private val spendWindowMinutes: Long,
) : SpendHistoryRepository {

	override fun record(check: FraudCheck) {
		jpa.save(
			FraudCheckJpaEntity(
				paymentId = check.paymentId,
				fromWalletId = check.fromWalletId,
				amount = check.amount,
				decision = check.decision,
				reason = check.reason,
				checkedAt = check.checkedAt,
			),
		)
	}

	override fun recentSpendTotal(fromWalletId: String): Long {
		val since = Instant.now().minus(spendWindowMinutes, ChronoUnit.MINUTES)
		return jpa.sumApprovedAmountSince(fromWalletId, since)
	}
}
