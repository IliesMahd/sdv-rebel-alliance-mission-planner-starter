package com.supdevinci.rebelalliancemissionplanner.exception;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class ExceptionsMetierTest {

    private final Vaisseau xWing = new Vaisseau(12, "X-wing", 0);
    private final Vaisseau faucon = new Vaisseau(10, "Millennium Falcon", 6);

    @Test
    void elementIntrouvableIndiqueLeTypeEtLIdentifiant() {
        var e = new ElementIntrouvableException("Planète", 99);

        assertEquals("Planète introuvable : aucun élément avec l'identifiant 99", e.getMessage());
    }

    @Test
    void referenceInconnueIndiqueLeTypeEtLIdentifiant() {
        var e = new ReferenceInconnueException("Vaisseau", 999);

        assertEquals("La mission désigne un élément qui n'existe pas : Vaisseau 999", e.getMessage());
    }

    @Test
    void equipageTropNombreuxIndiqueLeVaisseauEtLesValeurs() {
        var e = new EquipageTropNombreuxException(xWing, 2);

        assertEquals("Équipage trop nombreux pour le vaisseau X-wing (12) : 2 personnes pour 1 pilote et 0 passager(s)",
                e.getMessage());
    }

    @Test
    void vaisseauDejaEngageIndiqueLeVaisseauEtLaMissionEnCours() {
        var missionEnCours = new Mission(3L, "Sauver Leia", 2, 10, List.of(13, 14));

        var e = new VaisseauDejaEngageException(faucon, missionEnCours);

        assertEquals("Le vaisseau Millennium Falcon (10) est déjà engagé sur la mission « Sauver Leia » (3)",
                e.getMessage());
    }

    @Test
    void missionDejaTermineeIndiqueLaMission() {
        var e = new MissionDejaTermineeException(new Mission(3L, "Sauver Leia", 2, 10, List.of(13)));

        assertEquals("La mission « Sauver Leia » (3) est déjà terminée", e.getMessage());
    }

    @Test
    void limiteMissionsEnCoursIndiqueLaLimite() {
        var e = new LimiteMissionsEnCoursException(4);

        assertEquals(4, e.limite());
        assertEquals("Limite atteinte : l'Alliance ne peut pas mener plus de 4 missions en cours à la fois",
                e.getMessage());
    }

    @Test
    void toutesLesErreursMetierPartagentLeMemeAncetre() {
        var missionEnCours = new Mission(3L, "Sauver Leia", 2, 10, List.of(13));

        List<RuntimeException> erreurs = List.of(
                new ElementIntrouvableException("Mission", 42),
                new ReferenceInconnueException("Vaisseau", 999),
                new EquipageTropNombreuxException(xWing, 2),
                new VaisseauDejaEngageException(faucon, missionEnCours),
                new MissionDejaTermineeException(missionEnCours),
                new LimiteMissionsEnCoursException(4));

        erreurs.forEach(e -> assertInstanceOf(MissionPlannerException.class, e));
    }

    @Test
    void catalogueIndisponibleConserveLaCauseAvecUnMessageNeutre() {
        var cause = new IllegalStateException("https://swapi.dev/api/starships/10/ : Read timed out");

        var e = new CatalogueIndisponibleException("vaisseaux", cause);

        assertEquals("Le catalogue des vaisseaux est momentanément indisponible, réessayez plus tard", e.getMessage());
        assertSame(cause, e.getCause());
        assertInstanceOf(MissionPlannerException.class, e);
    }
}
