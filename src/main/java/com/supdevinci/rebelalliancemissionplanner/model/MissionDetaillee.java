package com.supdevinci.rebelalliancemissionplanner.model;

import java.util.List;

// Une mission accompagnée des éléments du catalogue qu'elle désigne, pour la consultation.
public record MissionDetaillee(Mission mission, Planete planete, Vaisseau vaisseau, List<Personnage> equipage) {

    public MissionDetaillee {
        equipage = List.copyOf(equipage);
    }
}
