package io.github.kantpiyush.hexpay.walletservice.adapter.inbound.web

import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.WalletManagementUseCase
import io.github.kantpiyush.hexpay.walletservice.domain.Wallet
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

// Same shape as stashbox's StashItemControllerTest: @WebMvcTest loads only
// the web slice, the inbound port is mocked, no service, no database, no
// Kafka involved. Proves the controller maps HTTP to the use case and back,
// in isolation.
@WebMvcTest(WalletController::class)
class WalletControllerTest {

	@Autowired lateinit var mockMvc: MockMvc

	@MockitoBean lateinit var walletManagementUseCase: WalletManagementUseCase

	@Test
	fun `POST wallets opens a wallet and returns 201`() {
		whenever(walletManagementUseCase.openWallet(eq("u1"), any())).thenReturn(
			Wallet(id = "w1", ownerUserId = "u1", balance = 1000),
		)

		mockMvc.perform(
			post("/wallets")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""{"ownerUserId":"u1","openingBalance":1000}"""),
		)
			.andExpect(status().isCreated)
			.andExpect(jsonPath("$.id").value("w1"))
			.andExpect(jsonPath("$.balance").value(1000))
	}

	@Test
	fun `GET wallets by id returns the wallet`() {
		whenever(walletManagementUseCase.getWallet("w1")).thenReturn(
			Wallet(id = "w1", ownerUserId = "u1", balance = 700),
		)

		mockMvc.perform(get("/wallets/w1"))
			.andExpect(status().isOk)
			.andExpect(jsonPath("$.balance").value(700))
	}

	@Test
	fun `GET missing wallet returns 404`() {
		whenever(walletManagementUseCase.getWallet("nope")).thenReturn(null)

		mockMvc.perform(get("/wallets/nope"))
			.andExpect(status().isNotFound)
	}

	@Test
	fun `GET wallets lists everything`() {
		whenever(walletManagementUseCase.listWallets()).thenReturn(
			listOf(
				Wallet(id = "w1", ownerUserId = "u1", balance = 100),
				Wallet(id = "w2", ownerUserId = "u2", balance = 200),
			),
		)

		mockMvc.perform(get("/wallets"))
			.andExpect(status().isOk)
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].id").value("w1"))
			.andExpect(jsonPath("$[1].id").value("w2"))
	}
}
