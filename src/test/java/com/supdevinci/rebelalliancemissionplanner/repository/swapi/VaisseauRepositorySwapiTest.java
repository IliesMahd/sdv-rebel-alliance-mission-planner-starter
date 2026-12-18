package com.supdevinci.rebelalliancemissionplanner.repository.swapi;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.supdevinci.rebelalliancemissionplanner.exception.CatalogueIndisponibleException;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// Le dialogue avec SWAPI, sans réseau : MockRestServiceServer remplace SWAPI et répond ce qu'on lui dicte.
// Il vérifie aussi que chaque requête attendue a bien été envoyée (verify).
class VaisseauRepositorySwapiTest {

    private static final String SWAPI = "https://swapi.test/api";

    private MockRestServiceServer swapi;
    private VaisseauRepositorySwapi repository;

    @BeforeEach
    void preparer() {
        RestClient.Builder builder = RestClient.builder().baseUrl(SWAPI);
        swapi = MockRestServiceServer.bindTo(builder).build();
        repository = new VaisseauRepositorySwapi(builder.build());
    }

    private void swapiRepond(String url, String json) {
        swapi.expect(requestTo(url)).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    // Une vraie réponse de SWAPI (première page, enregistrée dans les ressources de test).
    @Test
    void findAllLitLaPremierePageDeSwapi() throws IOException {
        swapiRepond(SWAPI + "/starships/", new ClassPathResource("swapi/starships-page1.json")
                .getContentAsString(StandardCharsets.UTF_8));

        List<Vaisseau> vaisseaux = repository.findAll();

        swapi.verify();
        assertEquals(10, vaisseaux.size());
        assertThat(vaisseaux).contains(
                new Vaisseau(10, "Millennium Falcon", 6),
                new Vaisseau(12, "X-wing", 0),
                new Vaisseau(17, "Rebel transport", 90),
                new Vaisseau(9, "Death Star", 843342),   // "843,342" converti
                new Vaisseau(3, "Star Destroyer", 0));   // "n/a" : 0 passager
    }

    @Test
    void findAllExclutLesVaisseauxInexploitablesSansPlanter() {
        swapiRepond(SWAPI + "/starships/", """
                {"count": 3, "next": null, "results": [
                  {"name": "Millennium Falcon", "passengers": "6", "url": "https://swapi.dev/api/starships/10/"},
                  {"name": "Naboo Royal Starship", "passengers": "unknown", "url": "https://swapi.dev/api/starships/40/"},
                  {"name": "Sans adresse", "passengers": "4"}
                ]}""");

        assertEquals(List.of(new Vaisseau(10, "Millennium Falcon", 6)), repository.findAll());
    }

    @Test
    void findByIdInterrogeLeVaisseauDemande() {
        swapiRepond(SWAPI + "/starships/10/", """
                {"name": "Millennium Falcon", "model": "YT-1300 light freighter", "crew": "4", "passengers": "6",
                 "url": "https://swapi.dev/api/starships/10/"}""");

        assertEquals(Optional.of(new Vaisseau(10, "Millennium Falcon", 6)), repository.findById(10));
        swapi.verify();
    }

    // Ressource inconnue : le vaisseau n'existe pas, ce n'est pas une panne.
    @Test
    void unVaisseauInconnuDeSwapiEstAbsent() {
        swapi.expect(requestTo(SWAPI + "/starships/999/")).andRespond(withResourceNotFound());

        assertTrue(repository.findById(999).isEmpty());
    }

    @Test
    void unVaisseauDeCapaciteInconnueEstAbsent() {
        swapiRepond(SWAPI + "/starships/40/", """
                {"name": "Naboo Royal Starship", "passengers": "unknown", "url": "https://swapi.dev/api/starships/40/"}""");

        assertTrue(repository.findById(40).isEmpty());
    }

    // Erreur serveur : SWAPI est en panne. Exception métier explicite, cause d'origine conservée.
    @Test
    void uneErreurServeurDeSwapiEstUneIndisponibilite() {
        swapi.expect(requestTo(SWAPI + "/starships/10/")).andRespond(withServerError());

        CatalogueIndisponibleException e = assertThrows(CatalogueIndisponibleException.class, () -> repository.findById(10));

        assertThat(e.getCause()).isNotNull();
        assertThat(e.getMessage()).doesNotContain("swapi");
    }

    @Test
    void unDelaiDepasseEstUneIndisponibiliteEtNonUnVaisseauIntrouvable() {
        swapi.expect(requestTo(SWAPI + "/starships/10/")).andRespond(withException(new SocketTimeoutException("Read timed out")));

        CatalogueIndisponibleException e = assertThrows(CatalogueIndisponibleException.class, () -> repository.findById(10));

        assertThat(e.getCause()).isInstanceOf(ResourceAccessException.class).hasRootCauseInstanceOf(SocketTimeoutException.class);
    }

    @Test
    void laListeEchoueAussiProprementQuandSwapiEstIndisponible() {
        swapi.expect(requestTo(SWAPI + "/starships/")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThrows(CatalogueIndisponibleException.class, () -> repository.findAll());
    }

    @Test
    void uneReponseIllisibleEstUneIndisponibilite() {
        swapiRepond(SWAPI + "/starships/", "<html>Maintenance</html>");

        assertThrows(CatalogueIndisponibleException.class, () -> repository.findAll());
    }
}
