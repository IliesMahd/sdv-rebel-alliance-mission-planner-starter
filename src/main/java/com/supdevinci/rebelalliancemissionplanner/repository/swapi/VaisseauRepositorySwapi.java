package com.supdevinci.rebelalliancemissionplanner.repository.swapi;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.supdevinci.rebelalliancemissionplanner.exception.CatalogueIndisponibleException;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepository;

// Les vaisseaux lus depuis SWAPI, choisis par configuration (mission-planner.vaisseaux.source: swapi).
// Même contrat que le catalogue en dur : le service et les contrôleurs ne voient pas la différence.
// Aucune copie locale : chaque appel interroge SWAPI (voir NOTES.md, nombre de requêtes).
@Repository
@ConditionalOnProperty(name = "mission-planner.vaisseaux.source", havingValue = "swapi")
public class VaisseauRepositorySwapi implements VaisseauRepository {

    private static final String CATALOGUE = "vaisseaux";

    // Client HTTP déjà réglé (adresse de SWAPI, délais d'attente) : voir SwapiConfiguration.
    private final RestClient swapi;

    public VaisseauRepositorySwapi(RestClient swapiRestClient) {
        this.swapi = swapiRestClient;
    }

    // La première page de SWAPI suffit (consigne). Les vaisseaux inexploitables en sont exclus.
    @Override
    public List<Vaisseau> findAll() {
        PageVaisseauxSwapi page;
        try {
            page = swapi.get().uri("/starships/").retrieve().body(PageVaisseauxSwapi.class);
        } catch (RestClientException e) {
            throw new CatalogueIndisponibleException(CATALOGUE, e);
        }
        if (page == null) {
            throw new CatalogueIndisponibleException(CATALOGUE, new IllegalStateException("Réponse vide de SWAPI"));
        }
        return page.results().stream().map(VaisseauSwapi::versVaisseau).flatMap(Optional::stream).toList();
    }

    // Un vaisseau inconnu de SWAPI (404) est absent : le service en fera un 422 (R1).
    // Toute autre erreur (réseau, délai dépassé, 5xx) est une indisponibilité, pas une absence.
    @Override
    public Optional<Vaisseau> findById(int id) {
        try {
            VaisseauSwapi vaisseau = swapi.get().uri("/starships/{id}/", id).retrieve().body(VaisseauSwapi.class);
            return Optional.ofNullable(vaisseau).flatMap(VaisseauSwapi::versVaisseau);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new CatalogueIndisponibleException(CATALOGUE, e);
        }
    }
}
