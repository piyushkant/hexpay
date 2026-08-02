package io.github.kantpiyush.hexpay.paymentservice.adapter.inbound.web

import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

// Same reasoning as wallet-service's WebConfig: a wildcard port pattern
// because Vite's dev port moves whenever the default is already taken.
@Configuration
class WebConfig : WebMvcConfigurer {
	override fun addCorsMappings(registry: CorsRegistry) {
		registry.addMapping("/**")
			.allowedOriginPatterns("http://localhost:*")
			.allowedMethods("GET", "POST", "PUT", "DELETE")
	}
}
