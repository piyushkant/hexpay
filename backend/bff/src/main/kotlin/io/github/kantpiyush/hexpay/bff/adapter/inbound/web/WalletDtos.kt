package io.github.kantpiyush.hexpay.bff.adapter.inbound.web

import io.github.kantpiyush.hexpay.bff.application.port.outbound.WalletView

data class OpenWalletRequest(val ownerUserId: String, val openingBalance: Long)
data class WalletResponse(val id: String, val ownerUserId: String, val balance: Long)

fun WalletView.toResponse() = WalletResponse(id, ownerUserId, balance)
