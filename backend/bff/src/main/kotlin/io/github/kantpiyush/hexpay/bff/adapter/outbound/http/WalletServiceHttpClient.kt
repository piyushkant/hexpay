package io.github.kantpiyush.hexpay.bff.adapter.outbound.http

import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletServiceClient
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletView
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.time.Duration

// This service's own view of Wallet Service's wire shape (WalletResponse in
// WalletController.kt over there), a private DTO, not a shared class.
private data class WalletWireResponse(val id: String, val ownerUserId: String, val balance: Long)
private data class OpenWalletWireRequest(val ownerUserId: String, val openingBalance: Long)

// OUTBOUND ADAPTER: implements the WalletServiceClient port with a real HTTP
// call to Wallet Service. This is the adapter that makes the BFF's hexagon
// different from a core service's (section 2a): it plugs into ANOTHER
// SERVICE'S API, not a database this process owns.
@Component
class WalletServiceHttpClient(
	builder: RestClient.Builder,
	@Value("\${hexpay.wallet-service.base-url}") baseUrl: String,
) : WalletServiceClient {

	private val restClient = builder
		.baseUrl(baseUrl)
		.requestFactory(
			SimpleClientHttpRequestFactory().apply {
				setConnectTimeout(Duration.ofSeconds(2))
				setReadTimeout(Duration.ofSeconds(5))
			},
		)
		.build()

	override fun listWallets(): List<WalletView> =
		restClient.get().uri("/wallets").retrieve()
			.body(Array<WalletWireResponse>::class.java)
			?.map { it.toView() } ?: emptyList()

	override fun getWallet(id: String): WalletView? =
		try {
			restClient.get().uri("/wallets/{id}", id).retrieve()
				.body(WalletWireResponse::class.java)?.toView()
		} catch (e: org.springframework.web.client.HttpClientErrorException.NotFound) {
			null
		}

	override fun openWallet(ownerUserId: String, openingBalance: Long): WalletView =
		restClient.post().uri("/wallets")
			.contentType(MediaType.APPLICATION_JSON)
			.body(OpenWalletWireRequest(ownerUserId, openingBalance))
			.retrieve()
			.body(WalletWireResponse::class.java)!!.toView()
}

private fun WalletWireResponse.toView() = WalletView(id, ownerUserId, balance)
