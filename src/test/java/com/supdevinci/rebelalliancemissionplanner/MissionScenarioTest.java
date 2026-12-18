package com.supdevinci.rebelalliancemissionplanner;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Test d'intégration : toute l'application avec ses vrais beans (contrôleur, service, stockage, catalogue, configuration).
// Il vérifie l'assemblage des couches ; le détail de chaque couche est testé ailleurs, plus vite.
// Le stockage en mémoire vit dans le contexte Spring, partagé entre les tests : chaque scénario repart
// d'un contexte neuf (AFTER_EACH_TEST_METHOD) pour ne pas hériter des missions du précédent.
// Stockage en mémoire : un test n'écrit jamais dans le vrai fichier des missions (le stockage fichier a ses propres tests).
@SpringBootTest(properties = "mission-planner.missions.stockage=memoire")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class MissionScenarioTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions creer(String nom, int vaisseauId, int membreEquipage) throws Exception {
        return mockMvc.perform(post("/v1/missions").contentType(MediaType.APPLICATION_JSON).content("""
                {"nom":"%s","planeteId":2,"vaisseauId":%d,"equipageIds":[%d]}""".formatted(nom, vaisseauId, membreEquipage)));
    }

    @Test
    void creerTerminerPuisReengagerLeVaisseau() throws Exception {
        // 1. Consulter le catalogue.
        mockMvc.perform(get("/v1/vaisseaux"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaisseaux[?(@.id == 10)].nom").value("Millennium Falcon"));

        // 2. Créer une mission : 201, et son adresse dans Location.
        String adresse = creer("Sauver Leia", 10, 13)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PLANIFIEE"))
                .andReturn().getResponse().getHeader("Location");

        // 3. Tant qu'elle n'est pas terminée, le vaisseau est engagé (R3).
        creer("Fuir Hoth", 10, 5)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Vaisseau déjà engagé"));

        // 4. Terminer la mission (R5), une seule fois.
        mockMvc.perform(post(adresse + "/terminer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("TERMINEE"));
        mockMvc.perform(post(adresse + "/terminer"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Mission déjà terminée"));

        // 5. Le vaisseau libéré peut être réengagé sur une nouvelle mission.
        creer("Fuir Hoth", 10, 5)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vaisseau.nom").value("Millennium Falcon"));

        // 6. La liste montre les deux missions, et une seule en cours.
        mockMvc.perform(get("/v1/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missions", hasSize(2)))
                .andExpect(jsonPath("$.missions[0].statut").value("TERMINEE"))
                .andExpect(jsonPath("$.missions[1].statut").value("PLANIFIEE"))
                .andExpect(jsonPath("$.missionsEnCours").value(1))
                .andExpect(jsonPath("$.limiteMissionsEnCours").value(4));
    }

    @Test
    void laCinquiemeMissionEnCoursEstRefuseeAvecLaLimiteLueDansLaConfiguration() throws Exception {
        creer("Sauver Leia", 10, 13).andExpect(status().isCreated());
        creer("Détruire l'Étoile Noire", 12, 1).andExpect(status().isCreated());
        creer("Évacuer Hoth", 17, 5).andExpect(status().isCreated());
        creer("Infiltrer l'Étoile Noire", 9, 9).andExpect(status().isCreated());

        creer("Escorter le convoi", 10, 18)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Limite de missions atteinte"))
                .andExpect(jsonPath("$.limite").value(4));

        // Terminer une mission libère une place.
        mockMvc.perform(post("/v1/missions/1/terminer")).andExpect(status().isOk());
        creer("Escorter le convoi", 10, 18).andExpect(status().isCreated());
    }
}
