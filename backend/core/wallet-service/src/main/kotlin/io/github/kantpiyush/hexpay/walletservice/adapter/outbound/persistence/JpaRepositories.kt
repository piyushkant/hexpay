package io.github.kantpiyush.hexpay.walletservice.adapter.outbound.persistence

import org.springframework.data.jpa.repository.JpaRepository

interface WalletJpaRepository : JpaRepository<WalletJpaEntity, String>

interface LedgerEntryJpaRepository : JpaRepository<LedgerEntryJpaEntity, String>

interface ProcessedPaymentJpaRepository : JpaRepository<ProcessedPaymentJpaEntity, String>
