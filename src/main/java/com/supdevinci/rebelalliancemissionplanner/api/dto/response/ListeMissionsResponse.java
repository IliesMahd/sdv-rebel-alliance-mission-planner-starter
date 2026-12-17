package com.supdevinci.rebelalliancemissionplanner.api.dto.response;

import java.util.List;

// Les listes sont renvoyées dans un objet plutôt qu'en tableau JSON nu :
// on peut y ajouter des informations sans casser les clients existants. C'est ce qui permet ici
// d'avertir l'appelant de la limite de missions en cours (R6) avant qu'il ne l'atteigne.
public record ListeMissionsResponse(List<MissionResponse> missions, int missionsEnCours, int limiteMissionsEnCours) {
}
