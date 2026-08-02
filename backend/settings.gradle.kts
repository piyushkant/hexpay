rootProject.name = "hexpay"

// Core services (own their data, no client calls them directly) live under
// core/, matching plan.md's own "core services" vs "BFF" language.
// projectDir remaps each module to its nested folder while keeping the
// module NAME flat (":wallet-service", not ":core:wallet-service"), so
// existing gradle commands (./gradlew :wallet-service:test, etc.) still
// work unchanged.
include("wallet-service")
project(":wallet-service").projectDir = file("core/wallet-service")

include("payment-service")
project(":payment-service").projectDir = file("core/payment-service")

include("fraud-service")
project(":fraud-service").projectDir = file("core/fraud-service")

include("bff")
