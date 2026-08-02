package io.github.kantpiyush.hexpay.paymentservice.adapter.inbound.web

import io.github.kantpiyush.hexpay.paymentservice.application.port.inbound.PaymentUseCase
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// INBOUND ADAPTER: this is what the browser calls directly for now (see
// frontend/web/src/api/config.ts), a temporary shortcut noted there. Once
// the BFF exists (phase 1c) it becomes the BFF's only caller instead.
@RestController
@RequestMapping("/payments")
class PaymentController(
	private val paymentUseCase: PaymentUseCase,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@PostMapping
	fun initiate(@RequestBody request: InitiatePaymentRequest): ResponseEntity<PaymentResponse> {
		log.info(
			"[payment-service] <-- HTTP POST /payments idempotencyKey={} from={} to={} amount={}",
			request.idempotencyKey, request.fromWalletId, request.toWalletId, request.amount,
		)
		val payment = paymentUseCase.initiate(
			request.idempotencyKey, request.fromWalletId, request.toWalletId, request.amount,
		)
		return ResponseEntity.status(HttpStatus.CREATED).body(payment.toResponse())
	}

	@GetMapping
	fun list(): List<PaymentResponse> {
		log.info("[payment-service] <-- HTTP GET /payments")
		return paymentUseCase.listPayments().map { it.toResponse() }
	}

	@GetMapping("/{id}")
	fun get(@PathVariable id: String): ResponseEntity<PaymentResponse> {
		log.info("[payment-service] <-- HTTP GET /payments/{}", id)
		val payment = paymentUseCase.getPayment(id) ?: return ResponseEntity.notFound().build()
		return ResponseEntity.ok(payment.toResponse())
	}
}
