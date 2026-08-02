package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.persistence

import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.OptimisticLockConflictException
import io.github.kantpiyush.hexpay.walletservice.application.port.outbound.WalletRepository
import io.github.kantpiyush.hexpay.walletservice.domain.LedgerEntry
import io.github.kantpiyush.hexpay.walletservice.domain.Wallet
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.stereotype.Component

@Component
class WalletPersistenceAdapter(
	private val walletJpa: WalletJpaRepository,
	private val ledgerJpa: LedgerEntryJpaRepository,
) : WalletRepository {

	override fun findById(id: String): Wallet? =
		walletJpa.findById(id).orElse(null)?.toDomain()

	// Demo/admin surface for the web frontend (there is no saga use for
	// "list every wallet"). Fine at this scale; a real deployment would
	// paginate or drop this entirely once User Service (phase 3) owns
	// wallet-to-user lookups.
	override fun findAll(): List<Wallet> =
		walletJpa.findAll().map { it.toDomain() }

	// Only used to create brand-new wallets (WalletManagementUseCase.openWallet);
	// updates to an existing wallet's balance always go through saveTransfer,
	// which is where the optimistic-lock-sensitive path lives.
	override fun save(wallet: Wallet): Wallet =
		walletJpa.save(wallet.toJpaEntity(existingVersion = 0)).toDomain()

	override fun saveTransfer(from: Wallet, to: Wallet, entries: List<LedgerEntry>) {
		try {
			// Re-fetching by id, inside the SAME transaction as the earlier
			// findById calls in WalletService, returns the identical managed
			// JPA entity from the persistence context's first-level cache, the
			// one that still carries the @Version value it was originally
			// loaded with. Mutating its balance and calling saveAndFlush forces
			// Hibernate's version check to run NOW, synchronously, instead of
			// silently at the end of the transaction, so a conflict is known
			// before WalletService publishes any event.
			val fromEntity = walletJpa.findById(from.id).orElseThrow()
			fromEntity.balance = from.balance
			walletJpa.saveAndFlush(fromEntity)

			val toEntity = walletJpa.findById(to.id).orElseThrow()
			toEntity.balance = to.balance
			walletJpa.saveAndFlush(toEntity)

			ledgerJpa.saveAll(entries.map { it.toJpaEntity() })
		} catch (e: ObjectOptimisticLockingFailureException) {
			throw OptimisticLockConflictException(walletId = from.id)
		}
	}
}

private fun LedgerEntry.toJpaEntity(): LedgerEntryJpaEntity = LedgerEntryJpaEntity(
	id = id,
	walletId = walletId,
	paymentId = paymentId,
	direction = direction,
	amount = amount,
	createdAt = createdAt,
)
