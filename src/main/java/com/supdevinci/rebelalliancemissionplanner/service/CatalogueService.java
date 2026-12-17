package com.supdevinci.rebelalliancemissionplanner.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.repository.PersonnageRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.PlaneteRepository;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepository;

// Consultation du catalogue. Les contrôleurs passent par ce service plutôt que par les repositories :
// les dépendances vont toujours api → service → repository.
@Service
public class CatalogueService {

    private final VaisseauRepository vaisseauRepository;
    private final PlaneteRepository planeteRepository;
    private final PersonnageRepository personnageRepository;

    public CatalogueService(VaisseauRepository vaisseauRepository,
                            PlaneteRepository planeteRepository,
                            PersonnageRepository personnageRepository) {
        this.vaisseauRepository = vaisseauRepository;
        this.planeteRepository = planeteRepository;
        this.personnageRepository = personnageRepository;
    }

    public List<Vaisseau> listerVaisseaux() {
        return vaisseauRepository.findAll();
    }

    public List<Planete> listerPlanetes() {
        return planeteRepository.findAll();
    }

    public List<Personnage> listerPersonnages() {
        return personnageRepository.findAll();
    }
}
