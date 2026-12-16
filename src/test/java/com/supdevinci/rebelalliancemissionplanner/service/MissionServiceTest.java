package com.supdevinci.rebelalliancemissionplanner.service;

import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepositoryInMemory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Tests unitaires : pas de Spring, le service reçoit ses dépendances par un simple new.
class MissionServiceTest {

    private MissionService service;

    @BeforeEach
    void preparer() {
        service = new MissionService(new MissionRepositoryInMemory());
    }

    @Test
    void uneMissionValideEstCreeeAvecUnIdentifiant() {
        // When
        Mission mission = service.creerMission("Sauver Leia", 2, 10, List.of(13, 14));

        // Then
        assertEquals(new Mission(1L, "Sauver Leia", 2, 10, List.of(13, 14)), mission);
    }

    @Test
    void uneMissionCreeePeutEtreRetrouveeParSonIdentifiant() {
        // Given
        Mission creee = service.creerMission("Sauver Leia", 2, 10, List.of(13, 14));

        // When
        Mission retrouvee = service.trouverMission(creee.id());

        // Then
        assertEquals(creee, retrouvee);
    }

    @Test
    void uneMissionCreeeApparaitDansLaListe() {
        // Given
        Mission premiere = service.creerMission("Sauver Leia", 2, 10, List.of(13, 14));
        Mission seconde = service.creerMission("Détruire l'Étoile Noire", 2, 12, List.of(1));

        // When
        List<Mission> missions = service.listerMissions();

        // Then
        assertEquals(List.of(premiere, seconde), missions);
    }

    @Test
    void uneMissionInconnueEstIntrouvable() {
        var e = assertThrows(ElementIntrouvableException.class, () -> service.trouverMission(42));

        assertEquals("Mission introuvable : aucun élément avec l'identifiant 42", e.getMessage());
    }
}
