package com.example.approval.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * The JWT travels in the HttpOnly cookie (the browser sends it automatically).
 * This scheme only documents the CSRF header. Swagger UI also fills it automatically
 * because springdoc.swagger-ui.csrf.enabled=true.
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Approval Workflow API",
        version = "1.0.0",
        description = "Spring Boot Approval Workflow REST API with HttpOnly JWT Cookies and CSRF protection",
        contact = @Contact(name = "Arul Visakan", email = "arulvisakan0224@gmail.com")))
@SecurityScheme(
        name = "csrfToken",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        paramName = "X-XSRF-TOKEN")
public class OpenApiConfig {
}
