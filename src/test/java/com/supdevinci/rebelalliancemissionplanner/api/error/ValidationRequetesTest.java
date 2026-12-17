package com.supdevinci.rebelalliancemissionplanner.api.error;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Problèmes de forme : la requête est refusée en 400 avant d'atteindre le service,
// avec la liste des champs à corriger.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ValidationRequetesTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions creer(String corps) throws Exception {
        return mockMvc.perform(post("/v1/missions").contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static ResultActions estUneRequeteInvalide(ResultActions reponse) throws Exception {
        return reponse
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Requête invalide"));
    }

    @Test
    void unNomVideEstRefuseAvecLeChampEnCause() throws Exception {
        estUneRequeteInvalide(creer("""
                {"nom":"  ","planeteId":2,"vaisseauId":10,"equipageIds":[13]}"""))
                .andExpect(jsonPath("$.detail").value("La requête contient des champs invalides"))
                .andExpect(jsonPath("$.erreurs.nom").value("Le nom de la mission est obligatoire"))
                .andExpect(jsonPath("$.erreurs.length()").value(1));
    }

    @Test
    void unCorpsVideSignaleTousLesChampsManquants() throws Exception {
        estUneRequeteInvalide(creer("{}"))
                .andExpect(jsonPath("$.erreurs.nom").value("Le nom de la mission est obligatoire"))
                .andExpect(jsonPath("$.erreurs.planeteId").value("L'identifiant de la planète est obligatoire"))
                .andExpect(jsonPath("$.erreurs.vaisseauId").value("L'identifiant du vaisseau est obligatoire"))
                .andExpect(jsonPath("$.erreurs.equipageIds").value("L'équipage doit contenir au moins un personnage"));
    }

    @Test
    void unIdentifiantNulOuNegatifEstRefuse() throws Exception {
        estUneRequeteInvalide(creer("""
                {"nom":"Sauver Leia","planeteId":0,"vaisseauId":-3,"equipageIds":[13]}"""))
                .andExpect(jsonPath("$.erreurs.planeteId").value("L'identifiant de la planète doit être un entier positif"))
                .andExpect(jsonPath("$.erreurs.vaisseauId").value("L'identifiant du vaisseau doit être un entier positif"));
    }

    @Test
    void unEquipageVideEstRefuse() throws Exception {
        estUneRequeteInvalide(creer("""
                {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[]}"""))
                .andExpect(jsonPath("$.erreurs.equipageIds").value("L'équipage doit contenir au moins un personnage"));
    }

    @Test
    void unIdentifiantDePersonnageAbsentEstRefuse() throws Exception {
        estUneRequeteInvalide(creer("""
                {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,null]}"""))
                .andExpect(jsonPath("$.erreurs['equipageIds[1]']").value("Un identifiant de personnage est obligatoire"));
    }

    @Test
    void uneRequeteInvalideNeCreeAucuneMission() throws Exception {
        creer("{}");

        mockMvc.perform(get("/v1/missions")).andExpect(jsonPath("$.missions", hasSize(0)));
    }

    @Test
    void unIdentifiantDeMissionNulOuNegatifEstRefuse() throws Exception {
        estUneRequeteInvalide(mockMvc.perform(get("/v1/missions/0")))
                .andExpect(jsonPath("$.erreurs.id").value("L'identifiant de la mission doit être un entier positif"));
    }

    @Test
    void unIdentifiantDeMissionQuiNEstPasUnNombreEstRefuse() throws Exception {
        estUneRequeteInvalide(mockMvc.perform(get("/v1/missions/abc")))
                .andExpect(jsonPath("$.detail").value("La valeur « abc » n'est pas valide pour id"));
    }

    @Test
    void unCorpsIllisibleEstRefuse() throws Exception {
        estUneRequeteInvalide(creer("{\"nom\": "))
                .andExpect(jsonPath("$.detail").value("Le corps de la requête est illisible : JSON attendu"));
    }
}
