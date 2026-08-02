package io.github.kantpiyush.hexpay.fraudservice.adapter.outbound.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface FraudCheckJpaRepository : JpaRepository<FraudCheckJpaEntity, Long> {

	// The ANALYTICAL query this table exists for: sum of a wallet's
	// APPROVED spend within a time window. This is exactly the "real-time
	// analytical query on the same data" TiDB's HTAP design is for
	// (plan.md section 4), not a separate warehouse, the same table the
	// transactional inserts just wrote to.
	@Query(
		"SELECT COALESCE(SUM(f.amount), 0) FROM FraudCheckJpaEntity f " +
			"WHERE f.fromWalletId = :fromWalletId AND f.decision = 'APPROVED' AND f.checkedAt >= :since",
	)
	fun sumApprovedAmountSince(@Param("fromWalletId") fromWalletId: String, @Param("since") since: Instant): Long
}
