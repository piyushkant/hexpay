package io.github.kantpiyush.hexpay.walletservice.adapter.inbound.web

import io.github.kantpiyush.hexpay.walletservice.application.port.inbound.WalletManagementUseCase
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class OpenWalletRequest(val ownerUserId: String, val openingBalance: Long)
data class WalletResponse(val id: String, val ownerUserId: String, val balance: Long)

// INBOUND ADAPTER: a small REST surface for creating and reading wallets
// directly, used for local testing/seeding, NOT part of the payment saga
// (that path is the Kafka listener). In a full deployment this would likely
// sit behind the BFF rather than being called by a client directly; exposed
// here for now to make Phase 1 runnable and demoable on its own.
@RestController
@RequestMapping("/wallets")
class WalletController(
	private val walletManagementUseCase: WalletManagementUseCase,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@PostMapping
	fun open(@RequestBody request: OpenWalletRequest): ResponseEntity<WalletResponse> {
		log.info("[wallet-service] <-- HTTP POST /wallets owner={} openingBalance={}", request.ownerUserId, request.openingBalance)
		val wallet = walletManagementUseCase.openWallet(request.ownerUserId, request.openingBalance)
		return ResponseEntity.status(HttpStatus.CREATED).body(
			WalletResponse(wallet.id, wallet.ownerUserId, wallet.balance),
		)
	}

	@GetMapping
	fun list(): List<WalletResponse> {
		log.info("[wallet-service] <-- HTTP GET /wallets")
		return walletManagementUseCase.listWallets().map { WalletResponse(it.id, it.ownerUserId, it.balance) }
	}

	@GetMapping("/{id}")
	fun get(@PathVariable id: String): ResponseEntity<WalletResponse> {
		log.info("[wallet-service] <-- HTTP GET /wallets/{}", id)
		val wallet = walletManagementUseCase.getWallet(id) ?: return ResponseEntity.notFound().build()
		return ResponseEntity.ok(WalletResponse(wallet.id, wallet.ownerUserId, wallet.balance))
	}
}
