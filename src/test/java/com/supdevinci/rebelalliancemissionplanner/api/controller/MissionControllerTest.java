package com.supdevinci.rebelalliancemissionplanner.api.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.MissionDetaillee;
import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.service.MissionService;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tranche web : seul MissionController est chargé, MissionService est un mock programmé par chaque test.
// Cas nominaux ici ; les erreurs sont dans api.error (GestionnaireErreursTest, ValidationRequetesTest).
@WebMvcTest(MissionController.class)
class MissionControllerTest {

    private static final Mission SAUVER_LEIA = new Mission(1L, "Sauver Leia", 2, 10, List.of(13, 14));

    private static final MissionDetaillee SAUVER_LEIA_DETAILLEE = new MissionDetaillee(SAUVER_LEIA,
            new Planete(2, "Alderaan"),
            new Vaisseau(10, "Millennium Falcon", 6),
            List.of(new Personnage(13, "Chewbacca"), new Personnage(14, "Han Solo")));

    private static final MissionDetaillee ETOILE_NOIRE_DETAILLEE = new MissionDetaillee(
            new Mission(2L, "Détruire l'Étoile Noire", 3, 12, List.of(1)),
            new Planete(3, "Yavin IV"),
            new Vaisseau(12, "X-wing", 0),
            List.of(new Personnage(1, "Luke Skywalker")));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MissionService missionService;

    @Test
    void creerUneMissionRenvoie201AvecSonAdresseEtSonDetail() throws Exception {
        // Le mock ne répond qu'aux bons arguments : si le contrôleur transmettait mal la requête, il recevrait null.
        when(missionService.creerMission("Sauver Leia", 2, 10, List.of(13, 14))).thenReturn(SAUVER_LEIA);
        when(missionService.detailler(SAUVER_LEIA)).thenReturn(SAUVER_LEIA_DETAILLEE);

        mockMvc.perform(post("/v1/missions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/v1/missions/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nom").value("Sauver Leia"))
                .andExpect(jsonPath("$.statut").value("PLANIFIEE"))
                .andExpect(jsonPath("$.planete.nom").value("Alderaan"))
                .andExpect(jsonPath("$.vaisseau.nom").value("Millennium Falcon"))
                .andExpect(jsonPath("$.equipage[1].nom").value("Han Solo"));
    }

    @Test
    void terminerUneMissionRenvoie200AvecLaMissionTerminee() throws Exception {
        Mission terminee = SAUVER_LEIA.terminer();
        when(missionService.terminerMission(1)).thenReturn(terminee);
        when(missionService.detailler(terminee)).thenReturn(new MissionDetaillee(terminee,
                SAUVER_LEIA_DETAILLEE.planete(), SAUVER_LEIA_DETAILLEE.vaisseau(), SAUVER_LEIA_DETAILLEE.equipage()));

        mockMvc.perform(post("/v1/missions/1/terminer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.statut").value("TERMINEE"))
                .andExpect(jsonPath("$.vaisseau.nom").value("Millennium Falcon"));
    }

    @Test
    void consulterUneMissionRenvoieLesNomsDuCatalogue() throws Exception {
        when(missionService.consulterMission(1)).thenReturn(SAUVER_LEIA_DETAILLEE);

        mockMvc.perform(get("/v1/missions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.planete.id").value(2))
                .andExpect(jsonPath("$.planete.nom").value("Alderaan"))
                .andExpect(jsonPath("$.vaisseau.capacitePassagers").value(6))
                .andExpect(jsonPath("$.equipage", hasSize(2)))
                .andExpect(jsonPath("$.equipage[0].nom").value("Chewbacca"));
    }

    @Test
    void listerLesMissionsRenvoieUnObjetQuiContientLaListe() throws Exception {
        when(missionService.consulterMissions()).thenReturn(List.of(SAUVER_LEIA_DETAILLEE, ETOILE_NOIRE_DETAILLEE));

        mockMvc.perform(get("/v1/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missions", hasSize(2)))
                .andExpect(jsonPath("$.missions[0].statut").value("PLANIFIEE"))
                .andExpect(jsonPath("$.missions[0].nom").value("Sauver Leia"))
                .andExpect(jsonPath("$.missions[1].vaisseau.nom").value("X-wing"));
    }

    @Test
    void laListeAvertitDuNombreDeMissionsEnCoursEtDeLaLimite() throws Exception {
        when(missionService.consulterMissions()).thenReturn(List.of(SAUVER_LEIA_DETAILLEE));
        when(missionService.compterMissionsEnCours()).thenReturn(1);
        when(missionService.limiteMissionsEnCours()).thenReturn(4);

        mockMvc.perform(get("/v1/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missionsEnCours").value(1))
                .andExpect(jsonPath("$.limiteMissionsEnCours").value(4));
    }

    @Test
    void sansMissionLaListeEstVide() throws Exception {
        when(missionService.consulterMissions()).thenReturn(List.of());

        mockMvc.perform(get("/v1/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missions", hasSize(0)));
    }
}
