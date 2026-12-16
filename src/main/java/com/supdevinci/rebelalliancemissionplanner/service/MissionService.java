package com.supdevinci.rebelalliancemissionplanner.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.exception.EquipageTropNombreuxException;
import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.PersonnageRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.PlaneteRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepository;

// Les règles métier des missions. Le service ne connaît que des contrats (interfaces) :
// il ignore comment les données sont stockées, et se teste sans démarrer Spring.
@Service
public class MissionService {

    private final MissionRepository missionRepository;
    private final PlaneteRepository planeteRepository;
    private final VaisseauRepository vaisseauRepository;
    private final PersonnageRepository personnageRepository;

    public MissionService(MissionRepository missionRepository,
                          PlaneteRepository planeteRepository,
                          VaisseauRepository vaisseauRepository,
                          PersonnageRepository personnageRepository) {
        this.missionRepository = missionRepository;
        this.planeteRepository = planeteRepository;
        this.vaisseauRepository = vaisseauRepository;
        this.personnageRepository = personnageRepository;
    }

    public Mission creerMission(String nom, int planeteId, int vaisseauId, List<Integer> equipageIds) {
        // Le record valide d'abord la mission elle-même (nom, équipage non vide).
        Mission mission = new Mission(null, nom, planeteId, vaisseauId, equipageIds);

        // R1 : tout ce que la mission désigne doit exister dans le catalogue.
        verifierPlaneteExiste(mission.planeteId());
        Vaisseau vaisseau = trouverVaisseau(mission.vaisseauId());
        verifierEquipageExiste(mission.equipageIds());

        // R2 : l'équipage ne dépasse pas la capacité du vaisseau.
        int tailleEquipage = mission.equipageIds().size();
        if (!vaisseau.peutEmbarquer(tailleEquipage)) {
            throw new EquipageTropNombreuxException(vaisseau, tailleEquipage);
        }

        // R3 : le vaisseau n'est pas déjà engagé. Dépend de toutes les missions : seul le service peut le vérifier.
        missionRepository.findByVaisseauId(vaisseau.id())
                .ifPresent(missionEnCours -> {
                    throw new VaisseauDejaEngageException(vaisseau, missionEnCours);
                });

        return missionRepository.save(mission);
    }

    public Mission trouverMission(long id) {
        return missionRepository.findById(id)
                .orElseThrow(() -> new ElementIntrouvableException("Mission", id));
    }

    public List<Mission> listerMissions() {
        return missionRepository.findAll();
    }

    private void verifierPlaneteExiste(int planeteId) {
        if (planeteRepository.findById(planeteId).isEmpty()) {
            throw new ElementIntrouvableException("Planète", planeteId);
        }
    }

    private Vaisseau trouverVaisseau(int vaisseauId) {
        return vaisseauRepository.findById(vaisseauId)
                .orElseThrow(() -> new ElementIntrouvableException("Vaisseau", vaisseauId));
    }

    private void verifierEquipageExiste(List<Integer> equipageIds) {
        for (int personnageId : equipageIds) {
            if (personnageRepository.findById(personnageId).isEmpty()) {
                throw new ElementIntrouvableException("Personnage", personnageId);
            }
        }
    }
}
