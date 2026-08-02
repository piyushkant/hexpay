package io.github.kantpiyush.hexpay.bff.application.service

import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentView
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletView
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

// No downstream services, no Spring context: WalletServiceClient and
// PaymentServiceClient are mocked, so this only proves BffService
// orchestrates correctly, the same discipline as the other two services'
// application-service tests.
class BffServiceTest {

	private val walletServiceClient: WalletServiceClient = mock()
	private val paymentServiceClient: PaymentServiceClient = mock()
	private val service = BffService(walletServiceClient, paymentServiceClient)

	@Test
	fun `getPaymentDetail combines a payment with both of its wallets`() {
		val payment = PaymentView("p1", "w1", "w2", 100, "SETTLED", null, "2026-01-01T00:00:00Z")
		whenever(paymentServiceClient.getPayment("p1")).thenReturn(payment)
		whenever(walletServiceClient.getWallet("w1")).thenReturn(WalletView("w1", "user1", 900))
		whenever(walletServiceClient.getWallet("w2")).thenReturn(WalletView("w2", "user2", 100))

		val detail = service.getPaymentDetail("p1")

		assertEquals(payment, detail?.payment)
		assertEquals("user1", detail?.fromWallet?.ownerUserId)
		assertEquals("user2", detail?.toWallet?.ownerUserId)
	}

	@Test
	fun `getPaymentDetail returns null and never calls Wallet Service when the payment does not exist`() {
		whenever(paymentServiceClient.getPayment("nope")).thenReturn(null)

		val detail = service.getPaymentDetail("nope")

		assertNull(detail)
		verify(walletServiceClient, never()).getWallet(any())
	}

	@Test
	fun `initiatePayment forwards the idempotency key as-is, no BFF-side check`() {
		val payment = PaymentView("p1", "w1", "w2", 100, "INITIATED", null, "2026-01-01T00:00:00Z")
		whenever(paymentServiceClient.initiatePayment("key-1", "w1", "w2", 100)).thenReturn(payment)

		val result = service.initiatePayment("key-1", "w1", "w2", 100)

		assertEquals(payment, result)
		verify(paymentServiceClient).initiatePayment("key-1", "w1", "w2", 100)
	}
}
