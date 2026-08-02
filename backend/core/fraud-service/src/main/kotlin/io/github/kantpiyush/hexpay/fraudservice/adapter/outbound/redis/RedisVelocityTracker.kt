package io.github.kantpiyush.hexpay.fraudservice.adapter.outbound.redis

import io.github.kantpiyush.hexpay.fraudservice.application.port.outbound.VelocityTracker
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Duration

// OUTBOUND ADAPTER: the classic Redis fixed-window rate-limit pattern.
// INCR is atomic even under concurrent callers (two payments from the same
// wallet arriving at the same instant still get a correct, serialized
// count, Redis guarantees this, no separate locking needed). EXPIRE is set
// only on the FIRST increment in a window (when the counter was just
// created), so the window resets cleanly rather than sliding forward on
// every single call.
@Component
class RedisVelocityTracker(
	private val redisTemplate: StringRedisTemplate,
	@Value("\${hexpay.fraud.velocity-window-seconds:30}") private val windowSeconds: Long,
) : VelocityTracker {

	override fun recordAndCount(fromWalletId: String): Long {
		val key = "velocity:$fromWalletId"
		val count = redisTemplate.opsForValue().increment(key) ?: 1L
		if (count == 1L) {
			redisTemplate.expire(key, Duration.ofSeconds(windowSeconds))
		}
		return count
	}
}
