package com.supdevinci.rebelalliancemissionplanner.model;

// Fourni par le starter. Les noms (classes, attributs, méthodes, packages) ne sont pas imposés :
// renommez, déplacez, complétez ce dont vous avez besoin.
public record Planete(int id, String nom) {

    public Planete {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la planète " + id + " est obligatoire");
        }
    }
}
