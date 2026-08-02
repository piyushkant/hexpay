package io.github.kantpiyush.hexpay.paymentservice.application.service

import io.github.kantpiyush.hexpay.paymentservice.application.port.outbound.OutboxWriter
import io.github.kantpiyush.hexpay.paymentservice.application.port.outbound.PaymentRequestRepository
import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest
import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class PaymentServiceTest {

	private val repository: PaymentRequestRepository = mock()
	private val outboxWriter: OutboxWriter = mock()
	private val service = PaymentService(repository, outboxWriter)

	@Test
	fun `initiate saves a new payment and writes an outbox row in the same call`() {
		whenever(repository.findByIdempotencyKey("key-1")).thenReturn(null)
		whenever(repository.save(any())).thenAnswer { it.arguments[0] as PaymentRequest }

		val result = service.initiate("key-1", "w1", "w2", 300)

		assertEquals(PaymentStatus.INITIATED, result.status)
		verify(repository).save(any())
		verify(outboxWriter).writePaymentInitiated(result.id, "w1", "w2", 300)
	}

	@Test
	fun `initiate is idempotent, a repeated key returns the existing payment and does no new work`() {
		val existing = PaymentRequest(idempotencyKey = "key-1", fromWalletId = "w1", toWalletId = "w2", amount = 300)
		whenever(repository.findByIdempotencyKey("key-1")).thenReturn(existing)

		val result = service.initiate("key-1", "w1", "w2", 300)

		assertEquals(existing.id, result.id)
		verify(repository, never()).save(any())
		verify(outboxWriter, never()).writePaymentInitiated(any(), any(), any(), any())
	}

	@Test
	fun `recordSettled marks a known payment settled`() {
		val payment = PaymentRequest(idempotencyKey = "key-1", fromWalletId = "w1", toWalletId = "w2", amount = 300)
		whenever(repository.findById(payment.id)).thenReturn(payment)
		whenever(repository.save(any())).thenAnswer { it.arguments[0] as PaymentRequest }

		service.recordSettled(payment.id)

		assertEquals(PaymentStatus.SETTLED, payment.status)
		verify(repository).save(payment)
	}

	@Test
	fun `recordFailed on an unknown paymentId is a safe no-op`() {
		whenever(repository.findById("nope")).thenReturn(null)

		service.recordFailed("nope", "does not matter")

		verify(repository, never()).save(any())
	}
}
