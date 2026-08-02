package io.github.kantpiyush.hexpay.paymentservice.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class PaymentRequestTest {

	private fun newPayment() = PaymentRequest(
		idempotencyKey = "key-1",
		fromWalletId = "w1",
		toWalletId = "w2",
		amount = 100,
	)

	@Test
	fun `starts as INITIATED`() {
		assertEquals(PaymentStatus.INITIATED, newPayment().status)
	}

	@Test
	fun `markSettled moves from INITIATED to SETTLED`() {
		val payment = newPayment()
		payment.markSettled()
		assertEquals(PaymentStatus.SETTLED, payment.status)
	}

	@Test
	fun `markFailed moves from INITIATED to FAILED and records the reason`() {
		val payment = newPayment()
		payment.markFailed("insufficient balance")
		assertEquals(PaymentStatus.FAILED, payment.status)
		assertEquals("insufficient balance", payment.failureReason)
	}

	@Test
	fun `cannot settle a payment twice`() {
		val payment = newPayment()
		payment.markSettled()
		assertThrows(IllegalArgumentException::class.java) { payment.markSettled() }
	}

	@Test
	fun `cannot fail an already-settled payment`() {
		val payment = newPayment()
		payment.markSettled()
		assertThrows(IllegalArgumentException::class.java) { payment.markFailed("too late") }
	}
}
