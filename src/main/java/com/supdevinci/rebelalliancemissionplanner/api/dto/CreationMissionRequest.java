package com.supdevinci.rebelalliancemissionplanner.api.dto;

import java.util.List;

// Corps de la requête de création : la mission est désignée par les identifiants du catalogue.
public record CreationMissionRequest(String nom, int planeteId, int vaisseauId, List<Integer> equipageIds) {
}
