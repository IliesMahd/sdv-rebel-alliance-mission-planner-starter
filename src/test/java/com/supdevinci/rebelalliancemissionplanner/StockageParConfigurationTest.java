package com.supdevinci.rebelalliancemissionplanner;

import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepositoryFichier;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.service.MissionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Test d'intégration : la vraie application, démarrée, arrêtée puis redémarrée, avec pour seule différence
// la configuration du stockage. Le fichier est dans un dossier temporaire. Sans serveur web : on passe par le service.
class StockageParConfigurationTest {

    private static final int ALDERAAN = 2;
    private static final int MILLENNIUM_FALCON = 10;
    private static final int CHEWBACCA = 13;
    private static final int HAN = 14;

    @TempDir
    private Path dossierTemporaire;

    private ConfigurableApplicationContext demarrer(String stockage, Path fichier) {
        return new SpringApplicationBuilder(RebelAllianceMissionPlannerApplication.class)
                .web(WebApplicationType.NONE)
                // Arguments de ligne de commande : ils l'emportent sur application.yml (properties() ne serait qu'un défaut).
                .run("--mission-planner.missions.stockage=" + stockage,
                        "--mission-planner.missions.fichier=" + fichier);
    }

    @Test
    void enModeFichierLesMissionsEtR3SurviventAuRedemarrage() {
        Path fichier = dossierTemporaire.resolve("donnees/missions.json");

        try (ConfigurableApplicationContext application = demarrer("fichier", fichier)) {
            assertThat(application.getBean(MissionRepository.class)).isInstanceOf(MissionRepositoryFichier.class);
            application.getBean(MissionService.class).creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA));
        }
        assertTrue(Files.exists(fichier));

        try (ConfigurableApplicationContext application = demarrer("fichier", fichier)) {
            MissionService service = application.getBean(MissionService.class);

            assertEquals(List.of("Sauver Leia"), service.listerMissions().stream().map(mission -> mission.nom()).toList());
            // R3 : le Millennium Falcon, engagé avant le redémarrage, l'est encore après.
            assertThrows(VaisseauDejaEngageException.class,
                    () -> service.creerMission("Fuir Hoth", ALDERAAN, MILLENNIUM_FALCON, List.of(HAN)));
        }
    }

    @Test
    void enModeMemoireLesMissionsSontPerduesAuRedemarrageEtAucunFichierNEstEcrit() {
        Path fichier = dossierTemporaire.resolve("donnees/missions.json");

        try (ConfigurableApplicationContext application = demarrer("memoire", fichier)) {
            assertThat(application.getBean(MissionRepository.class)).isInstanceOf(MissionRepositoryInMemory.class);
            application.getBean(MissionService.class).creerMission("Sauver Leia", ALDERAAN, MILLENNIUM_FALCON, List.of(CHEWBACCA));
        }

        try (ConfigurableApplicationContext application = demarrer("memoire", fichier)) {
            assertTrue(application.getBean(MissionService.class).listerMissions().isEmpty());
        }
        assertFalse(Files.exists(fichier));
    }
}
