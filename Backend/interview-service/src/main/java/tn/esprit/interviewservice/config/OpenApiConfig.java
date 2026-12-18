package tn.esprit.interviewservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Bouton "Authorize" de Swagger : coller le token Keycloak (sans le mot "Bearer"). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI interviewOpenApi() {
        return new OpenAPI()
                .info(new Info().title("interview-service").description("Entretiens et feedback").version("1.0"))
                .components(new Components().addSecuritySchemes("bearer", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
