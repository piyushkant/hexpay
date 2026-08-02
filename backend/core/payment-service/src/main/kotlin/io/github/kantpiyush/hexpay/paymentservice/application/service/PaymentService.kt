package io.github.kantpiyush.hexpay.paymentservice.application.service

import io.github.kantpiyush.hexpay.paymentservice.application.port.inbound.PaymentUseCase
import io.github.kantpiyush.hexpay.paymentservice.application.port.outbound.OutboxWriter
import io.github.kantpiyush.hexpay.paymentservice.application.port.outbound.PaymentRequestRepository
import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PaymentService(
	private val repository: PaymentRequestRepository,
	private val outboxWriter: OutboxWriter,
) : PaymentUseCase {

	private val log = LoggerFactory.getLogger(javaClass)

	// The outbox guarantee lives entirely in this method being ONE local
	// transaction: the PaymentRequest row and the outbox row either both
	// commit or neither does (plan.md section 3c). Nothing downstream of
	// this method needs to be reliable for that guarantee to hold.
	@Transactional
	override fun initiate(idempotencyKey: String, fromWalletId: String, toWalletId: String, amount: Long): PaymentRequest {
		log.info(
			"[payment-service] STEP 1/3 initiate received: idempotencyKey={} from={} to={} amount={}",
			idempotencyKey, fromWalletId, toWalletId, amount,
		)

		repository.findByIdempotencyKey(idempotencyKey)?.let { existing ->
			log.info(
				"[payment-service] idempotency: key={} already used, returning existing paymentId={} (no new work).",
				idempotencyKey, existing.id,
			)
			return existing
		}

		val payment = PaymentRequest(
			idempotencyKey = idempotencyKey,
			fromWalletId = fromWalletId,
			toWalletId = toWalletId,
			amount = amount,
		)
		val saved = repository.save(payment)
		log.info("[payment-service] STEP 2/3 saved PaymentRequest id={} status=INITIATED", saved.id)

		outboxWriter.writePaymentInitiated(saved.id, fromWalletId, toWalletId, amount)
		log.info("[payment-service] STEP 3/3 wrote outbox row for paymentId={} (same transaction)", saved.id)

		return saved
	}

	override fun getPayment(id: String): PaymentRequest? = repository.findById(id)

	override fun listPayments(): List<PaymentRequest> = repository.findAll()

	@Transactional
	override fun recordSettled(paymentId: String) {
		val payment = repository.findById(paymentId)
		if (payment == null) {
			log.warn("[payment-service] payment.settled for unknown paymentId={}, ignoring.", paymentId)
			return
		}
		payment.markSettled()
		repository.save(payment)
		log.info("[payment-service] paymentId={} marked SETTLED", paymentId)
	}

	@Transactional
	override fun recordFailed(paymentId: String, reason: String) {
		val payment = repository.findById(paymentId)
		if (payment == null) {
			log.warn("[payment-service] payment.failed for unknown paymentId={}, ignoring.", paymentId)
			return
		}
		payment.markFailed(reason)
		repository.save(payment)
		log.info("[payment-service] paymentId={} marked FAILED reason={}", paymentId, reason)
	}
}
