package com.supdevinci.rebelalliancemissionplanner.repository;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.StatutMission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Tests unitaires du stockage fichier, toujours dans un dossier temporaire (@TempDir) : jamais sur le vrai fichier.
// « Redémarrer » = créer un nouveau repository sur le même fichier, comme le fait Spring au lancement.
class MissionRepositoryFichierTest {

    @TempDir
    private Path dossierTemporaire;

    private Path fichier;

    @BeforeEach
    void preparer() {
        // Un sous-dossier qui n'existe pas encore : le stockage doit le créer lui-même.
        fichier = dossierTemporaire.resolve("donnees").resolve("missions.json");
    }

    private MissionRepository demarrer() {
        return new MissionRepositoryFichier(fichier);
    }

    private static Mission nouvelleMission(String nom, int vaisseauId) {
        return new Mission(null, nom, 2, vaisseauId, List.of(13, 14));
    }

    @Test
    void sansFichierLeStockageDemarreVideSansCreerLeFichier() {
        MissionRepository repository = demarrer();

        assertEquals(List.of(), repository.findAll());
        assertFalse(Files.exists(fichier));
    }

    @Test
    void laPremiereEcritureCreeLeDossierEtLeFichier() {
        MissionRepository repository = demarrer();

        repository.save(nouvelleMission("Sauver Leia", 10));

        assertTrue(Files.exists(fichier));
    }

    @Test
    void lesMissionsSontToujoursLaApresUnRedemarrage() {
        // Given
        MissionRepository avant = demarrer();
        Mission premiere = avant.save(nouvelleMission("Sauver Leia", 10));
        Mission seconde = avant.save(nouvelleMission("Détruire l'Étoile Noire", 12));

        // When
        MissionRepository apres = demarrer();

        // Then : mêmes missions, mêmes identifiants, même ordre.
        assertEquals(List.of(premiere, seconde), apres.findAll());
        assertEquals(Optional.of(seconde), apres.findById(2));
    }

    @Test
    void uneMissionTermineeLeResteApresUnRedemarrage() {
        MissionRepository avant = demarrer();
        Mission mission = avant.save(nouvelleMission("Sauver Leia", 10));
        avant.update(mission.terminer());

        MissionRepository apres = demarrer();

        assertEquals(StatutMission.TERMINEE, apres.findById(mission.id()).orElseThrow().statut());
    }

    // R3 après redémarrage : le service s'appuie sur findByVaisseauId, qui doit voir les missions relues.
    @Test
    void lesMissionsDUnVaisseauSontRetrouveesApresUnRedemarrage() {
        MissionRepository avant = demarrer();
        Mission mission = avant.save(nouvelleMission("Sauver Leia", 10));
        avant.save(nouvelleMission("Détruire l'Étoile Noire", 12));

        MissionRepository apres = demarrer();

        assertEquals(List.of(mission), apres.findByVaisseauId(10));
    }

    @Test
    void lesIdentifiantsReprennentApresLePlusGrandApresUnRedemarrage() {
        MissionRepository avant = demarrer();
        avant.save(nouvelleMission("Sauver Leia", 10));
        avant.save(nouvelleMission("Détruire l'Étoile Noire", 12));

        Mission nouvelle = demarrer().save(nouvelleMission("Fuir Hoth", 17));

        assertEquals(3L, nouvelle.id());
    }

    @Test
    void leFichierSuitLeFormatDocumenteDansLeReadme() throws Exception {
        demarrer().save(nouvelleMission("Sauver Leia", 10));

        String json = Files.readString(fichier);

        assertThat(json).contains("\"missions\"", "\"id\" : 1", "\"nom\" : \"Sauver Leia\"", "\"planeteId\" : 2",
                "\"vaisseauId\" : 10", "\"equipageIds\" : [ 13, 14 ]", "\"statut\" : \"PLANIFIEE\"");
    }

    @Test
    void unFichierEcritALaMainEstRelu() throws Exception {
        Files.createDirectories(fichier.getParent());
        Files.writeString(fichier, """
                {"missions":[{"id":7,"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13],"statut":"TERMINEE"}]}""");

        MissionRepository repository = demarrer();

        assertEquals(List.of(new Mission(7L, "Sauver Leia", 2, 10, List.of(13), StatutMission.TERMINEE)), repository.findAll());
        assertEquals(8L, repository.save(nouvelleMission("Fuir Hoth", 10)).id());
    }

    @Test
    void uneMissionDejaEnregistreeEstRefusee() {
        MissionRepository repository = demarrer();
        Mission enregistree = repository.save(nouvelleMission("Sauver Leia", 10));

        assertThrows(IllegalArgumentException.class, () -> repository.save(enregistree));
    }

    @Test
    void updateRefuseUneMissionJamaisEnregistreeEtNEcritRien() {
        MissionRepository repository = demarrer();

        assertThrows(IllegalArgumentException.class,
                () -> repository.update(new Mission(42L, "Inconnue", 2, 10, List.of(13))));
        assertFalse(Files.exists(fichier));
    }

    @Test
    void laListeRenvoyeeParFindAllNePermetPasDeModifierLeStockage() {
        MissionRepository repository = demarrer();
        repository.save(nouvelleMission("Sauver Leia", 10));

        List<Mission> missions = repository.findAll();

        assertThrows(UnsupportedOperationException.class, missions::clear);
        assertEquals(1, demarrer().findAll().size());
    }
}
