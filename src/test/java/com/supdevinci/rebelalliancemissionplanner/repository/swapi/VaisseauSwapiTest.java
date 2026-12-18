package com.supdevinci.rebelalliancemissionplanner.repository.swapi;

import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// La décision sur les données de SWAPI, prise à un seul endroit (VaisseauSwapi.versVaisseau), testée sans réseau.
class VaisseauSwapiTest {

    private static final String URL_FAUCON = "https://swapi.dev/api/starships/10/";

    @Test
    void unVaisseauNormalDevientUnVaisseauDuModele() {
        Optional<Vaisseau> vaisseau = new VaisseauSwapi("Millennium Falcon", "6", URL_FAUCON).versVaisseau();

        assertEquals(Optional.of(new Vaisseau(10, "Millennium Falcon", 6)), vaisseau);
    }

    @Test
    void lIdentifiantEstLeDernierSegmentDeLUrlAvecOuSansBarreFinale() {
        assertEquals(OptionalInt.of(10), VaisseauSwapi.identifiant("https://swapi.dev/api/starships/10/"));
        assertEquals(OptionalInt.of(9), VaisseauSwapi.identifiant("http://localhost:8081/api/starships/9"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"https://swapi.dev/api/starships/", "https://swapi.dev/api/people/10/",
            "https://swapi.dev/api/starships/dix/", "https://swapi.dev/api/starships/99999999999/"})
    void uneUrlSansIdentifiantExploitableNeDonneAucunIdentifiant(String url) {
        assertTrue(VaisseauSwapi.identifiant(url).isEmpty());
    }

    @Test
    void lesSeparateursDeMilliersSontConvertis() {
        assertEquals(OptionalInt.of(843342), VaisseauSwapi.capacitePassagers("843,342"));
        assertEquals(OptionalInt.of(38000), VaisseauSwapi.capacitePassagers("38000"));
        assertEquals(OptionalInt.of(1200000), VaisseauSwapi.capacitePassagers("1,200,000"));
    }

    // Décision : "n/a" = le vaisseau n'est pas prévu pour des passagers, seul le pilote embarque.
    @Test
    void nonApplicableVautZeroPassager() {
        Optional<Vaisseau> destroyer = new VaisseauSwapi("Star Destroyer", "n/a", "https://swapi.dev/api/starships/3/")
                .versVaisseau();

        assertEquals(0, destroyer.orElseThrow().capacitePassagers());
        assertEquals(1, destroyer.orElseThrow().nombreMaxPersonnes());
    }

    // Décision : une capacité inconnue ou mal formée exclut le vaisseau, l'application ne plante pas.
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"unknown", "30-165", "1,2", "12.5", "-3", "beaucoup", "99999999999"})
    void uneCapaciteInexploitableExclutLeVaisseau(String passagers) {
        Optional<Vaisseau> vaisseau = new VaisseauSwapi("Naboo Royal Starship", passagers,
                "https://swapi.dev/api/starships/40/").versVaisseau();

        assertTrue(vaisseau.isEmpty());
    }

    @Test
    void unVaisseauSansIdentifiantOuSansNomEstExclu() {
        assertTrue(new VaisseauSwapi("Millennium Falcon", "6", null).versVaisseau().isEmpty());
        assertTrue(new VaisseauSwapi(" ", "6", URL_FAUCON).versVaisseau().isEmpty());
    }
}
