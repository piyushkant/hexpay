package io.github.kantpiyush.hexpay.bff.adapter.inbound.web

import io.github.kantpiyush.hexpay.bff.application.port.inbound.BffUseCase
import io.github.kantpiyush.hexpay.bff.application.port.inbound.PaymentDetailView
import io.github.kantpiyush.hexpay.bff.application.port.outbound.PaymentView
import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletView
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(PaymentProxyController::class)
class PaymentProxyControllerTest {

	@Autowired lateinit var mockMvc: MockMvc

	@MockitoBean lateinit var bffUseCase: BffUseCase

	@Test
	fun `POST payments initiates and returns 201`() {
		whenever(bffUseCase.initiatePayment(eq("key-1"), eq("w1"), eq("w2"), any())).thenReturn(
			PaymentView("p1", "w1", "w2", 100, "INITIATED", null, "2026-01-01T00:00:00Z"),
		)

		mockMvc.perform(
			post("/payments")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""{"idempotencyKey":"key-1","fromWalletId":"w1","toWalletId":"w2","amount":100}"""),
		)
			.andExpect(status().isCreated)
			.andExpect(jsonPath("$.status").value("INITIATED"))
	}

	@Test
	fun `GET payments by id returns the aggregated payment and wallet detail`() {
		val detail = PaymentDetailView(
			payment = PaymentView("p1", "w1", "w2", 100, "SETTLED", null, "2026-01-01T00:00:00Z"),
			fromWallet = WalletView("w1", "user1", 900),
			toWallet = WalletView("w2", "user2", 100),
		)
		whenever(bffUseCase.getPaymentDetail("p1")).thenReturn(detail)

		mockMvc.perform(get("/payments/p1"))
			.andExpect(status().isOk)
			.andExpect(jsonPath("$.payment.status").value("SETTLED"))
			.andExpect(jsonPath("$.fromWallet.ownerUserId").value("user1"))
			.andExpect(jsonPath("$.toWallet.ownerUserId").value("user2"))
	}

	@Test
	fun `GET payments by id returns 404 when missing`() {
		whenever(bffUseCase.getPaymentDetail("nope")).thenReturn(null)

		mockMvc.perform(get("/payments/nope"))
			.andExpect(status().isNotFound)
	}
}
