package com.supdevinci.rebelalliancemissionplanner.repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;

// Stockage en mémoire : les missions disparaissent au redémarrage de l'application.
// Choisi par configuration (mission-planner.missions.stockage: memoire), et par défaut si la propriété est absente.
@Repository
@ConditionalOnProperty(name = "mission-planner.missions.stockage", havingValue = "memoire", matchIfMissing = true)
public class MissionRepositoryInMemory implements MissionRepository {

    // LinkedHashMap : accès direct par identifiant, et findAll() conserve l'ordre de création.
    private final Map<Long, Mission> missions = new LinkedHashMap<>();
    private long prochainId = 1;

    @Override
    public Mission save(Mission mission) {
        if (mission.id() != null) {
            throw new IllegalArgumentException("La mission « " + mission.nom() + " » est déjà enregistrée (" + mission.id() + ")");
        }
        Mission enregistree = mission.avecId(prochainId++);
        missions.put(enregistree.id(), enregistree);
        return enregistree;
    }

    @Override
    public Optional<Mission> findById(long id) {
        return Optional.ofNullable(missions.get(id));
    }

    @Override
    public List<Mission> findAll() {
        return List.copyOf(missions.values());
    }

    @Override
    public Mission update(Mission mission) {
        if (mission.id() == null || !missions.containsKey(mission.id())) {
            throw new IllegalArgumentException("La mission « " + mission.nom() + " » n'est pas enregistrée (" + mission.id() + ")");
        }
        missions.put(mission.id(), mission);
        return mission;
    }

    @Override
    public List<Mission> findByVaisseauId(int vaisseauId) {
        return missions.values().stream()
                .filter(mission -> mission.vaisseauId() == vaisseauId)
                .toList();
    }
}
