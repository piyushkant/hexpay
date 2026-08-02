plugins {
	kotlin("plugin.jpa")
	id("org.springframework.boot")
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-data-redis")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.kafka:spring-kafka")
	// TiDB speaks the MySQL wire protocol, so the same JDBC driver and JPA
	// stack wallet-service and payment-service use against MySQL works
	// unchanged here, only the connection URL differs (see
	// application.properties).
	runtimeOnly("com.mysql:mysql-connector-j")
}
