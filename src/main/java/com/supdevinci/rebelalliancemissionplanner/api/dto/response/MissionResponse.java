package com.supdevinci.rebelalliancemissionplanner.api.dto.response;

import java.util.List;

import com.supdevinci.rebelalliancemissionplanner.model.MissionDetaillee;

// Une mission telle que l'API la présente : avec les noms, et pas seulement les identifiants du catalogue.
public record MissionResponse(long id,
                              String nom,
                              String statut,
                              PlaneteResponse planete,
                              VaisseauResponse vaisseau,
                              List<PersonnageResponse> equipage) {

    public static MissionResponse depuis(MissionDetaillee detail) {
        return new MissionResponse(
                detail.mission().id(),
                detail.mission().nom(),
                detail.mission().statut().name(),
                PlaneteResponse.depuis(detail.planete()),
                VaisseauResponse.depuis(detail.vaisseau()),
                detail.equipage().stream().map(PersonnageResponse::depuis).toList());
    }
}
