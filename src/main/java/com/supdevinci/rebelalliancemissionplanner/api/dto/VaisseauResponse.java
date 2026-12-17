package com.supdevinci.rebelalliancemissionplanner.api.dto;

import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

public record VaisseauResponse(int id, String nom, int capacitePassagers) {

    public static VaisseauResponse depuis(Vaisseau vaisseau) {
        return new VaisseauResponse(vaisseau.id(), vaisseau.nom(), vaisseau.capacitePassagers());
    }
}
