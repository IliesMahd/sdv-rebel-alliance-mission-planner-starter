package com.supdevinci.rebelalliancemissionplanner.repository;

import java.util.List;
import java.util.Optional;

import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

import org.springframework.stereotype.Repository;

// Fourni par le starter. Les noms (classes, attributs, méthodes, packages) ne sont pas imposés :
// renommez, déplacez, complétez ce dont vous avez besoin.
// Extrait de SWAPI : les identifiants sont ceux de SWAPI.
@Repository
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
