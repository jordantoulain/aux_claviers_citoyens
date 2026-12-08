package fr.cnd.auxclavierscitoyens.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Client HTTP utilisé pour interroger les bases de données publiques de jeux vidéo.
 */
@Configuration
public class CatalogueConfig {

    /**
     * Crée le client HTTP des catalogues, avec délais d'attente bornés.
     *
     * @param timeout délai maximal de connexion et de lecture (ex. {@code 5s})
     * @return client HTTP
     */
    @Bean
    public RestClient catalogueRestClient(@Value("${app.catalogue.timeout:5s}") String timeout) {
        Duration duration = DurationStyle.detectAndParse(timeout);
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(duration);
        factory.setReadTimeout(duration);
        return RestClient.builder()
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, "AuxClaviersCitoyens/1.0")
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}
