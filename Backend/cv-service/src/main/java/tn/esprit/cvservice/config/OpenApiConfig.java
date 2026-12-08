package tn.esprit.cvservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Métadonnées du contrat OpenAPI (code first, généré par springdoc).
 * Swagger UI : http://localhost:8082/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cvServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CV Service API")
                .version("1.0.0")
                .description("Microservice CV de StudHire : création, consultation, modification, "
                        + "suppression et téléchargement en PDF des CV des étudiants. "
                        + "Les erreurs suivent le format Problem Details (RFC 9457)."));
    }
}
