package com.supdevinci.rebelalliancemissionplanner.api.dto.response;

import com.supdevinci.rebelalliancemissionplanner.model.Personnage;

public record PersonnageResponse(int id, String nom) {

    public static PersonnageResponse depuis(Personnage personnage) {
        return new PersonnageResponse(personnage.id(), personnage.nom());
    }
}
