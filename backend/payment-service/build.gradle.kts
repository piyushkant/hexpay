plugins {
	kotlin("plugin.jpa")
	id("org.springframework.boot")
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.kafka:spring-kafka")
	runtimeOnly("com.mysql:mysql-connector-j")

	testImplementation("org.springframework.kafka:spring-kafka-test")
}
