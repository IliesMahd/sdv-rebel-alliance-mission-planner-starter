package com.supdevinci.rebelalliancemissionplanner.api.dto.response;

import java.util.List;

// Les listes sont renvoyées dans un objet plutôt qu'en tableau JSON nu :
// on peut y ajouter un total ou une pagination sans casser les clients existants.
public record ListeMissionsResponse(List<MissionResponse> missions) {
}
