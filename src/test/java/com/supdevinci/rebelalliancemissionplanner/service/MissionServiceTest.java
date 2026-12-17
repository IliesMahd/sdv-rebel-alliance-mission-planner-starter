package com.supdevinci.rebelalliancemissionplanner.service;

import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.exception.EquipageTropNombreuxException;
import com.supdevinci.rebelalliancemissionplanner.exception.LimiteMissionsEnCoursException;
import com.supdevinci.rebelalliancemissionplanner.exception.MissionDejaTermineeException;
import com.supdevinci.rebelalliancemissionplanner.exception.ReferenceInconnueException;
import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.MissionDetaillee;
import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.StatutMission;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.PersonnageRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.PlaneteRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepositoryInMemory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Tests unitaires : pas de Spring, le service reçoit ses dépendances par un simple new.
// Catalogue du starter utilisé : planètes 1 à 4 ; vaisseaux 10 (Millennium Falcon, 6 passagers),
// 12 (X-wing, 0 passager), 17 (Rebel transport, 90 passagers), 9 (Death Star) ; personnages 1, 5, 9, 13, 14, 18, 19, 25, 31.
class MissionServiceTest {

    private static final int ALDERAAN = 2;
    private static final int MILLENNIUM_FALCON = 10;
    private static final int X_WING = 12;
    private static final int REBEL_TRANSPORT = 17;
    private static final int DEATH_STAR = 9;
    private static final int LUKE = 1;
    private static final int LEIA = 5;
    private static final int BIGGS = 9;
    private static final int CHEWBACCA = 13;
    private static final int HAN = 14;
    private static final int WEDGE = 18;
    private static final int PORKINS = 19;
    private static final int LANDO = 25;
    private static final int LIMITE_MISSIONS_EN_COURS = 4;

    private MissionService service;

    @BeforeEach
    void preparer() {
        service = serviceAvecLimite(LIMITE_MISSIONS_EN_COURS);
    }

    private static MissionService serviceAvecLimite(int limiteMissionsEnCours) {
        return new MissionService(
                new MissionRepositoryInMemory(),
                new PlaneteRepositoryInMemory(),
                new VaisseauRepositoryInMemory(),
                new PersonnageRepositoryInMemory(),
                limiteMissionsEnCours);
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
    class ConsultationAvecLesNoms {

        @Test
        void consulterUneMissionFournitLesElementsDuCatalogue() {
            // Given
            Mission creee = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));

            // When
            MissionDetaillee detail = service.consulterMission(creee.id());

            // Then
            assertEquals(new MissionDetaillee(creee,
                            new Planete(ALDERAAN, "Alderaan"),
                            new Vaisseau(MILLENNIUM_FALCON, "Millennium Falcon", 6),
                            List.of(new Personnage(CHEWBACCA, "Chewbacca"), new Personnage(HAN, "Han Solo"))),
                    detail);
        }

        @Test
        void consulterLesMissionsLesDetailleToutesDansLOrdre() {
            Mission premiere = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA));
            Mission seconde = service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE));

            List<MissionDetaillee> details = service.consulterMissions();

            assertEquals(List.of(premiere, seconde), details.stream().map(MissionDetaillee::mission).toList());
            assertEquals("X-wing", details.get(1).vaisseau().nom());
        }

        @Test
        void consulterUneMissionInconnueEstRefuse() {
            assertThrows(ElementIntrouvableException.class, () -> service.consulterMission(42));
        }
    }

    @Nested
    class R1ElementsDuCatalogue {

        @Test
        void unePlaneteInconnueEstRefusee() {
            var e = assertThrows(ReferenceInconnueException.class,
                    () -> service.creerMission("Sauver Leia", 99, MILLENNIUM_FALCON, List.of(CHEWBACCA)));

            assertEquals("La mission désigne un élément qui n'existe pas : Planète 99", e.getMessage());
            assertTrue(service.listerMissions().isEmpty());
        }

        @Test
        void unVaisseauInconnuEstRefuse() {
            var e = assertThrows(ReferenceInconnueException.class,
                    () -> service.creerMission("Sauver Leia", ALDERAAN, 999, List.of(CHEWBACCA)));

            assertEquals("La mission désigne un élément qui n'existe pas : Vaisseau 999", e.getMessage());
            assertTrue(service.listerMissions().isEmpty());
        }

        @Test
        void unPersonnageInconnuDansLEquipageEstRefuse() {
            var e = assertThrows(ReferenceInconnueException.class,
                    () -> service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, 77, HAN)));

            assertEquals("La mission désigne un élément qui n'existe pas : Personnage 77", e.getMessage());
            assertTrue(service.listerMissions().isEmpty());
        }
    }

    @Nested
    class R2CapaciteDuVaisseau {

        @Test
        void unEquipageDeCapacitePlusUnEstAccepte() {
            // Millennium Falcon : 6 passagers + 1 pilote = 7 personnes
            List<Integer> septPersonnes = List.of(LUKE, LEIA, BIGGS, CHEWBACCA, HAN, WEDGE, PORKINS);

            Mission mission = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, septPersonnes);

            assertEquals(septPersonnes, mission.equipageIds());
        }

        @Test
        void unEquipageDeCapacitePlusDeuxEstRefuse() {
            List<Integer> huitPersonnes = List.of(LUKE, LEIA, BIGGS, CHEWBACCA, HAN, WEDGE, PORKINS, LANDO);

            var e = assertThrows(EquipageTropNombreuxException.class,
                    () -> service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, huitPersonnes));

            assertEquals("Équipage trop nombreux pour le vaisseau Millennium Falcon (10) : 8 personnes pour 1 pilote et 6 passager(s)",
                    e.getMessage());
            assertTrue(service.listerMissions().isEmpty());
        }

        @Test
        void unXWingAccepteSonPiloteSeul() {
            Mission mission = service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE));

            assertEquals(List.of(LUKE), mission.equipageIds());
        }

        @Test
        void unXWingRefuseUnPassager() {
            var e = assertThrows(EquipageTropNombreuxException.class,
                    () -> service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE, BIGGS)));

            assertEquals("Équipage trop nombreux pour le vaisseau X-wing (12) : 2 personnes pour 1 pilote et 0 passager(s)",
                    e.getMessage());
        }
    }

    @Nested
    class R3UnVaisseauParMission {

        @Test
        void unVaisseauDejaEngageEstRefusePourUneSecondeMission() {
            // Given
            Mission premiere = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));

            // When
            var e = assertThrows(VaisseauDejaEngageException.class,
                    () -> service.creerMission("Livrer des plans", ALDERAAN, MILLENNIUM_FALCON, List.of(LANDO)));

            // Then
            assertEquals("Le vaisseau Millennium Falcon (10) est déjà engagé sur la mission « Sauver Leia » (1)",
                    e.getMessage());
            assertEquals(List.of(premiere), service.listerMissions());
        }

        @Test
        void deuxMissionsSurDesVaisseauxDifferentsSontAcceptees() {
            service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));
            service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE));

            assertEquals(2, service.listerMissions().size());
        }
    }

    @Nested
    class R5TerminerUneMission {

        @Test
        void terminerUneMissionLaPasseAuStatutTermineeEtLEnregistre() {
            Mission creee = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));

            Mission terminee = service.terminerMission(creee.id());

            assertEquals(StatutMission.TERMINEE, terminee.statut());
            assertEquals(terminee, service.trouverMission(creee.id()));
        }

        @Test
        void uneMissionDejaTermineeNePeutPasEtreTermineeUneSecondeFois() {
            Mission creee = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));
            service.terminerMission(creee.id());

            var e = assertThrows(MissionDejaTermineeException.class, () -> service.terminerMission(creee.id()));

            assertEquals("La mission « Sauver Leia » (1) est déjà terminée", e.getMessage());
        }

        @Test
        void terminerUneMissionInconnueEstRefuse() {
            assertThrows(ElementIntrouvableException.class, () -> service.terminerMission(42));
        }

        @Test
        void uneMissionTermineeLibereSonVaisseau() {
            Mission premiere = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));
            service.terminerMission(premiere.id());

            Mission seconde = service.creerMission("Livrer des plans", ALDERAAN, MILLENNIUM_FALCON, List.of(LANDO));

            assertEquals(2L, seconde.id());
            assertEquals(StatutMission.PLANIFIEE, seconde.statut());
        }

        @Test
        void unVaisseauResteEngageTantQueSaMissionActiveNEstPasTerminee() {
            // Le vaisseau a une mission terminée ET une mission active : c'est l'active qui bloque.
            Mission premiere = service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA));
            service.terminerMission(premiere.id());
            service.creerMission("Livrer des plans", ALDERAAN, MILLENNIUM_FALCON, List.of(LANDO));

            var e = assertThrows(VaisseauDejaEngageException.class,
                    () -> service.creerMission("Fuir Hoth", ALDERAAN, MILLENNIUM_FALCON, List.of(HAN)));

            assertEquals("Le vaisseau Millennium Falcon (10) est déjà engagé sur la mission « Livrer des plans » (2)",
                    e.getMessage());
        }
    }

    @Nested
    class R6LimiteDesMissionsEnCours {

        // Le catalogue n'a que 4 vaisseaux : on occupe les 4 pour atteindre la limite.
        private void creerQuatreMissions() {
            service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));
            service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE));
            service.creerMission("Évacuer Hoth", ALDERAAN, REBEL_TRANSPORT, List.of(LEIA));
            service.creerMission("Infiltrer l'Étoile Noire", ALDERAAN, DEATH_STAR, List.of(BIGGS));
        }

        @Test
        void laMissionDeTropEstRefuseeEnIndiquantLaLimite() {
            creerQuatreMissions();

            var e = assertThrows(LimiteMissionsEnCoursException.class,
                    () -> service.creerMission("Escorter le convoi", ALDERAAN, MILLENNIUM_FALCON, List.of(WEDGE)));

            assertEquals(4, e.limite());
            assertEquals("Limite atteinte : l'Alliance ne peut pas mener plus de 4 missions en cours à la fois",
                    e.getMessage());
            assertEquals(4, service.listerMissions().size());
        }

        @Test
        void uneMissionTermineeNeComptePlusDansLaLimite() {
            creerQuatreMissions();
            service.terminerMission(1);

            Mission cinquieme = service.creerMission("Escorter le convoi", ALDERAAN, MILLENNIUM_FALCON, List.of(WEDGE));

            assertEquals(5L, cinquieme.id());
            assertEquals(4, service.compterMissionsEnCours());
        }

        @Test
        void compterLesMissionsEnCoursIgnoreLesMissionsTerminees() {
            service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA));
            service.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE));
            service.terminerMission(1);

            assertEquals(1, service.compterMissionsEnCours());
        }

        @Test
        void laLimiteEstCelleRecueALaConstruction() {
            MissionService limiteAUne = serviceAvecLimite(1);
            limiteAUne.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA));

            assertEquals(1, limiteAUne.limiteMissionsEnCours());
            assertThrows(LimiteMissionsEnCoursException.class,
                    () -> limiteAUne.creerMission("Détruire l'Étoile Noire", ALDERAAN, X_WING, List.of(LUKE)));
        }

        @Test
        void uneLimiteNulleOuNegativeEstRefusee() {
            var e = assertThrows(IllegalArgumentException.class, () -> serviceAvecLimite(0));

            assertEquals("La limite de missions en cours doit être positive : 0", e.getMessage());
        }
    }

    @Nested
    @ExtendWith(OutputCaptureExtension.class)
    class Journalisation {

        @Test
        void uneMissionCreeeEstJournaliseeEnInfo(CapturedOutput sortie) {
            service.creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA, HAN));

            assertThat(sortie.getOut()).containsPattern(
                    "INFO .*Mission 1 « Sauver Leia » créée : vaisseau Millennium Falcon \\(10\\), 2 membre\\(s\\) d'équipage");
        }

        @Test
        void uneMissionRefuseeNEstPasJournaliseeParLeService(CapturedOutput sortie) {
            // Le refus est journalisé une seule fois, par le gestionnaire d'erreurs de l'API.
            assertThrows(ReferenceInconnueException.class,
                    () -> service.creerMission("Sauver Leia", 99, MILLENNIUM_FALCON, List.of(CHEWBACCA)));

            assertThat(sortie.getOut()).doesNotContainPattern("(INFO|WARN|ERROR) .*Sauver Leia");
        }
    }
}
