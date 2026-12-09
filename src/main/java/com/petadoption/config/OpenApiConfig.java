package com.petadoption.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * API documentation at /swagger-ui.html. The "Authorize" button there takes a username and password
 * and sends them with every request (NFR-03).
 */
@Configuration
@OpenAPIDefinition(
		info = @Info(title = "Pet Adoption API", version = "v1",
				description = "Log in with one of the synthetic accounts listed in the README."),
		security = @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH))
@SecurityScheme(name = OpenApiConfig.BASIC_AUTH, type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {

	static final String BASIC_AUTH = "basicAuth";

}
