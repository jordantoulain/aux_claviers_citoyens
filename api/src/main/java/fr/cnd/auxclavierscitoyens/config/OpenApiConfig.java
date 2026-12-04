package fr.cnd.auxclavierscitoyens.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI 3 et Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Nom du schéma de sécurité OpenAPI basé sur le cookie de session.
     */
    public static final String SESSION_SECURITY_SCHEME = "sessionCookie";

    private final String sessionCookieName;

    /**
     * Initialise la configuration OpenAPI.
     *
     * @param sessionCookieName nom du cookie de session HTTP
     */
    public OpenApiConfig(@Value("${server.servlet.session.cookie.name:ACC_SESSION}") String sessionCookieName) {
        this.sessionCookieName = sessionCookieName;
    }

    /**
     * Définit la spécification OpenAPI de l'API.
     *
     * @return instance {@link OpenAPI}
     */
    @Bean
    public OpenAPI auxClaviersCitoyensOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Aux Claviers Citoyens — API")
                        .version("1.0.0")
                        .description("API REST de gestion des tournois e-sport (CND / BTS SIO-SLAM).")
                        .contact(new Contact()
                                .name("Aux Claviers Citoyens")
                                .url("https://github.com/jordantoulain/aux_claviers_citoyens")))
                .components(new Components()
                        .addSecuritySchemes(SESSION_SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name(sessionCookieName)));
    }
}
