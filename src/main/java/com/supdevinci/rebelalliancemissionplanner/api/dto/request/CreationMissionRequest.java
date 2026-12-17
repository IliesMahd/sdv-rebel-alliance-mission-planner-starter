package com.supdevinci.rebelalliancemissionplanner.api.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Corps de la requête de création : la mission est désignée par les identifiants du catalogue.
// Les contraintes vérifient la forme (400) ; l'existence des éléments et les règles R1, R2, R3 restent au service.
public record CreationMissionRequest(
        @NotBlank(message = "Le nom de la mission est obligatoire")
        String nom,

        // Integer et non int : un champ absent vaut null, ce qui permet de le signaler comme obligatoire.
        @NotNull(message = "L'identifiant de la planète est obligatoire")
        @Positive(message = "L'identifiant de la planète doit être un entier positif")
        Integer planeteId,

        @NotNull(message = "L'identifiant du vaisseau est obligatoire")
        @Positive(message = "L'identifiant du vaisseau doit être un entier positif")
        Integer vaisseauId,

        @NotEmpty(message = "L'équipage doit contenir au moins un personnage")
        List<@NotNull(message = "Un identifiant de personnage est obligatoire")
             @Positive(message = "Un identifiant de personnage doit être un entier positif") Integer> equipageIds) {
}
