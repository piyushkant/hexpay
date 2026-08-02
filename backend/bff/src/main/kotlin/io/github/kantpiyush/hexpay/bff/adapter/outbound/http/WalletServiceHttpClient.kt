package io.github.kantpiyush.hexpay.bff.adapter.outbound.http

import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletView
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import java.time.Duration

private data class WalletWireResponse(val id: String, val ownerUserId: String, val balance: Long)
private data class OpenWalletWireRequest(val ownerUserId: String, val openingBalance: Long)

// OUTBOUND ADAPTER: implements WalletServiceClient with a real HTTP call,
// wrapped in a circuit breaker. This is the first place in HexPay a service
// calls ANOTHER SERVICE over HTTP with real failure risk (stashbox's
// AiSummaryAdapter is the closest precedent, same library, same idea).
//
// Reads (listWallets, getWallet) degrade gracefully on an open circuit: an
// empty list or null, so one struggling downstream doesn't take the whole
// page down for the client. Writes (openWallet) do NOT get a silent
// fallback, faking a successful wallet creation would be actively wrong,
// so a failed or short-circuited write propagates as a real exception. Both
// still run through the SAME circuit breaker, so a string of failing writes
// trips it and starts fast-failing subsequent reads and writes alike,
// instead of every caller waiting out the full timeout individually.
@Component
class WalletServiceHttpClient(
	builder: RestClient.Builder,
	@Value("\${hexpay.wallet-service.base-url}") baseUrl: String,
) : WalletServiceClient {

	private val log = LoggerFactory.getLogger(javaClass)

	private val restClient = builder
		.baseUrl(baseUrl)
		.requestFactory(
			SimpleClientHttpRequestFactory().apply {
				setConnectTimeout(Duration.ofSeconds(2))
				setReadTimeout(Duration.ofSeconds(5))
			},
		)
		.build()

	private val circuitBreaker = CircuitBreaker.of(
		"walletService",
		CircuitBreakerConfig.custom()
			.slidingWindowSize(10)
			.failureRateThreshold(50f)
			.waitDurationInOpenState(Duration.ofSeconds(10))
			.permittedNumberOfCallsInHalfOpenState(3)
			.build(),
	)

	override fun listWallets(): List<WalletView> =
		try {
			CircuitBreaker.decorateSupplier(circuitBreaker) {
				restClient.get().uri("/wallets").retrieve()
					.body(Array<WalletWireResponse>::class.java)
					?.map { it.toView() } ?: emptyList()
			}.get()
		} catch (e: Exception) {
			log.warn("[bff] listWallets degraded (circuit={}): {}", circuitBreaker.state, e.message)
			emptyList()
		}

	override fun getWallet(id: String): WalletView? =
		try {
			CircuitBreaker.decorateSupplier(circuitBreaker) {
				// A genuine 404 means Wallet Service is healthy and correctly
				// answered "not found", that is not a circuit-breaker-relevant
				// failure, so it is handled INSIDE the decorated call, before the
				// breaker ever sees it, and does not count against the failure rate.
				try {
					restClient.get().uri("/wallets/{id}", id).retrieve()
						.body(WalletWireResponse::class.java)?.toView()
				} catch (e: HttpClientErrorException.NotFound) {
					null
				}
			}.get()
		} catch (e: Exception) {
			log.warn("[bff] getWallet({}) degraded (circuit={}): {}", id, circuitBreaker.state, e.message)
			null
		}

	override fun openWallet(ownerUserId: String, openingBalance: Long): WalletView =
		CircuitBreaker.decorateSupplier(circuitBreaker) {
			restClient.post().uri("/wallets")
				.contentType(MediaType.APPLICATION_JSON)
				.body(OpenWalletWireRequest(ownerUserId, openingBalance))
				.retrieve()
				.body(WalletWireResponse::class.java)!!.toView()
		}.get()
}

private fun WalletWireResponse.toView() = WalletView(id, ownerUserId, balance)
