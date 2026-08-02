package io.github.kantpiyush.hexpay.bff.adapter.outbound.http

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.web.client.RestClient

// Proves the circuit breaker's read fallback for real, without a running
// Wallet Service: point the client at a closed port so every call fails,
// and assert reads degrade gracefully instead of throwing. Same technique
// as stashbox's AiSummaryAdapterTest.
class WalletServiceHttpClientTest {

	private val client = WalletServiceHttpClient(
		builder = RestClient.builder(),
		baseUrl = "http://127.0.0.1:65001", // nothing is listening: connection refused
	)

	@Test
	fun `listWallets degrades to an empty list when Wallet Service is unreachable`() {
		val result = client.listWallets()
		assertTrue(result.isEmpty())
	}

	@Test
	fun `getWallet degrades to null when Wallet Service is unreachable`() {
		val result = client.getWallet("any-id")
		assertNull(result)
	}
}
