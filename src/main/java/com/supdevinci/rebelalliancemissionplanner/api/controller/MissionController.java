package com.supdevinci.rebelalliancemissionplanner.api.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.supdevinci.rebelalliancemissionplanner.api.dto.request.CreationMissionRequest;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.ListeMissionsResponse;
import com.supdevinci.rebelalliancemissionplanner.api.dto.response.MissionResponse;
import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.service.MissionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

// Traduit HTTP ↔ métier, rien de plus : les règles métier (R1 à R6) restent dans MissionService.
@RestController
@RequestMapping("/v1/missions")
@Tag(name = "Missions", description = "Création et consultation des missions")
public class MissionController {

    private final MissionService missionService;

    public MissionController(MissionService missionService) {
        this.missionService = missionService;
    }

    @PostMapping
    @Operation(summary = "Créer une mission",
            description = "Renvoie 201 avec l'adresse de la nouvelle mission dans l'en-tête Location.")
    public ResponseEntity<MissionResponse> creerMission(@Valid @RequestBody CreationMissionRequest requete) {
        Mission creee = missionService.creerMission(
                requete.nom(), requete.planeteId(), requete.vaisseauId(), requete.equipageIds());

        URI adresse = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creee.id())
                .toUri();

        return ResponseEntity.created(adresse).body(MissionResponse.depuis(missionService.detailler(creee)));
    }

    // R5 : terminer est une action (POST sur une sous-ressource), pas une modification libre du statut.
    @PostMapping("/{id}/terminer")
    @Operation(summary = "Terminer une mission", description = "Libère son vaisseau. Une mission terminée ne peut plus l'être (409).")
    public MissionResponse terminerMission(
            @PathVariable @Positive(message = "L'identifiant de la mission doit être un entier positif") long id) {
        return MissionResponse.depuis(missionService.detailler(missionService.terminerMission(id)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une mission", description = "Avec les noms de la planète, du vaisseau et de l'équipage.")
    public MissionResponse consulterMission(
            @PathVariable @Positive(message = "L'identifiant de la mission doit être un entier positif") long id) {
        return MissionResponse.depuis(missionService.consulterMission(id));
    }

    @GetMapping
    @Operation(summary = "Lister les missions", description = "Avec le nombre de missions en cours et la limite autorisée (R6).")
    public ListeMissionsResponse listerMissions() {
        return new ListeMissionsResponse(
                missionService.consulterMissions().stream().map(MissionResponse::depuis).toList(),
                missionService.compterMissionsEnCours(),
                missionService.limiteMissionsEnCours());
    }
}
