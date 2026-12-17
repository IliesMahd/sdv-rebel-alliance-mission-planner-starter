package com.supdevinci.rebelalliancemissionplanner.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// MockMvc simule des requêtes HTTP sur l'application complète, sans ouvrir de vrai port réseau.
@SpringBootTest
@AutoConfigureMockMvc
class CatalogueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getVaisseauxRenvoieLaListeDesVaisseaux() throws Exception {
        mockMvc.perform(get("/v1/vaisseaux"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.vaisseaux", hasSize(4)))
                .andExpect(jsonPath("$.vaisseaux[?(@.id == 10)].nom").value("Millennium Falcon"))
                .andExpect(jsonPath("$.vaisseaux[?(@.id == 10)].capacitePassagers").value(6));
    }

    @Test
    void getPlanetesRenvoieLaListeDesPlanetes() throws Exception {
        mockMvc.perform(get("/v1/planetes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planetes", hasSize(4)))
                .andExpect(jsonPath("$.planetes[?(@.id == 2)].nom").value("Alderaan"));
    }

    @Test
    void getPersonnagesRenvoieLaListeDesPersonnages() throws Exception {
        mockMvc.perform(get("/v1/personnages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.personnages", hasSize(9)))
                .andExpect(jsonPath("$.personnages[?(@.id == 13)].nom").value("Chewbacca"));
    }

    @Test
    void uneRouteSansVersionNExistePas() throws Exception {
        mockMvc.perform(get("/vaisseaux"))
                .andExpect(status().isNotFound());
    }
}
