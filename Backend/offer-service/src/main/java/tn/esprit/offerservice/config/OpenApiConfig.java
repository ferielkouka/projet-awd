package tn.esprit.offerservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearer-jwt";

    @Bean
    public OpenAPI offerServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Offer Service API")
                        .version("1.0.0")
                        .description("API REST de gestion des offres de stage et d'emploi (StudHire / JobConnect). "
                                + "GET ouvert a tous ; POST / PUT / DELETE : token Keycloak avec le role ENTREPRISE ou ADMIN."))
                // Bouton "Authorize" de Swagger : coller le token Keycloak (sans "Bearer ")
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
