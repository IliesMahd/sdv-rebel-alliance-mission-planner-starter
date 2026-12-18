package com.supdevinci.rebelalliancemissionplanner;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.swapi.VaisseauRepositorySwapi;

import static org.assertj.core.api.Assertions.assertThat;

// Test d'intégration : la vraie application, avec pour seule différence la source des vaisseaux.
// Aucun appel à la vraie SWAPI : le mode swapi est testé contre un faux SWAPI local qui ne répond jamais.
class SourceVaisseauxParConfigurationTest {

    private static ConfigurableApplicationContext demarrer(WebApplicationType web, String... arguments) {
        return new SpringApplicationBuilder(RebelAllianceMissionPlannerApplication.class).web(web).run(arguments);
    }

    // Sans argument, la configuration commune des tests (src/test/resources/application.properties) s'applique :
    // catalogue en dur et missions en mémoire, ni réseau ni fichier.
    @Test
    void lesTestsUtilisentParDefautLeCatalogueEnDurEtLaMemoire() {
        try (ConfigurableApplicationContext application = demarrer(WebApplicationType.NONE)) {
            assertThat(application.getBean(VaisseauRepository.class)).isInstanceOf(VaisseauRepositoryInMemory.class);
            assertThat(application.getBean(MissionRepository.class)).isInstanceOf(MissionRepositoryInMemory.class);
        }
    }

    // Le démarrage n'appelle pas SWAPI : le choix de la source suffit à brancher l'implémentation SWAPI.
    @Test
    void laSourceSwapiSeChoisitParConfiguration() {
        try (ConfigurableApplicationContext application = demarrer(WebApplicationType.NONE,
                "--mission-planner.vaisseaux.source=swapi", "--mission-planner.vaisseaux.swapi.url=http://127.0.0.1:1/api")) {
            assertThat(application.getBean(VaisseauRepository.class)).isInstanceOf(VaisseauRepositorySwapi.class);
        }
    }

    // Un faux SWAPI qui accepte la connexion mais ne répond jamais : sans délai d'attente, la requête bloquerait.
    @Test
    void swapiMuetDonneUn503RapideQuiNeDivulguePasSonAdresse() throws Exception {
        try (ServerSocket swapiMuet = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            String adresseSwapi = "127.0.0.1:" + swapiMuet.getLocalPort();

            try (ConfigurableApplicationContext application = demarrer(WebApplicationType.SERVLET,
                    "--server.port=0",
                    "--mission-planner.vaisseaux.source=swapi",
                    "--mission-planner.vaisseaux.swapi.url=http://" + adresseSwapi + "/api",
                    "--mission-planner.vaisseaux.swapi.delai-lecture=500ms")) {
                String api = "http://localhost:" + application.getEnvironment().getProperty("local.server.port");

                long debut = System.nanoTime();
                HttpResponse<String> catalogue = envoyer(HttpRequest.newBuilder(URI.create(api + "/v1/vaisseaux")).GET());
                HttpResponse<String> creation = envoyer(HttpRequest.newBuilder(URI.create(api + "/v1/missions"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"nom\":\"Sauver Leia\",\"planeteId\":2,\"vaisseauId\":10,\"equipageIds\":[13,14]}")));
                Duration duree = Duration.ofNanos(System.nanoTime() - debut);

                for (HttpResponse<String> reponse : List.of(catalogue, creation)) {
                    assertThat(reponse.statusCode()).isEqualTo(503);
                    assertThat(reponse.headers().firstValue("Content-Type")).hasValue("application/problem+json");
                    assertThat(reponse.body()).contains("Service indisponible").doesNotContain(adresseSwapi);
                }
                // Deux requêtes, chacune coupée après 500 ms : bien moins que « quelques secondes ».
                assertThat(duree).isLessThan(Duration.ofSeconds(3));
            }
        }
    }

    private static HttpResponse<String> envoyer(HttpRequest.Builder requete) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(requete.timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
