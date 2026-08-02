package io.github.kantpiyush.hexpay.paymentservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.paymentservice.domain.PaymentRequest

fun PaymentRequest.toJpaEntity(): PaymentRequestJpaEntity = PaymentRequestJpaEntity(
	id = id,
	idempotencyKey = idempotencyKey,
	fromWalletId = fromWalletId,
	toWalletId = toWalletId,
	amount = amount,
	status = status,
	failureReason = failureReason,
	createdAt = createdAt,
)

fun PaymentRequestJpaEntity.toDomain(): PaymentRequest = PaymentRequest(
	id = id,
	idempotencyKey = idempotencyKey,
	fromWalletId = fromWalletId,
	toWalletId = toWalletId,
	amount = amount,
	status = status,
	failureReason = failureReason,
	createdAt = createdAt,
)
