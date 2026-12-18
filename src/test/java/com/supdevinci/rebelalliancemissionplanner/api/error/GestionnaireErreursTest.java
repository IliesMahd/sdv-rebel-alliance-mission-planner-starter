package com.supdevinci.rebelalliancemissionplanner.api.error;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.ResourceAccessException;

import com.supdevinci.rebelalliancemissionplanner.api.controller.MissionController;
import com.supdevinci.rebelalliancemissionplanner.exception.CatalogueIndisponibleException;
import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.exception.EquipageTropNombreuxException;
import com.supdevinci.rebelalliancemissionplanner.exception.LimiteMissionsEnCoursException;
import com.supdevinci.rebelalliancemissionplanner.exception.MissionDejaTermineeException;
import com.supdevinci.rebelalliancemissionplanner.exception.ReferenceInconnueException;
import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.service.MissionService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Chaque exception est traduite en ProblemDetail (RFC 9457) avec le code HTTP de sa cause, et journalisée une fois.
// Le service mocké lève l'exception voulue (thenThrow) : on teste la traduction, pas les règles métier.
@WebMvcTest(MissionController.class)
@ExtendWith(OutputCaptureExtension.class)
class GestionnaireErreursTest {

    private static final String MISSION_VALIDE = """
            {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MissionService missionService;

    private ResultActions creer() throws Exception {
        return mockMvc.perform(post("/v1/missions").contentType(MediaType.APPLICATION_JSON).content(MISSION_VALIDE));
    }

    private void creationEchoueAvec(RuntimeException erreur) {
        when(missionService.creerMission(anyString(), anyInt(), anyInt(), anyList())).thenThrow(erreur);
    }

    private static ResultActions estUnProbleme(ResultActions reponse, int status) throws Exception {
        return reponse
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status));
    }

    @Test
    void uneMissionInconnueRenvoie404(CapturedOutput sortie) throws Exception {
        when(missionService.consulterMission(99)).thenThrow(new ElementIntrouvableException("Mission", 99));

        estUnProbleme(mockMvc.perform(get("/v1/missions/99")), 404)
                .andExpect(jsonPath("$.title").value("Élément introuvable"))
                .andExpect(jsonPath("$.detail").value("Mission introuvable : aucun élément avec l'identifiant 99"))
                .andExpect(jsonPath("$.instance").value("/v1/missions/99"));

        assertThat(sortie.getOut()).containsPattern("WARN .*Requête refusée \\(404\\) GET /v1/missions/99 : Mission introuvable");
    }

    @Test
    void uneReferenceInconnueDansLaDemandeRenvoie422() throws Exception {
        creationEchoueAvec(new ReferenceInconnueException("Planète", 999));

        estUnProbleme(creer(), 422)
                .andExpect(jsonPath("$.title").value("Référence inconnue"))
                .andExpect(jsonPath("$.detail").value("La mission désigne un élément qui n'existe pas : Planète 999"))
                .andExpect(jsonPath("$.instance").value("/v1/missions"));
    }

    @Test
    void unEquipageTropNombreuxRenvoie422() throws Exception {
        creationEchoueAvec(new EquipageTropNombreuxException(new Vaisseau(12, "X-wing", 0), 2));

        estUnProbleme(creer(), 422)
                .andExpect(jsonPath("$.title").value("Équipage trop nombreux"))
                .andExpect(jsonPath("$.detail").value(
                        "Équipage trop nombreux pour le vaisseau X-wing (12) : 2 personnes pour 1 pilote et 0 passager(s)"));
    }

    @Test
    void unVaisseauDejaEngageRenvoie409(CapturedOutput sortie) throws Exception {
        creationEchoueAvec(new VaisseauDejaEngageException(new Vaisseau(10, "Millennium Falcon", 6),
                new Mission(1L, "Évacuer Hoth", 4, 10, List.of(5))));

        estUnProbleme(creer(), 409)
                .andExpect(jsonPath("$.title").value("Vaisseau déjà engagé"))
                .andExpect(jsonPath("$.detail").value(
                        "Le vaisseau Millennium Falcon (10) est déjà engagé sur la mission « Évacuer Hoth » (1)"));

        assertThat(sortie.getOut()).containsPattern("WARN .*Requête refusée \\(409\\) POST /v1/missions : Le vaisseau Millennium Falcon");
    }

    @Test
    void laLimiteDeMissionsEnCoursRenvoie409AvecLaLimite() throws Exception {
        creationEchoueAvec(new LimiteMissionsEnCoursException(4));

        estUnProbleme(creer(), 409)
                .andExpect(jsonPath("$.title").value("Limite de missions atteinte"))
                .andExpect(jsonPath("$.detail").value(
                        "Limite atteinte : l'Alliance ne peut pas mener plus de 4 missions en cours à la fois"))
                .andExpect(jsonPath("$.limite").value(4));
    }

    @Test
    void terminerUneMissionDejaTermineeRenvoie409() throws Exception {
        when(missionService.terminerMission(1))
                .thenThrow(new MissionDejaTermineeException(new Mission(1L, "Sauver Leia", 2, 10, List.of(13))));

        estUnProbleme(mockMvc.perform(post("/v1/missions/1/terminer")), 409)
                .andExpect(jsonPath("$.title").value("Mission déjà terminée"))
                .andExpect(jsonPath("$.detail").value("La mission « Sauver Leia » (1) est déjà terminée"))
                .andExpect(jsonPath("$.instance").value("/v1/missions/1/terminer"));
    }

    @Test
    void terminerUneMissionInconnueRenvoie404() throws Exception {
        when(missionService.terminerMission(99)).thenThrow(new ElementIntrouvableException("Mission", 99));

        estUnProbleme(mockMvc.perform(post("/v1/missions/99/terminer")), 404)
                .andExpect(jsonPath("$.detail").value("Mission introuvable : aucun élément avec l'identifiant 99"));
    }

    // SWAPI injoignable : 503, message neutre pour le client ; l'adresse de SWAPI n'apparaît que dans les logs.
    @Test
    void unCatalogueIndisponibleRenvoie503SansDivulguerLAdresseDeSwapi(CapturedOutput sortie) throws Exception {
        creationEchoueAvec(new CatalogueIndisponibleException("vaisseaux",
                new ResourceAccessException("I/O error on GET request for \"https://swapi.dev/api/starships/10/\": Read timed out")));

        estUnProbleme(creer(), 503)
                .andExpect(jsonPath("$.title").value("Service indisponible"))
                .andExpect(jsonPath("$.detail").value(
                        "Le catalogue des vaisseaux est momentanément indisponible, réessayez plus tard"))
                .andExpect(content().string(not(containsString("swapi.dev"))));

        assertThat(sortie.getOut())
                .containsPattern("WARN .*Service indisponible \\(503\\) POST /v1/missions")
                .contains("https://swapi.dev/api/starships/10/");
    }

    @Test
    void uneErreurInattendueRenvoie500SansRienDivulguer(CapturedOutput sortie) throws Exception {
        when(missionService.consulterMissions()).thenThrow(new IllegalStateException("connexion à la base secrète impossible"));

        estUnProbleme(mockMvc.perform(get("/v1/missions")), 500)
                .andExpect(jsonPath("$.title").value("Erreur interne"))
                .andExpect(jsonPath("$.detail").value("Une erreur inattendue est survenue"))
                .andExpect(content().string(not(containsString("secrète"))));

        // Le client ne voit qu'un message neutre ; le détail et la cause sont dans les logs.
        assertThat(sortie.getOut())
                .containsPattern("ERROR .*Erreur inattendue sur GET /v1/missions")
                .contains("java.lang.IllegalStateException: connexion à la base secrète impossible");
    }

    @Test
    void lesErreursGereesParSpringOntLeMemeFormat() throws Exception {
        estUnProbleme(mockMvc.perform(get("/v1/inconnue")), 404)
                .andExpect(jsonPath("$.instance").value("/v1/inconnue"));
        estUnProbleme(mockMvc.perform(get("/v1/missions/abc")), 400)
                .andExpect(jsonPath("$.instance").value("/v1/missions/abc"));
    }
}
