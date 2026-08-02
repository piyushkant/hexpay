package io.github.kantpiyush.hexpay.walletservice.application.service

import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.TransferOutcome
import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.PaymentEventPublisher
import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.ProcessedPaymentGuard
import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.WalletRepository
import io.github.kantpiyush.hexpay.walletservice.domain.Wallet
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

// Unit test for the orchestration. All outbound ports are mocked, no
// database, no Kafka, no Spring context, this only proves WalletService
// sequences the steps correctly.
class WalletServiceTest {

	private val repository: WalletRepository = mock()
	private val guard: ProcessedPaymentGuard = mock()
	private val publisher: PaymentEventPublisher = mock()
	private val service = WalletService(repository, guard, publisher)

	@Test
	fun `settles a transfer when both wallets exist and balance is sufficient`() {
		whenever(guard.tryClaim("p1")).thenReturn(true)
		whenever(repository.findById("from")).thenReturn(Wallet("from", "u1", 1000))
		whenever(repository.findById("to")).thenReturn(Wallet("to", "u2", 200))

		val outcome = service.transfer("p1", "from", "to", 300)

		assertEquals(TransferOutcome.Settled("p1"), outcome)
		verify(publisher).publishSettled("p1")
		verify(publisher, never()).publishFailed(any(), any())
		verify(repository).saveTransfer(any(), any(), any())
	}

	@Test
	fun `fails without touching the repository when already processed`() {
		whenever(guard.tryClaim("p1")).thenReturn(false)

		val outcome = service.transfer("p1", "from", "to", 300)

		assertEquals(TransferOutcome.AlreadyProcessed("p1"), outcome)
		verify(repository, never()).findById(any())
		verify(publisher, never()).publishSettled(any())
	}

	@Test
	fun `publishes failed when the source wallet does not exist`() {
		whenever(guard.tryClaim("p1")).thenReturn(true)
		whenever(repository.findById("from")).thenReturn(null)

		val outcome = service.transfer("p1", "from", "to", 300)

		assertTrue(outcome is TransferOutcome.Failed)
		verify(publisher).publishFailed(eq("p1"), any())
	}

	@Test
	fun `publishes failed when the balance is insufficient, without saving`() {
		whenever(guard.tryClaim("p1")).thenReturn(true)
		whenever(repository.findById("from")).thenReturn(Wallet("from", "u1", 100))
		whenever(repository.findById("to")).thenReturn(Wallet("to", "u2", 200))

		val outcome = service.transfer("p1", "from", "to", 300)

		assertTrue(outcome is TransferOutcome.Failed)
		verify(repository, never()).saveTransfer(any(), any(), any())
		verify(publisher).publishFailed(eq("p1"), any())
	}

	@Test
	fun `listWallets returns everything the repository has`() {
		val wallets = listOf(Wallet("w1", "u1", 100), Wallet("w2", "u2", 200))
		whenever(repository.findAll()).thenReturn(wallets)

		assertEquals(wallets, service.listWallets())
	}
}
