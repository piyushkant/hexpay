package io.github.kantpiyush.hexpay.paymentservice.adapter.inbound.web

import io.github.kantpiyush.hexpay.paymentservice.application.port.inbound.PaymentUseCase
import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest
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

@WebMvcTest(PaymentController::class)
class PaymentControllerTest {

	@Autowired lateinit var mockMvc: MockMvc

	@MockitoBean lateinit var paymentUseCase: PaymentUseCase

	@Test
	fun `POST payments initiates and returns 201`() {
		whenever(paymentUseCase.initiate(eq("key-1"), eq("w1"), eq("w2"), any())).thenReturn(
			PaymentRequest(idempotencyKey = "key-1", fromWalletId = "w1", toWalletId = "w2", amount = 300),
		)

		mockMvc.perform(
			post("/payments")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""{"idempotencyKey":"key-1","fromWalletId":"w1","toWalletId":"w2","amount":300}"""),
		)
			.andExpect(status().isCreated)
			.andExpect(jsonPath("$.status").value("INITIATED"))
	}

	@Test
	fun `GET payments by id returns 404 when missing`() {
		whenever(paymentUseCase.getPayment("nope")).thenReturn(null)

		mockMvc.perform(get("/payments/nope"))
			.andExpect(status().isNotFound)
	}

	@Test
	fun `GET payments lists everything`() {
		whenever(paymentUseCase.listPayments()).thenReturn(
			listOf(PaymentRequest(idempotencyKey = "k1", fromWalletId = "w1", toWalletId = "w2", amount = 100)),
		)

		mockMvc.perform(get("/payments"))
			.andExpect(status().isOk)
			.andExpect(jsonPath("$.length()").value(1))
	}
}
