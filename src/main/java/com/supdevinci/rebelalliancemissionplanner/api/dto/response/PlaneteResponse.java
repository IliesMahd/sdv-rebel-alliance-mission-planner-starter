package com.supdevinci.rebelalliancemissionplanner.api.dto.response;

import com.supdevinci.rebelalliancemissionplanner.model.Planete;

public record PlaneteResponse(int id, String nom) {

    public static PlaneteResponse depuis(Planete planete) {
        return new PlaneteResponse(planete.id(), planete.nom());
    }
}
