package com.supdevinci.rebelalliancemissionplanner.service;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.exception.EquipageTropNombreuxException;
import com.supdevinci.rebelalliancemissionplanner.exception.LimiteMissionsEnCoursException;
import com.supdevinci.rebelalliancemissionplanner.exception.MissionDejaTermineeException;
import com.supdevinci.rebelalliancemissionplanner.exception.ReferenceInconnueException;
import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.MissionDetaillee;
import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.repository.MissionRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.PersonnageRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.PlaneteRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepository;

// Les règles métier des missions. Le service ne connaît que des contrats (interfaces) :
// il ignore comment les données sont stockées, et se teste sans démarrer Spring.
@Service
public class MissionService {

    private static final Logger LOG = LoggerFactory.getLogger(MissionService.class);

    private final MissionRepository missionRepository;
    private final PlaneteRepository planeteRepository;
    private final VaisseauRepository vaisseauRepository;
    private final PersonnageRepository personnageRepository;
    private final int limiteMissionsEnCours;

    // R6 : la limite vient de application.yml (mission-planner.missions.limite-en-cours) : elle se change sans recompiler.
    public MissionService(MissionRepository missionRepository,
                          PlaneteRepository planeteRepository,
                          VaisseauRepository vaisseauRepository,
                          PersonnageRepository personnageRepository,
                          @Value("${mission-planner.missions.limite-en-cours}") int limiteMissionsEnCours) {
        if (limiteMissionsEnCours < 1) {
            throw new IllegalArgumentException("La limite de missions en cours doit être positive : " + limiteMissionsEnCours);
        }
        this.missionRepository = missionRepository;
        this.planeteRepository = planeteRepository;
        this.vaisseauRepository = vaisseauRepository;
        this.personnageRepository = personnageRepository;
        this.limiteMissionsEnCours = limiteMissionsEnCours;
    }

    public Mission creerMission(String nom, int planeteId, int vaisseauId, List<Integer> equipageIds) {
        LOG.debug("Demande de création de la mission « {} » : planète {}, vaisseau {}, équipage {}",
                nom, planeteId, vaisseauId, equipageIds);

        // Le record valide d'abord la mission elle-même (nom, équipage non vide).
        Mission mission = new Mission(null, nom, planeteId, vaisseauId, equipageIds);

        // R1 : tout ce que la mission désigne doit exister dans le catalogue.
        Vaisseau vaisseau = verifierReferences(mission);

        // R2 : l'équipage ne dépasse pas la capacité du vaisseau.
        int tailleEquipage = mission.equipageIds().size();
        if (!vaisseau.peutEmbarquer(tailleEquipage)) {
            throw new EquipageTropNombreuxException(vaisseau, tailleEquipage);
        }

        // R6 : l'Alliance ne mène pas plus de missions en cours que sa limite. Vérifiée avant R3 : c'est la raison
        // la plus globale (et, avec 4 vaisseaux au catalogue, R3 la masquerait toujours sinon).
        if (compterMissionsEnCours() >= limiteMissionsEnCours) {
            throw new LimiteMissionsEnCoursException(limiteMissionsEnCours);
        }

        // R3 : le vaisseau n'est pas déjà engagé sur une mission active (R5 : une mission terminée le libère).
        // Dépend de toutes les missions : seul le service peut le vérifier.
        missionRepository.findByVaisseauId(vaisseau.id()).stream()
                .filter(Mission::estActive)
                .findFirst()
                .ifPresent(missionEnCours -> {
                    throw new VaisseauDejaEngageException(vaisseau, missionEnCours);
                });

        Mission creee = missionRepository.save(mission);
        LOG.info("Mission {} « {} » créée : vaisseau {} ({}), {} membre(s) d'équipage",
                creee.id(), creee.nom(), vaisseau.nom(), vaisseau.id(), tailleEquipage);
        return creee;
    }

    // R1 : renvoie le vaisseau, dont R2 et R3 ont besoin ensuite.
    private Vaisseau verifierReferences(Mission mission) {
        if (planeteRepository.findById(mission.planeteId()).isEmpty()) {
            throw new ReferenceInconnueException("Planète", mission.planeteId());
        }
        Vaisseau vaisseau = vaisseauRepository.findById(mission.vaisseauId())
                .orElseThrow(() -> new ReferenceInconnueException("Vaisseau", mission.vaisseauId()));
        for (int personnageId : mission.equipageIds()) {
            if (personnageRepository.findById(personnageId).isEmpty()) {
                throw new ReferenceInconnueException("Personnage", personnageId);
            }
        }
        return vaisseau;
    }

    // R5 : terminer est une action, pas une modification libre du statut. La mission terminée libère son vaisseau.
    public Mission terminerMission(long id) {
        Mission mission = trouverMission(id);
        if (!mission.estActive()) {
            throw new MissionDejaTermineeException(mission);
        }
        Mission terminee = missionRepository.update(mission.terminer());
        LOG.info("Mission {} « {} » terminée : vaisseau {} libéré", terminee.id(), terminee.nom(), terminee.vaisseauId());
        return terminee;
    }

    // R6 : les missions en cours sont les missions actives (non terminées).
    public int compterMissionsEnCours() {
        return (int) missionRepository.findAll().stream().filter(Mission::estActive).count();
    }

    public int limiteMissionsEnCours() {
        return limiteMissionsEnCours;
    }

    public Mission trouverMission(long id) {
        return missionRepository.findById(id)
                .orElseThrow(() -> new ElementIntrouvableException("Mission", id));
    }

    public List<Mission> listerMissions() {
        return missionRepository.findAll();
    }

    // La mission avec la planète, le vaisseau et les personnages qu'elle désigne (pour afficher leurs noms).
    public MissionDetaillee detailler(Mission mission) {
        return new MissionDetaillee(
                mission,
                trouverPlanete(mission.planeteId()),
                trouverVaisseau(mission.vaisseauId()),
                trouverEquipage(mission.equipageIds()));
    }

    public MissionDetaillee consulterMission(long id) {
        return detailler(trouverMission(id));
    }

    public List<MissionDetaillee> consulterMissions() {
        return listerMissions().stream().map(this::detailler).toList();
    }

    private Planete trouverPlanete(int planeteId) {
        return planeteRepository.findById(planeteId)
                .orElseThrow(() -> new ElementIntrouvableException("Planète", planeteId));
    }

    private Vaisseau trouverVaisseau(int vaisseauId) {
        return vaisseauRepository.findById(vaisseauId)
                .orElseThrow(() -> new ElementIntrouvableException("Vaisseau", vaisseauId));
    }

    private List<Personnage> trouverEquipage(List<Integer> equipageIds) {
        List<Personnage> equipage = new ArrayList<>();
        for (int personnageId : equipageIds) {
            equipage.add(personnageRepository.findById(personnageId)
                    .orElseThrow(() -> new ElementIntrouvableException("Personnage", personnageId)));
        }
        return equipage;
    }
}
