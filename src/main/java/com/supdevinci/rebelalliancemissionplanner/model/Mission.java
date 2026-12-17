package com.supdevinci.rebelalliancemissionplanner.model;

import java.util.List;

// Une mission référence le catalogue par identifiants : elle ne recopie ni le vaisseau, ni la planète, ni les personnages.
// L'identifiant est null tant que la mission n'est pas enregistrée : c'est le stockage qui l'attribue.
// Immuable : changer de statut produit une nouvelle Mission (voir terminer), que le service fait enregistrer.
public record Mission(Long id, String nom, int planeteId, int vaisseauId, List<Integer> equipageIds, StatutMission statut) {

    public Mission {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la mission est obligatoire");
        }
        if (equipageIds == null || equipageIds.isEmpty()) {
            throw new IllegalArgumentException("L'équipage de la mission " + nom + " ne peut pas être vide");
        }
        if (statut == null) {
            throw new IllegalArgumentException("Le statut de la mission est obligatoire");
        }
        equipageIds = List.copyOf(equipageIds);
    }

    // Une mission qui vient d'être créée est planifiée (R5).
    public Mission(Long id, String nom, int planeteId, int vaisseauId, List<Integer> equipageIds) {
        this(id, nom, planeteId, vaisseauId, equipageIds, StatutMission.PLANIFIEE);
    }

    public Mission avecId(long id) {
        return new Mission(id, nom, planeteId, vaisseauId, equipageIds, statut);
    }

    // Une mission active occupe son vaisseau et compte dans la limite des missions en cours (R3, R6).
    public boolean estActive() {
        return statut != StatutMission.TERMINEE;
    }

    // R5 : renvoie la mission terminée, sans modifier celle-ci. Le service vérifie avant d'appeler (exception métier, 409) ;
    // ce garde-fou empêche seulement un état incohérent si on l'oubliait.
    public Mission terminer() {
        if (!estActive()) {
            throw new IllegalStateException("La mission « " + nom + " » (" + id + ") est déjà terminée");
        }
        return new Mission(id, nom, planeteId, vaisseauId, equipageIds, StatutMission.TERMINEE);
    }
}
