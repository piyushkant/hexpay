package io.github.kantpiyush.hexpay.bff.adapter.inbound.web

import io.github.kantpiyush.hexpay.bff.application.port.inbound.BffUseCase
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// This is the FIRST controller in the whole project that the browser is
// meant to call directly going forward. Wallet Service's and Payment
// Service's own controllers still exist (useful for testing them in
// isolation, e.g. the manual curl commands used earlier), but
// frontend/web/src/api/config.ts now points only here.
@RestController
@RequestMapping("/wallets")
class WalletProxyController(
	private val bffUseCase: BffUseCase,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@PostMapping
	fun open(@RequestBody request: OpenWalletRequest): ResponseEntity<WalletResponse> {
		log.info("[bff] <-- HTTP POST /wallets owner={}", request.ownerUserId)
		val wallet = bffUseCase.openWallet(request.ownerUserId, request.openingBalance)
		return ResponseEntity.status(HttpStatus.CREATED).body(wallet.toResponse())
	}

	@GetMapping
	fun list(): List<WalletResponse> {
		log.info("[bff] <-- HTTP GET /wallets")
		return bffUseCase.listWallets().map { it.toResponse() }
	}

	@GetMapping("/{id}")
	fun get(@PathVariable id: String): ResponseEntity<WalletResponse> {
		log.info("[bff] <-- HTTP GET /wallets/{}", id)
		val wallet = bffUseCase.getWallet(id) ?: return ResponseEntity.notFound().build()
		return ResponseEntity.ok(wallet.toResponse())
	}
}
