package tn.esprit.offerservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI offerServiceOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Offer Service API")
                .version("1.0.0")
                .description("API REST de gestion des offres de stage et d'emploi (StudHire / JobConnect)."));
    }
}
