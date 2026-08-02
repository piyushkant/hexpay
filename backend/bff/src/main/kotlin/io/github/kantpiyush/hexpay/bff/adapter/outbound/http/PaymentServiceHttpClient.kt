package io.github.kantpiyush.hexpay.bff.adapter.outbound.http

import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentView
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

@Component
class PaymentServiceHttpClient(
	builder: RestClient.Builder,
	@Value("\${hexpay.payment-service.base-url}") baseUrl: String,
) : PaymentServiceClient {

	private val restClient = builder
		.baseUrl(baseUrl)
		.requestFactory(
			SimpleClientHttpRequestFactory().apply {
				setConnectTimeout(Duration.ofSeconds(2))
				setReadTimeout(Duration.ofSeconds(5))
			},
		)
		.build()

	override fun listPayments(): List<PaymentView> =
		restClient.get().uri("/payments").retrieve()
			.body(Array<PaymentWireResponse>::class.java)
			?.map { it.toView() } ?: emptyList()

	override fun getPayment(id: String): PaymentView? =
		try {
			restClient.get().uri("/payments/{id}", id).retrieve()
				.body(PaymentWireResponse::class.java)?.toView()
		} catch (e: HttpClientErrorException.NotFound) {
			null
		}

	override fun initiatePayment(idempotencyKey: String, fromWalletId: String, toWalletId: String, amount: Long): PaymentView =
		restClient.post().uri("/payments")
			.contentType(MediaType.APPLICATION_JSON)
			.body(InitiatePaymentWireRequest(idempotencyKey, fromWalletId, toWalletId, amount))
			.retrieve()
			.body(PaymentWireResponse::class.java)!!.toView()
}

private fun PaymentWireResponse.toView() = PaymentView(id, fromWalletId, toWalletId, amount, status, failureReason, createdAt)
