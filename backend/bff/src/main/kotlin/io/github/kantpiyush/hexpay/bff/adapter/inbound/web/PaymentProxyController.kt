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

@RestController
@RequestMapping("/payments")
class PaymentProxyController(
	private val bffUseCase: BffUseCase,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@PostMapping
	fun initiate(@RequestBody request: InitiatePaymentRequest): ResponseEntity<PaymentResponse> {
		log.info(
			"[bff] <-- HTTP POST /payments idempotencyKey={} from={} to={} amount={}",
			request.idempotencyKey, request.fromWalletId, request.toWalletId, request.amount,
		)
		val payment = bffUseCase.initiatePayment(
			request.idempotencyKey, request.fromWalletId, request.toWalletId, request.amount,
		)
		return ResponseEntity.status(HttpStatus.CREATED).body(payment.toResponse())
	}

	@GetMapping
	fun list(): List<PaymentResponse> {
		log.info("[bff] <-- HTTP GET /payments")
		return bffUseCase.listPayments().map { it.toResponse() }
	}

	@GetMapping("/{id}")
	fun get(@PathVariable id: String): ResponseEntity<PaymentDetailResponse> {
		log.info("[bff] <-- HTTP GET /payments/{} (aggregated: payment + both wallets)", id)
		val detail = bffUseCase.getPaymentDetail(id) ?: return ResponseEntity.notFound().build()
		return ResponseEntity.ok(detail.toResponse())
	}
}
