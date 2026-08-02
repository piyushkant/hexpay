package io.github.kantpiyush.hexpay.paymentservice

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

// @EnableScheduling is required for OutboxRelay's @Scheduled poller to run
// at all; without it the annotation is silently ignored.
@EnableScheduling
@SpringBootApplication
class PaymentServiceApplication

fun main(args: Array<String>) {
	runApplication<PaymentServiceApplication>(*args)
}
