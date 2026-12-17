package com.supdevinci.rebelalliancemissionplanner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import com.supdevinci.rebelalliancemissionplanner.service.MissionService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// Les logs : un INFO par mission créée, un WARN par requête refusée, un ERROR (avec la cause) par bug.
// OutputCaptureExtension capture la console pour vérifier ce qui y est écrit.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@ExtendWith(OutputCaptureExtension.class)
class JournalisationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private MissionService missionService;

    private void creer(String corps) throws Exception {
        mockMvc.perform(post("/v1/missions").contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    @Test
    void uneMissionCreeeEstJournaliseeEnInfo(CapturedOutput sortie) throws Exception {
        creer("""
                {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}""");

        assertThat(sortie.getOut())
                .containsPattern("INFO .*Mission 1 « Sauver Leia » créée : vaisseau Millennium Falcon \\(10\\), 2 membre\\(s\\) d'équipage");
    }

    @Test
    void uneRegleMetierVioleeEstJournaliseeEnWarn(CapturedOutput sortie) throws Exception {
        creer("""
                {"nom":"Escorte","planeteId":3,"vaisseauId":12,"equipageIds":[1,9]}""");

        assertThat(sortie.getOut())
                .containsPattern("WARN .*Requête refusée \\(422\\) POST /v1/missions : Équipage trop nombreux pour le vaisseau X-wing");
    }

    @Test
    void uneRequeteInvalideEstJournaliseeAvecLesChampsEnCause(CapturedOutput sortie) throws Exception {
        creer("""
                {"nom":"","planeteId":2,"vaisseauId":10,"equipageIds":[13]}""");

        assertThat(sortie.getOut())
                .containsPattern("WARN .*Requête refusée \\(400\\) POST /v1/missions : La requête contient des champs invalides "
                        + "\\{nom=Le nom de la mission est obligatoire\\}");
    }

    @Test
    void unBugEstJournaliseEnErrorAvecSaCause(CapturedOutput sortie) throws Exception {
        doThrow(new IllegalStateException("connexion à la base secrète impossible"))
                .when(missionService).consulterMissions();

        mockMvc.perform(get("/v1/missions"));

        // Le client ne voit qu'un message neutre (voir GestionnaireErreursTest) ; le détail est ici, dans les logs.
        assertThat(sortie.getOut())
                .containsPattern("ERROR .*Erreur inattendue sur GET /v1/missions")
                .contains("java.lang.IllegalStateException: connexion à la base secrète impossible")
                .contains("at com.supdevinci.rebelalliancemissionplanner");
    }
}
