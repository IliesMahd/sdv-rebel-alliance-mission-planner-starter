package com.supdevinci.rebelalliancemissionplanner.repository;

import java.util.List;
import java.util.Optional;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;

// Contrat de stockage des missions : les règles métier ne dépendent que de lui, jamais de son implémentation.
public interface MissionRepository {

    // Enregistre une nouvelle mission (sans identifiant) et la renvoie avec l'identifiant attribué.
    Mission save(Mission mission);

    Optional<Mission> findById(long id);

    List<Mission> findAll();

    // La mission sur laquelle ce vaisseau est engagé, s'il y en a une.
    Optional<Mission> findByVaisseauId(int vaisseauId);
}
