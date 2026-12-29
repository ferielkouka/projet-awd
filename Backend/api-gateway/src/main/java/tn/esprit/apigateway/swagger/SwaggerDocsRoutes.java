package tn.esprit.apigateway.swagger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Swagger regroupe : la Gateway relaie la spec OpenAPI de chaque microservice
 * (/user-service/v3/api-docs -> lb://USER-SERVICE/v3/api-docs, etc.).
 *
 * Au passage, la spec est corrigee pour la Gateway uniquement (les services ne changent pas) :
 *  - "servers" = l'URL de la Gateway, pour que "Try it out" passe par http://localhost:8080 ;
 *  - un schema "Bearer JWT" est ajoute si le service n'en declare pas, pour que "Authorize" marche partout.
 */
@Configuration
public class SwaggerDocsRoutes {

    /** nom dans l'URL -> nom Eureka */
    private static final Map<String, String> SERVICES = Map.of(
            "user-service", "USER-SERVICE",
            "cv-service", "CV-SERVICE",
            "company-service", "COMPANY-SERVICE",
            "offer-service", "OFFER-SERVICE",
            "application-service", "APPLICATION-SERVICE",
            "interview-service", "INTERVIEW-SERVICE",
            "ai-service", "AI-SERVICE");

    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${gateway.public-url:http://localhost:8080}")
    private String gatewayUrl;

    @Bean
    public RouteLocator swaggerDocsRouteLocator(RouteLocatorBuilder builder) {
        RouteLocatorBuilder.Builder routes = builder.routes();
        SERVICES.forEach((path, eurekaName) -> routes.route(path + "-docs", r -> r
                .path("/" + path + "/v3/api-docs")
                .filters(f -> f
                        .setPath("/v3/api-docs")
                        .modifyResponseBody(String.class, String.class,
                                (exchange, body) -> Mono.justOrEmpty(body == null ? null : rewrite(body))))
                .uri("lb://" + eurekaName)));
        return routes.build();
    }

    private String rewrite(String body) {
        try {
            JsonNode root = mapper.readTree(body);
            if (!(root instanceof ObjectNode spec)) {
                return body;
            }
            ArrayNode servers = mapper.createArrayNode();
            servers.addObject().put("url", gatewayUrl).put("description", "API Gateway");
            spec.set("servers", servers);

            ObjectNode components = spec.has("components") && spec.get("components").isObject()
                    ? (ObjectNode) spec.get("components") : spec.putObject("components");
            ObjectNode schemes = components.has("securitySchemes") && components.get("securitySchemes").isObject()
                    ? (ObjectNode) components.get("securitySchemes") : components.putObject("securitySchemes");
            if (schemes.isEmpty()) {
                schemes.putObject("bearer-jwt").put("type", "http").put("scheme", "bearer").put("bearerFormat", "JWT");
            }
            if (!spec.has("security") || spec.get("security").isEmpty()) {
                String name = schemes.fieldNames().next();
                spec.putArray("security").addObject().putArray(name);
            }
            return mapper.writeValueAsString(spec);
        } catch (Exception e) {
            return body;
        }
    }
}
