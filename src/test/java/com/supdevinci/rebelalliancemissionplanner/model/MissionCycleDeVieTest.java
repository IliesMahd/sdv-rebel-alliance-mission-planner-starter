package com.supdevinci.rebelalliancemissionplanner.model;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// R5 : une mission créée est planifiée ; elle peut être terminée, une seule fois.
class MissionCycleDeVieTest {

    private final Mission planifiee = new Mission(1L, "Sauver Leia", 2, 10, List.of(13, 14));

    @Test
    void uneNouvelleMissionEstPlanifieeEtActive() {
        assertAll(
                () -> assertEquals(StatutMission.PLANIFIEE, planifiee.statut()),
                () -> assertTrue(planifiee.estActive()));
    }

    @Test
    void terminerRenvoieLaMemeMissionAuStatutTermineeEtNonActive() {
        Mission terminee = planifiee.terminer();

        assertAll(
                () -> assertEquals(new Mission(1L, "Sauver Leia", 2, 10, List.of(13, 14), StatutMission.TERMINEE), terminee),
                () -> assertFalse(terminee.estActive()));
    }

    @Test
    void terminerNeModifiePasLaMissionDOrigine() {
        planifiee.terminer();

        assertEquals(StatutMission.PLANIFIEE, planifiee.statut());
    }

    @Test
    void uneMissionTermineeNePeutPasEtreTermineeUneSecondeFois() {
        Mission terminee = planifiee.terminer();

        var e = assertThrows(IllegalStateException.class, terminee::terminer);
        assertEquals("La mission « Sauver Leia » (1) est déjà terminée", e.getMessage());
    }

    @Test
    void avecIdConserveLeStatut() {
        Mission terminee = new Mission(null, "Sauver Leia", 2, 10, List.of(13), StatutMission.TERMINEE);

        assertEquals(StatutMission.TERMINEE, terminee.avecId(7L).statut());
    }

    @Test
    void uneMissionSansStatutEstRefusee() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> new Mission(1L, "Sauver Leia", 2, 10, List.of(13), null));
        assertEquals("Le statut de la mission est obligatoire", e.getMessage());
    }
}
