package com.supdevinci.rebelalliancemissionplanner.api.dto;

import com.supdevinci.rebelalliancemissionplanner.api.dto.request.CreationMissionRequest;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.ListePlanetesResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.MissionResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.PersonnageResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.PlaneteResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.VaisseauResponse;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.MissionDetaillee;
import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DtoTest {

    private final Planete alderaan = new Planete(2, "Alderaan");
    private final Vaisseau faucon = new Vaisseau(10, "Millennium Falcon", 6);
    private final Personnage chewbacca = new Personnage(13, "Chewbacca");
    private final Personnage han = new Personnage(14, "Han Solo");
    private final Mission mission = new Mission(1L, "Sauver Leia", 2, 10, List.of(13, 14));

    // Le JSON réellement produit, avec le même moteur (Jackson) que Spring.
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void uneMissionEstPresenteeAvecLesNomsDuCatalogue() {
        MissionResponse response = MissionResponse.depuis(new MissionDetaillee(mission, alderaan, faucon, List.of(chewbacca, han)));

        assertEquals(new MissionResponse(1L, "Sauver Leia", "PLANIFIEE",
                        new PlaneteResponse(2, "Alderaan"),
                        new VaisseauResponse(10, "Millennium Falcon", 6),
                        List.of(new PersonnageResponse(13, "Chewbacca"), new PersonnageResponse(14, "Han Solo"))),
                response);
    }

    @Test
    void leJsonDUneMissionContientLesNomsEtPasSeulementLesIdentifiants() {
        MissionResponse response = MissionResponse.depuis(new MissionDetaillee(mission, alderaan, faucon, List.of(chewbacca, han)));

        assertEquals("""
                {"id":1,"nom":"Sauver Leia","statut":"PLANIFIEE",\
                "planete":{"id":2,"nom":"Alderaan"},\
                "vaisseau":{"id":10,"nom":"Millennium Falcon","capacitePassagers":6},\
                "equipage":[{"id":13,"nom":"Chewbacca"},{"id":14,"nom":"Han Solo"}]}""",
                json.writeValueAsString(response));
    }

    @Test
    void uneListeEstUnObjetEtNonUnTableauNu() {
        var liste = new ListePlanetesResponse(List.of(PlaneteResponse.depuis(alderaan)));

        assertEquals("{\"planetes\":[{\"id\":2,\"nom\":\"Alderaan\"}]}", json.writeValueAsString(liste));
    }

    @Test
    void uneRequeteDeCreationSeLitDepuisLeJson() {
        String corps = """
                {"nom":"Sauver Leia","planeteId":2,"vaisseauId":10,"equipageIds":[13,14]}""";

        CreationMissionRequest requete = json.readValue(corps, CreationMissionRequest.class);

        assertEquals(new CreationMissionRequest("Sauver Leia", 2, 10, List.of(13, 14)), requete);
    }
}
