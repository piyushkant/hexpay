package io.github.kantpiyush.hexpay.bff.adapter.outbound.http

import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentView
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

private data class PaymentWireResponse(
	val id: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
	val status: String,
	val failureReason: String?,
	val createdAt: String,
)

private data class InitiatePaymentWireRequest(
	val idempotencyKey: String,
	val fromWalletId: String,
	val toWalletId: String,
	val amount: Long,
)

// Same circuit breaker reasoning as WalletServiceHttpClient: reads degrade
// gracefully (empty list / null), the write (initiatePayment) does not get
// a silent fallback, faking a successful payment initiation would be
// actively dangerous, not just unhelpful. It still runs through the same
// breaker, so a struggling Payment Service trips it and starts fast-failing
// instead of every caller waiting out the full timeout.
@Component
class PaymentServiceHttpClient(
	builder: RestClient.Builder,
	@Value("\${hexpay.payment-service.base-url}") baseUrl: String,
) : PaymentServiceClient {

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
		"paymentService",
		CircuitBreakerConfig.custom()
			.slidingWindowSize(10)
			.failureRateThreshold(50f)
			.waitDurationInOpenState(Duration.ofSeconds(10))
			.permittedNumberOfCallsInHalfOpenState(3)
			.build(),
	)

	override fun listPayments(): List<PaymentView> =
		try {
			CircuitBreaker.decorateSupplier(circuitBreaker) {
				restClient.get().uri("/payments").retrieve()
					.body(Array<PaymentWireResponse>::class.java)
					?.map { it.toView() } ?: emptyList()
			}.get()
		} catch (e: Exception) {
			log.warn("[bff] listPayments degraded (circuit={}): {}", circuitBreaker.state, e.message)
			emptyList()
		}

	override fun getPayment(id: String): PaymentView? =
		try {
			CircuitBreaker.decorateSupplier(circuitBreaker) {
				try {
					restClient.get().uri("/payments/{id}", id).retrieve()
						.body(PaymentWireResponse::class.java)?.toView()
				} catch (e: HttpClientErrorException.NotFound) {
					null
				}
			}.get()
		} catch (e: Exception) {
			log.warn("[bff] getPayment({}) degraded (circuit={}): {}", id, circuitBreaker.state, e.message)
			null
		}

	override fun initiatePayment(idempotencyKey: String, fromWalletId: String, toWalletId: String, amount: Long): PaymentView =
		CircuitBreaker.decorateSupplier(circuitBreaker) {
			restClient.post().uri("/payments")
				.contentType(MediaType.APPLICATION_JSON)
				.body(InitiatePaymentWireRequest(idempotencyKey, fromWalletId, toWalletId, amount))
				.retrieve()
				.body(PaymentWireResponse::class.java)!!.toView()
		}.get()
}

private fun PaymentWireResponse.toView() = PaymentView(id, fromWalletId, toWalletId, amount, status, failureReason, createdAt)
