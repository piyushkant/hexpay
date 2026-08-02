package io.github.kantpiyush.hexpay.fraudservice.application.service

import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.FraudEventPublisher
import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.SpendHistoryRepository
import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.VelocityTracker
import io.github.kantpiyush.hexpay.fraudservice.domain.FraudDecision
import io.github.kantpiyush.hexpay.fraudservice.domain.FraudRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

// Mocked ports, no Redis, no TiDB, no Kafka: proves the orchestration
// (gather facts, apply the rule, record, publish) sequences correctly.
class FraudServiceTest {

	private val velocityTracker: VelocityTracker = mock()
	private val spendHistoryRepository: SpendHistoryRepository = mock()
	private val eventPublisher: FraudEventPublisher = mock()
	private val service = FraudService(velocityTracker, spendHistoryRepository, eventPublisher)

	@Test
	fun `approves and publishes approved when within limits`() {
		whenever(velocityTracker.recordAndCount("w1")).thenReturn(1)
		whenever(spendHistoryRepository.recentSpendTotal("w1")).thenReturn(0)

		val check = service.evaluate("p1", "w1", "w2", 50)

		assertEquals(FraudDecision.APPROVED, check.decision)
		verify(spendHistoryRepository).record(check)
		verify(eventPublisher).publishApproved("p1", "w1", "w2", 50)
		verify(eventPublisher, never()).publishRejected(any(), any())
	}

	@Test
	fun `rejects and publishes rejected when the velocity limit is exceeded`() {
		whenever(velocityTracker.recordAndCount("w1")).thenReturn((FraudRules.VELOCITY_LIMIT + 1).toLong())
		whenever(spendHistoryRepository.recentSpendTotal("w1")).thenReturn(0)

		val check = service.evaluate("p1", "w1", "w2", 10)

		assertEquals(FraudDecision.REJECTED, check.decision)
		verify(spendHistoryRepository).record(check)
		verify(eventPublisher).publishRejected("p1", check.reason!!)
		verify(eventPublisher, never()).publishApproved(any(), any(), any(), any())
	}

	@Test
	fun `always records the check, approved or rejected`() {
		whenever(velocityTracker.recordAndCount("w1")).thenReturn(1)
		whenever(spendHistoryRepository.recentSpendTotal("w1")).thenReturn(0)

		service.evaluate("p1", "w1", "w2", 50)

		verify(spendHistoryRepository).record(any())
	}
}
