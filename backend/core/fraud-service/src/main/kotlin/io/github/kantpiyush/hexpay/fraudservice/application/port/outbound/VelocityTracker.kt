package io.github.kantpiyush.hexpay.fraudservice.application.port.outbound

// OUTBOUND PORT: the Redis-backed velocity check (plan.md section 6, use
// #2: rate limiting / velocity checks). "Record this attempt for this
// wallet, and tell me how many attempts there have been in the current
// tracking window." A distributed cache, not a local counter, matters
// here: once Fraud Service runs multiple replicas, they all need to agree
// on the SAME count for the same wallet, which only works if the counter
// lives somewhere shared, not in one instance's memory.
interface VelocityTracker {
	fun recordAndCount(fromWalletId: String): Long
}
