package com.supdevinci.rebelalliancemissionplanner.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepository;

// Les règles métier des missions. Le service ne connaît que des contrats (interfaces) :
// il ignore comment les données sont stockées, et se teste sans démarrer Spring.
@Service
public class MissionService {

    private final MissionRepository missionRepository;

    public MissionService(MissionRepository missionRepository) {
        this.missionRepository = missionRepository;
    }

    public Mission creerMission(String nom, int planeteId, int vaisseauId, List<Integer> equipageIds) {
        Mission mission = new Mission(null, nom, planeteId, vaisseauId, equipageIds);
        return missionRepository.save(mission);
    }

    public Mission trouverMission(long id) {
        return missionRepository.findById(id)
                .orElseThrow(() -> new ElementIntrouvableException("Mission", id));
    }

    public List<Mission> listerMissions() {
        return missionRepository.findAll();
    }
}
