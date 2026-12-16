package com.supdevinci.rebelalliancemissionplanner.service;

import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.PersonnageRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.PlaneteRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepositoryInMemory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Tests unitaires : pas de Spring, le service reçoit ses dépendances par un simple new.
// Catalogue du starter utilisé : planètes 1 à 4 ; vaisseaux 10 (Millennium Falcon, 6 passagers),
// 12 (X-wing, 0 passager), 17 (Rebel transport, 90 passagers) ; personnages 1, 5, 9, 13, 14, 18, 19, 25, 31.
class MissionServiceTest {

    private static final int ALDERAAN = 2;
    private static final int MILLENNIUM_FALCON = 10;
    private static final int X_WING = 12;
    private static final int LUKE = 1;
    private static final int CHEWBACCA = 13;
    private static final int HAN = 14;

    private MissionService service;

    @BeforeEach
    void preparer() {
        service = new MissionService(
                new MissionRepositoryInMemory(),
                new PlaneteRepositoryInMemory(),
                new VaisseauRepositoryInMemory(),
                new PersonnageRepositoryInMemory());
    }

    @Nested
    class CreerRetrouverLister {

        @Test
        void uneMissionValideEstCreeeAvecUnIdentifiant() {
            // When
            Mission mission = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));

            // Then
            assertEquals(new Mission(1L, "Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN)), mission);
        }

        @Test
        void uneMissionCreeePeutEtreRetrouveeParSonIdentifiant() {
            // Given
            Mission creee = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));

            // When
            Mission retrouvee = service.trouverMission(creee.id());

            // Then
            assertEquals(creee, retrouvee);
        }

        @Test
        void uneMissionCreeeApparaitDansLaListe() {
            // Given
            Mission premiere = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));
            Mission seconde = service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE));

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

    @Nested
    class R1ElementsDuCatalogue {

        @Test
        void unePlaneteInconnueEstRefusee() {
            var e = assertThrows(ElementIntrouvableException.class,
                    () -> service.creerMission("Sauver Leia", 99, MILLENNIUM_FALCON, List.of(CHEWBACCA)));

            assertEquals("Planète introuvable : aucun élément avec l'identifiant 99", e.getMessage());
            assertTrue(service.listerMissions().isEmpty());
        }

        @Test
        void unVaisseauInconnuEstRefuse() {
            var e = assertThrows(ElementIntrouvableException.class,
                    () -> service.creerMission("Sauver Leia", ALDERAAN, 999, List.of(CHEWBACCA)));

            assertEquals("Vaisseau introuvable : aucun élément avec l'identifiant 999", e.getMessage());
            assertTrue(service.listerMissions().isEmpty());
        }

        @Test
        void unPersonnageInconnuDansLEquipageEstRefuse() {
            var e = assertThrows(ElementIntrouvableException.class,
                    () -> service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, 77, HAN)));

            assertEquals("Personnage introuvable : aucun élément avec l'identifiant 77", e.getMessage());
            assertTrue(service.listerMissions().isEmpty());
        }
    }
}
