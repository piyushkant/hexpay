package io.github.kantpiyush.hexpay.walletservice.application.port.outbound

// Part of the WalletRepository port's CONTRACT, not a JPA leak: the port
// promises callers that a concurrent write to the same wallet may surface as
// this exception. The persistence adapter is the only place that knows this
// maps to a JPA @Version conflict underneath; callers of the port only ever
// see this type.
//
// This is the "optimistic locking on Wallet.version" mechanism from
// plan.md section 11: two simultaneous transfers hitting the same wallet
// cannot both silently win, the second one to commit gets this exception.
class OptimisticLockConflictException(walletId: String) :
	RuntimeException("Concurrent write conflict on wallet $walletId; retry with a fresh read.")
