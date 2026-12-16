package com.supdevinci.rebelalliancemissionplanner.model;

// Fourni par le starter. Les noms (classes, attributs, méthodes, packages) ne sont pas imposés :
// renommez, déplacez, complétez ce dont vous avez besoin.
// capacitePassagers = places hors pilote : un équipage compte au plus capacitePassagers + 1 personnes.
public record Vaisseau(int id, String nom, int capacitePassagers) {

    public Vaisseau {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du vaisseau " + id + " est obligatoire");
        }
        if (capacitePassagers < 0) {
            throw new IllegalArgumentException("Capacité négative pour le vaisseau " + nom + " : " + capacitePassagers);
        }
    }

    // R2 : un pilote, qui ne prend pas de place passager, plus les passagers.
    public int nombreMaxPersonnes() {
        return capacitePassagers + 1;
    }

    public boolean peutEmbarquer(int nombrePersonnes) {
        return nombrePersonnes <= nombreMaxPersonnes();
    }
}
