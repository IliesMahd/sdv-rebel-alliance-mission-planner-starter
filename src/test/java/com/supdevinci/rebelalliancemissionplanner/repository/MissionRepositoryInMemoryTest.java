package com.supdevinci.rebelalliancemissionplanner.repository;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.StatutMission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissionRepositoryInMemoryTest {

    private MissionRepository repository;

    @BeforeEach
    void preparer() {
        repository = new MissionRepositoryInMemory();
    }

    private static Mission nouvelleMission(String nom, int vaisseauId) {
        return new Mission(null, nom, 2, vaisseauId, List.of(13));
    }

    @Test
    void saveAttribueUnIdentifiantEtConserveLesDonnees() {
        // When
        Mission enregistree = repository.save(nouvelleMission("Sauver Leia", 10));

        // Then
        assertEquals(new Mission(1L, "Sauver Leia", 2, 10, List.of(13)), enregistree);
    }

    @Test
    void chaqueMissionRecoitUnIdentifiantDifferent() {
        Mission premiere = repository.save(nouvelleMission("Sauver Leia", 10));
        Mission seconde = repository.save(nouvelleMission("Détruire l'Étoile Noire", 12));

        assertEquals(1L, premiere.id());
        assertEquals(2L, seconde.id());
    }

    @Test
    void uneMissionDejaEnregistreeEstRefusee() {
        Mission enregistree = repository.save(nouvelleMission("Sauver Leia", 10));

        assertThrows(IllegalArgumentException.class, () -> repository.save(enregistree));
    }

    @Test
    void findByIdRetrouveUneMissionEnregistree() {
        Mission enregistree = repository.save(nouvelleMission("Sauver Leia", 10));

        assertEquals(Optional.of(enregistree), repository.findById(enregistree.id()));
    }

    @Test
    void findByIdRenvoieVidePourUnIdentifiantInconnu() {
        assertTrue(repository.findById(42).isEmpty());
    }

    @Test
    void findAllRenvoieUneListeVideAuDepart() {
        assertEquals(List.of(), repository.findAll());
    }

    @Test
    void findAllListeLesMissionsDansLOrdreDeCreation() {
        Mission premiere = repository.save(nouvelleMission("Sauver Leia", 10));
        Mission seconde = repository.save(nouvelleMission("Détruire l'Étoile Noire", 12));

        assertEquals(List.of(premiere, seconde), repository.findAll());
    }

    @Test
    void laListeRenvoyeeParFindAllNePermetPasDeModifierLeStockage() {
        repository.save(nouvelleMission("Sauver Leia", 10));

        List<Mission> missions = repository.findAll();

        assertThrows(UnsupportedOperationException.class, () -> missions.clear());
        assertEquals(1, repository.findAll().size());
    }

    // R5 : un vaisseau peut avoir plusieurs missions (les terminées l'ont libéré) ; le service choisit les actives.
    @Test
    void findByVaisseauIdRetrouveToutesLesMissionsDuVaisseau() {
        Mission premiere = repository.save(nouvelleMission("Sauver Leia", 10));
        repository.save(nouvelleMission("Détruire l'Étoile Noire", 12));
        Mission seconde = repository.save(nouvelleMission("Fuir Hoth", 10));

        assertEquals(List.of(premiere, seconde), repository.findByVaisseauId(10));
    }

    @Test
    void findByVaisseauIdRenvoieVideSiLeVaisseauEstLibre() {
        repository.save(nouvelleMission("Sauver Leia", 10));

        assertTrue(repository.findByVaisseauId(17).isEmpty());
    }

    @Test
    void updateRemplaceLaMissionEnregistree() {
        Mission enregistree = repository.save(nouvelleMission("Sauver Leia", 10));

        Mission terminee = repository.update(enregistree.terminer());

        assertEquals(Optional.of(terminee), repository.findById(enregistree.id()));
        assertEquals(StatutMission.TERMINEE, repository.findById(enregistree.id()).orElseThrow().statut());
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void updateRefuseUneMissionJamaisEnregistree() {
        assertThrows(IllegalArgumentException.class, () -> repository.update(nouvelleMission("Sauver Leia", 10)));
        assertThrows(IllegalArgumentException.class,
                () -> repository.update(new Mission(42L, "Inconnue", 2, 10, List.of(13))));
        assertTrue(repository.findAll().isEmpty());
    }
}
