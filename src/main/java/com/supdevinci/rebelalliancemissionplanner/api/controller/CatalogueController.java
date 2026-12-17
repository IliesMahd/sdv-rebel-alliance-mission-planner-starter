package com.supdevinci.rebelalliancemissionplanner.api.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.supdevinci.rebelalliancemissionplanner.api.dto.response.ListePersonnagesResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.ListePlanetesResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.ListeVaisseauxResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.PersonnageResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.PlaneteResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.VaisseauResponse;
import com.supdevinci.rebelalliancemissionplanner.service.CatalogueService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

// Traduit HTTP ↔ métier, rien de plus : appelle le service et convertit le modèle en DTO.
@RestController
@RequestMapping("/v1")
@Tag(name = "Catalogue", description = "Vaisseaux, planètes et personnages disponibles pour les missions")
public class CatalogueController {

    private final CatalogueService catalogueService;

    public CatalogueController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping("/vaisseaux")
    @Operation(summary = "Lister les vaisseaux")
    public ListeVaisseauxResponse listerVaisseaux() {
        return new ListeVaisseauxResponse(
                catalogueService.listerVaisseaux().stream().map(VaisseauResponse::depuis).toList());
    }

    @GetMapping("/planetes")
    @Operation(summary = "Lister les planètes")
    public ListePlanetesResponse listerPlanetes() {
        return new ListePlanetesResponse(
                catalogueService.listerPlanetes().stream().map(PlaneteResponse::depuis).toList());
    }

    @GetMapping("/personnages")
    @Operation(summary = "Lister les personnages")
    public ListePersonnagesResponse listerPersonnages() {
        return new ListePersonnagesResponse(
                catalogueService.listerPersonnages().stream().map(PersonnageResponse::depuis).toList());
    }
}
