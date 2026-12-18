package com.supdevinci.rebelalliancemissionplanner.repository.swapi;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

// Le client HTTP de SWAPI, créé seulement si les vaisseaux viennent de SWAPI.
// L'adresse et les délais d'attente viennent de application.yml : ils se changent sans recompiler.
@Configuration
@ConditionalOnProperty(name = "mission-planner.vaisseaux.source", havingValue = "swapi")
public class SwapiConfiguration {

    // Sans délai d'attente, une requête vers un SWAPI qui ne répond pas bloquerait indéfiniment.
    // SimpleClientHttpRequestFactory (HttpURLConnection) respecte les propriétés système https.proxyHost / https.proxyPort.
    @Bean
    RestClient swapiRestClient(RestClient.Builder builder,
                               @Value("${mission-planner.vaisseaux.swapi.url}") String url,
                               @Value("${mission-planner.vaisseaux.swapi.delai-connexion}") Duration delaiConnexion,
                               @Value("${mission-planner.vaisseaux.swapi.delai-lecture}") Duration delaiLecture) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(delaiConnexion);
        fabrique.setReadTimeout(delaiLecture);
        return builder.baseUrl(url).requestFactory(fabrique).build();
    }
}
