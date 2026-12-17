package com.supdevinci.rebelalliancemissionplanner.api.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.service.CatalogueService;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tranche web : seul CatalogueController est chargé (avec Jackson et le gestionnaire d'erreurs).
// Le service est un mock : on vérifie la traduction HTTP ↔ JSON, pas le contenu du catalogue.
@WebMvcTest(CatalogueController.class)
class CatalogueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogueService catalogueService;

    @Test
    void getVaisseauxRenvoieLesVaisseauxDuService() throws Exception {
        when(catalogueService.listerVaisseaux()).thenReturn(List.of(
                new Vaisseau(10, "Millennium Falcon", 6),
                new Vaisseau(12, "X-wing", 0)));

        mockMvc.perform(get("/v1/vaisseaux"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.vaisseaux", hasSize(2)))
                .andExpect(jsonPath("$.vaisseaux[0].id").value(10))
                .andExpect(jsonPath("$.vaisseaux[0].nom").value("Millennium Falcon"))
                .andExpect(jsonPath("$.vaisseaux[0].capacitePassagers").value(6))
                .andExpect(jsonPath("$.vaisseaux[1].nom").value("X-wing"));
    }

    @Test
    void getPlanetesRenvoieLesPlanetesDuService() throws Exception {
        when(catalogueService.listerPlanetes()).thenReturn(List.of(new Planete(2, "Alderaan")));

        mockMvc.perform(get("/v1/planetes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planetes", hasSize(1)))
                .andExpect(jsonPath("$.planetes[0].id").value(2))
                .andExpect(jsonPath("$.planetes[0].nom").value("Alderaan"));
    }

    @Test
    void getPersonnagesRenvoieLesPersonnagesDuService() throws Exception {
        when(catalogueService.listerPersonnages()).thenReturn(List.of(
                new Personnage(13, "Chewbacca"),
                new Personnage(14, "Han Solo")));

        mockMvc.perform(get("/v1/personnages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.personnages", hasSize(2)))
                .andExpect(jsonPath("$.personnages[1].id").value(14))
                .andExpect(jsonPath("$.personnages[1].nom").value("Han Solo"));
    }

    @Test
    void unCatalogueVideRenvoieUneListeVide() throws Exception {
        when(catalogueService.listerVaisseaux()).thenReturn(List.of());

        mockMvc.perform(get("/v1/vaisseaux"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaisseaux", hasSize(0)));
    }

    @Test
    void uneRouteSansVersionNExistePas() throws Exception {
        mockMvc.perform(get("/vaisseaux"))
                .andExpect(status().isNotFound());
    }
}
