package tn.esprit.applicationservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "StudHire - application-service", version = "1.0.0",
                description = "Dépôt, suivi et traitement des candidatures. Erreurs au format Problem Details (RFC 9457)."),
        servers = {
                @Server(url = "/", description = "Accès direct (port 8085) ou via la Gateway"),
        },
        security = @SecurityRequirement(name = "keycloak"))
@SecurityScheme(name = "keycloak", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Token Keycloak (Postman : Authorization > OAuth 2.0)")
public class OpenApiConfig {
}
