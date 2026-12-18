package com.supdevinci.rebelalliancemissionplanner.repository.swapi;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.supdevinci.rebelalliancemissionplanner.exception.CatalogueIndisponibleException;
import com.supdevinci.rebelalliancemissionplanner.exception.EquipageTropNombreuxException;
import com.supdevinci.rebelalliancemissionplanner.exception.ReferenceInconnueException;
import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.PersonnageRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.PlaneteRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.service.MissionService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.ExpectedCount.manyTimes;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// Le vrai MissionService, inchangé, avec les vaisseaux de SWAPI (simulé) : les mêmes règles s'appliquent.
class MissionsAvecVaisseauxSwapiTest {

    private static final String SWAPI = "https://swapi.test/api";
    private static final int ALDERAAN = 2;
    private static final int MILLENNIUM_FALCON = 10;
    private static final int X_WING = 12;
    private static final int LUKE = 1;
    private static final int CHEWBACCA = 13;
    private static final int HAN = 14;

    private MockRestServiceServer swapi;
    private MissionService service;

    @BeforeEach
    void preparer() {
        RestClient.Builder builder = RestClient.builder().baseUrl(SWAPI);
        swapi = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
        service = new MissionService(new MissionRepositoryInMemory(), new PlaneteRepositoryInMemory(),
                new VaisseauRepositorySwapi(builder.build()), new PersonnageRepositoryInMemory(), 4);
    }

    private void swapiConnait(int id, String nom, String passagers) {
        swapi.expect(manyTimes(), requestTo(SWAPI + "/starships/" + id + "/")).andRespond(withSuccess("""
                {"name": "%s", "passengers": "%s", "url": "https://swapi.dev/api/starships/%d/"}"""
                .formatted(nom, passagers, id), MediaType.APPLICATION_JSON));
    }

    @Test
    void hanSoloEtChewbaccaPartentSurLeMillenniumFalconDeSwapi() {
        swapiConnait(MILLENNIUM_FALCON, "Millennium Falcon", "6");

        Mission mission = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(HAN, CHEWBACCA));

        assertEquals(MILLENNIUM_FALCON, mission.vaisseauId());
        assertEquals("Millennium Falcon", service.detailler(mission).vaisseau().nom());
        // R3 s'applique toujours au vaisseau venu de SWAPI.
        assertThrows(VaisseauDejaEngageException.class,
                () -> service.creerMission("Fuir Hoth", ALDERAAN, MILLENNIUM_FALCON, List.of(LUKE)));
    }

    @Test
    void r2UtiliseLaCapaciteLueDansSwapi() {
        swapiConnait(X_WING, "X-wing", "0");

        assertThrows(EquipageTropNombreuxException.class,
                () -> service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE, HAN)));
    }

    @Test
    void unVaisseauInconnuDeSwapiEstUneReferenceInconnue() {
        swapi.expect(requestTo(SWAPI + "/starships/999/")).andRespond(withResourceNotFound());

        assertThrows(ReferenceInconnueException.class,
                () -> service.creerMission("Mission fantôme", ALDERAAN, 999, List.of(LUKE)));
    }

    // SWAPI en panne n'est pas « vaisseau introuvable » : la mission n'est pas refusée à tort, elle n'est pas créée.
    @Test
    void swapiEnPanneEmpecheLaCreationSansLaConfondreAvecUnVaisseauInconnu() {
        swapi.expect(requestTo(SWAPI + "/starships/10/")).andRespond(withServerError());

        assertThrows(CatalogueIndisponibleException.class,
                () -> service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(HAN)));
        assertEquals(List.of(), service.listerMissions());
    }
}
