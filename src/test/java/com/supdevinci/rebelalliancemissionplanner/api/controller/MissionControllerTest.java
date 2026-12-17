package com.supdevinci.rebelalliancemissionplanner.api.controller;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Le stockage en mémoire est un bean partagé : on repart d'une application neuve après chaque test,
// pour que les missions créées par un test ne gênent pas les autres (identifiants, règle R3).
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class MissionControllerTest {

    private static final String SAUVER_LEIA = """
            {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}""";

    private static final String DETRUIRE_L_ETOILE_NOIRE = """
            {"nom":"Détruire l'Étoile Noire","planeteId":3,"vaisseauId":12,"equipageIds":[1]}""";

    @Autowired
    private MockMvc mockMvc;

    private ResultActions creer(String corps) throws Exception {
        return mockMvc.perform(post("/v1/missions").contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    @Test
    void creerUneMissionRenvoie201AvecSonAdresseDansLocation() throws Exception {
        creer(SAUVER_LEIA)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/v1/missions/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nom").value("Sauver Leia"));
    }

    @Test
    void lAdresseRenvoyeeParLaCreationPermetDeRetrouverLaMission() throws Exception {
        String adresse = creer(SAUVER_LEIA).andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(adresse))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Sauver Leia"));
    }

    @Test
    void consulterUneMissionRenvoieLesNomsDuCatalogue() throws Exception {
        creer(SAUVER_LEIA);

        mockMvc.perform(get("/v1/missions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.planete.nom").value("Alderaan"))
                .andExpect(jsonPath("$.vaisseau.nom").value("Millennium Falcon"))
                .andExpect(jsonPath("$.equipage[0].nom").value("Chewbacca"))
                .andExpect(jsonPath("$.equipage[1].nom").value("Han Solo"));
    }

    @Test
    void listerLesMissionsRenvoieUnObjetQuiContientLaListe() throws Exception {
        creer(SAUVER_LEIA);
        creer(DETRUIRE_L_ETOILE_NOIRE);

        mockMvc.perform(get("/v1/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missions", hasSize(2)))
                .andExpect(jsonPath("$.missions[0].nom").value("Sauver Leia"))
                .andExpect(jsonPath("$.missions[1].vaisseau.nom").value("X-wing"));
    }

    @Test
    void sansMissionLaListeEstVide() throws Exception {
        mockMvc.perform(get("/v1/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missions", hasSize(0)));
    }
}
