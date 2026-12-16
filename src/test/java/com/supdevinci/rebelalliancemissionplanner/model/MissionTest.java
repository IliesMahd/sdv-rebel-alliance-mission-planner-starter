package com.supdevinci.rebelalliancemissionplanner.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissionTest {

    @Test
    void uneMissionValideConserveSesDonnees() {
        // When
        Mission mission = new Mission(null, "Sauver Leia", 2, 10, List.of(13, 14));

        // Then
        assertAll(
                () -> assertNull(mission.id()),
                () -> assertEquals("Sauver Leia", mission.nom()),
                () -> assertEquals(2, mission.planeteId()),
                () -> assertEquals(10, mission.vaisseauId()),
                () -> assertEquals(List.of(13, 14), mission.equipageIds()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void unNomVideEstRefuse(String nom) {
        var e = assertThrows(IllegalArgumentException.class,
                () -> new Mission(null, nom, 2, 10, List.of(13)));

        assertTrue(e.getMessage().contains("nom"));
    }

    @Test
    void unEquipageVideEstRefuse() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> new Mission(null, "Sauver Leia", 2, 10, List.of()));

        assertTrue(e.getMessage().contains("Sauver Leia"));
    }

    @Test
    void unEquipageNullEstRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> new Mission(null, "Sauver Leia", 2, 10, null));
    }

    @Test
    void modifierLaListeFournieNeModifiePasLaMission() {
        // Given
        List<Integer> equipage = new ArrayList<>(List.of(13, 14));
        Mission mission = new Mission(null, "Sauver Leia", 2, 10, equipage);

        // When
        equipage.add(25);

        // Then
        assertEquals(List.of(13, 14), mission.equipageIds());
    }

    @Test
    void lEquipageDUneMissionNEstPasModifiable() {
        Mission mission = new Mission(null, "Sauver Leia", 2, 10, new ArrayList<>(List.of(13, 14)));

        assertThrows(UnsupportedOperationException.class, () -> mission.equipageIds().add(25));
    }

    @Test
    void avecIdAttribueLIdentifiantSansChangerLeReste() {
        // Given
        Mission mission = new Mission(null, "Sauver Leia", 2, 10, List.of(13, 14));

        // When
        Mission enregistree = mission.avecId(1L);

        // Then
        assertAll(
                () -> assertEquals(1L, enregistree.id()),
                () -> assertEquals(new Mission(1L, "Sauver Leia", 2, 10, List.of(13, 14)), enregistree),
                () -> assertNull(mission.id()));
    }
}
