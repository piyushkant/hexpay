package io.github.kantpiyush.hexpay.fraudservice.application.port.outbound

import io.github.kantpiyush.hexpay.fraudservice.domain.FraudCheck

// OUTBOUND PORT: TiDB. Two different kinds of access on the SAME data,
// which is exactly why TiDB (HTAP, plan.md section 4) is the right store
// here rather than plain MySQL:
//   - record(): a transactional WRITE, one row per check, same shape as any
//     other JPA save.
//   - recentSpendTotal(): an ANALYTICAL read, a SUM aggregate over a
//     wallet's recent history. On plain MySQL at scale this kind of
//     aggregate query competes with transactional writes for the same
//     resources; TiDB is built to serve both without a separate pipeline
//     to a dedicated analytics store.
interface SpendHistoryRepository {
	fun record(check: FraudCheck)
	fun recentSpendTotal(fromWalletId: String): Long
}
