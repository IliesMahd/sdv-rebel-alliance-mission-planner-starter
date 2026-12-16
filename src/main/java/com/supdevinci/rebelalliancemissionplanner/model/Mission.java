package com.supdevinci.rebelalliancemissionplanner.model;

import java.util.List;

// Une mission référence le catalogue par identifiants : elle ne recopie ni le vaisseau, ni la planète, ni les personnages.
// L'identifiant est null tant que la mission n'est pas enregistrée : c'est le stockage qui l'attribue.
public record Mission(Long id, String nom, int planeteId, int vaisseauId, List<Integer> equipageIds) {

    public Mission {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la mission est obligatoire");
        }
        if (equipageIds == null || equipageIds.isEmpty()) {
            throw new IllegalArgumentException("L'équipage de la mission " + nom + " ne peut pas être vide");
        }
        equipageIds = List.copyOf(equipageIds);
    }

    public Mission avecId(long id) {
        return new Mission(id, nom, planeteId, vaisseauId, equipageIds);
    }
}
