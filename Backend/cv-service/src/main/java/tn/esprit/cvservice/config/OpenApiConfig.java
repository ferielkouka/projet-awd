package tn.esprit.cvservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Métadonnées du contrat OpenAPI (code first, généré par springdoc).
 * Swagger UI : http://localhost:8082/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearer-jwt";

    @Bean
    public OpenAPI cvServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CV Service API")
                        .version("1.0.0")
                        .description("Microservice CV de StudHire : création, consultation, modification, "
                                + "suppression et téléchargement en PDF des CV des étudiants. "
                                + "Token Keycloak obligatoire : ETUDIANT (ses CV), ENTREPRISE (lecture), ADMIN (tout). "
                                + "Les erreurs suivent le format Problem Details (RFC 9457)."))
                // Bouton « Authorize » de Swagger : coller le token Keycloak, sans « Bearer »
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
