package com.supdevinci.rebelalliancemissionplanner.api.dto;

import java.util.List;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

// Une mission telle que l'API la présente : avec les noms, et pas seulement les identifiants du catalogue.
public record MissionResponse(long id,
                              String nom,
                              PlaneteResponse planete,
                              VaisseauResponse vaisseau,
                              List<PersonnageResponse> equipage) {

    public static MissionResponse depuis(Mission mission, Planete planete, Vaisseau vaisseau, List<Personnage> equipage) {
        return new MissionResponse(
                mission.id(),
                mission.nom(),
                PlaneteResponse.depuis(planete),
                VaisseauResponse.depuis(vaisseau),
                equipage.stream().map(PersonnageResponse::depuis).toList());
    }
}
