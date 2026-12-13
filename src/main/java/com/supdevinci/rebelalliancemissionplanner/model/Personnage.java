package com.supdevinci.rebelalliancemissionplanner.model;

// Fourni par le starter. Les noms (classes, attributs, méthodes, packages) ne sont pas imposés :
// renommez, déplacez, complétez ce dont vous avez besoin.
public record Personnage(int id, String nom) {

    public Personnage {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du personnage " + id + " est obligatoire");
        }
    }
}
