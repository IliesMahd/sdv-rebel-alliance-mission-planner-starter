package com.supdevinci.rebelalliancemissionplanner.api.error;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.supdevinci.rebelalliancemissionplanner.service.MissionService;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Chaque erreur sort au format ProblemDetail (RFC 9457), avec le code HTTP qui correspond à sa cause.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class GestionnaireErreursTest {

    @Autowired
    private MockMvc mockMvc;

    // Le vrai service, que l'on peut faire échouer à la demande pour simuler un bug (test du 500).
    @MockitoSpyBean
    private MissionService missionService;

    private ResultActions creer(String corps) throws Exception {
        return mockMvc.perform(post("/v1/missions").contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static ResultActions estUnProbleme(ResultActions reponse, int status) throws Exception {
        return reponse
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status));
    }

    @Test
    void uneMissionInconnueRenvoie404() throws Exception {
        estUnProbleme(mockMvc.perform(get("/v1/missions/99")), 404)
                .andExpect(jsonPath("$.title").value("Élément introuvable"))
                .andExpect(jsonPath("$.detail").value("Mission introuvable : aucun élément avec l'identifiant 99"))
                .andExpect(jsonPath("$.instance").value("/v1/missions/99"));
    }

    @Test
    void uneReferenceInconnueDansLaDemandeRenvoie422() throws Exception {
        estUnProbleme(creer("""
                {"nom":"Sauver Leia","planeteId":999,"vaisseauId":10,"equipageIds":[13]}"""), 422)
                .andExpect(jsonPath("$.title").value("Référence inconnue"))
                .andExpect(jsonPath("$.detail").value("La mission désigne un élément qui n'existe pas : Planète 999"));
    }

    @Test
    void unEquipageTropNombreuxRenvoie422() throws Exception {
        estUnProbleme(creer("""
                {"nom":"Escorte","planeteId":3,"vaisseauId":12,"equipageIds":[1,9]}"""), 422)
                .andExpect(jsonPath("$.title").value("Équipage trop nombreux"))
                .andExpect(jsonPath("$.detail").value(
                        "Équipage trop nombreux pour le vaisseau X-wing (12) : 2 personnes pour 1 pilote et 0 passager(s)"));
    }

    @Test
    void unVaisseauDejaEngageRenvoie409() throws Exception {
        creer("""
                {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}""")
                .andExpect(status().isCreated());

        estUnProbleme(creer("""
                {"nom":"Fuir Hoth","planeteId":4,"vaisseauId":10,"equipageIds":[5]}"""), 409)
                .andExpect(jsonPath("$.title").value("Vaisseau déjà engagé"))
                .andExpect(jsonPath("$.detail").value(
                        "Le vaisseau Millennium Falcon (10) est déjà engagé sur la mission « Sauver Leia » (1)"));
    }

    @Test
    void uneErreurInattendueRenvoie500SansRienDivulguer() throws Exception {
        doThrow(new IllegalStateException("connexion à la base secrète impossible"))
                .when(missionService).consulterMissions();

        estUnProbleme(mockMvc.perform(get("/v1/missions")), 500)
                .andExpect(jsonPath("$.title").value("Erreur interne"))
                .andExpect(jsonPath("$.detail").value("Une erreur inattendue est survenue"))
                .andExpect(content().string(not(containsString("secrète"))));
    }

    @Test
    void lesErreursGereesParSpringOntLeMemeFormat() throws Exception {
        estUnProbleme(mockMvc.perform(get("/v1/inconnue")), 404)
                .andExpect(jsonPath("$.instance").value("/v1/inconnue"));
        estUnProbleme(mockMvc.perform(get("/v1/missions/abc")), 400)
                .andExpect(jsonPath("$.instance").value("/v1/missions/abc"));
    }
}
