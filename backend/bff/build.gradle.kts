plugins {
	id("org.springframework.boot")
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")

	// Circuit breaker on the two outbound HTTP calls, same library and
	// pattern as stashbox's AiSummaryAdapter.
	implementation("io.github.resilience4j:resilience4j-circuitbreaker:2.2.0")
}
