package io.github.kantpiyush.hexpay.walletservice.adapter.inbound.web

import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

// Allows the local Vite dev server (frontend/web) to call this API directly
// from the browser. Once the BFF exists (phase 1c), the web app talks to it
// instead and this becomes unnecessary for the browser's normal path; kept
// permissive here only because this is local development, not a deployed
// service.
//
// Uses allowedOriginPatterns with a wildcard port rather than a fixed
// allowedOrigins("http://localhost:5173"): Vite picks the next free port
// (5174, 5175, ...) whenever 5173 is already taken by another project, and a
// hardcoded port would silently break CORS every time that happens.
@Configuration
class WebConfig : WebMvcConfigurer {
	override fun addCorsMappings(registry: CorsRegistry) {
		registry.addMapping("/**")
			.allowedOriginPatterns("http://localhost:*")
			.allowedMethods("GET", "POST", "PUT", "DELETE")
	}
}
