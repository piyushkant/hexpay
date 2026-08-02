package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.ProcessedPaymentGuard
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component

@Component
class ProcessedPaymentPersistenceAdapter(
	private val jpa: ProcessedPaymentJpaRepository,
) : ProcessedPaymentGuard {

	override fun tryClaim(paymentId: String): Boolean {
		// The existsById check is only a fast path to skip an obvious repeat
		// without touching the write path. It is NOT what makes this correct
		// under concurrency, that job belongs entirely to the primary key
		// (paymentId) below: two callers racing to insert the same id, only
		// one wins, the database enforces it, not this check.
		if (jpa.existsById(paymentId)) return false

		return try {
			jpa.saveAndFlush(ProcessedPaymentJpaEntity(paymentId = paymentId))
			true
		} catch (e: DataIntegrityViolationException) {
			false
		}
	}
}
