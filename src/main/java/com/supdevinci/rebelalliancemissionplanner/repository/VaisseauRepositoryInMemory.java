package com.supdevinci.rebelalliancemissionplanner.repository;

import java.util.List;
import java.util.Optional;

import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

// Fourni par le starter. Les noms (classes, attributs, méthodes, packages) ne sont pas imposés :
// renommez, déplacez, complétez ce dont vous avez besoin.
// Extrait de SWAPI : les identifiants sont ceux de SWAPI.
// Catalogue en dur, choisi par configuration (mission-planner.vaisseaux.source: en-dur), et par défaut si rien n'est
// précisé : l'application fonctionne sans réseau. L'autre source est SWAPI (repository.swapi).
@Repository
@ConditionalOnProperty(name = "mission-planner.vaisseaux.source", havingValue = "en-dur", matchIfMissing = true)
public class VaisseauRepositoryInMemory implements VaisseauRepository {

    private static final List<Vaisseau> VAISSEAUX = List.of(
            new Vaisseau(10, "Millennium Falcon", 6),
            new Vaisseau(12, "X-wing", 0),
            new Vaisseau(17, "Rebel transport", 90),
            new Vaisseau(9, "Death Star", 843342));

    @Override
    public List<Vaisseau> findAll() {
        return VAISSEAUX;
    }

    @Override
    public Optional<Vaisseau> findById(int id) {
        return VAISSEAUX.stream().filter(v -> v.id() == id).findFirst();
    }
}
