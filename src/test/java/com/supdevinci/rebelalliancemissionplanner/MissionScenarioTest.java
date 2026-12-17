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

// Test d'intégration : toute l'application avec ses vrais beans (contrôleur, service, stockage, catalogue).
// Il vérifie l'assemblage des couches ; le détail de chaque couche est testé ailleurs, plus vite.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class MissionScenarioTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions creer(String corps) throws Exception {
        return mockMvc.perform(post("/v1/missions").contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    @Test
    void creerConsulterListerPuisRefuserUnVaisseauDejaEngage() throws Exception {
        // 1. Création : 201, et l'adresse de la nouvelle mission dans Location.
        String adresse = creer("""
                {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        // 2. L'adresse renvoyée permet de consulter la mission, avec les noms tirés du vrai catalogue.
        mockMvc.perform(get(adresse))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Sauver Leia"))
                .andExpect(jsonPath("$.planete.nom").value("Alderaan"))
                .andExpect(jsonPath("$.vaisseau.nom").value("Millennium Falcon"))
                .andExpect(jsonPath("$.equipage[0].nom").value("Chewbacca"));

        // 3. Le même vaisseau ne peut pas partir sur une seconde mission (R3, vraie règle du vrai service).
        creer("""
                {"nom":"Fuir Hoth","planeteId":4,"vaisseauId":10,"equipageIds":[5]}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Vaisseau déjà engagé"));

        // 4. La mission refusée n'a pas été enregistrée.
        mockMvc.perform(get("/v1/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missions", hasSize(1)))
                .andExpect(jsonPath("$.missions[0].nom").value("Sauver Leia"));
    }
}
