package com.supdevinci.rebelalliancemissionplanner.repository;

import java.util.List;
import java.util.Optional;

import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

// Fourni par le starter. Les noms (classes, attributs, méthodes, packages) ne sont pas imposés :
// renommez, déplacez, complétez ce dont vous avez besoin.
// Deux implémentations, choisies par configuration : en dur (VaisseauRepositoryInMemory) ou SWAPI (VaisseauRepositorySwapi).
public interface VaisseauRepository {

    List<Vaisseau> findAll();

    Optional<Vaisseau> findById(int id);
}
