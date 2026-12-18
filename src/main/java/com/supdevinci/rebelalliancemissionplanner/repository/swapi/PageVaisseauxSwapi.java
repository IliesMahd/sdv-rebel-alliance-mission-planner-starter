package com.supdevinci.rebelalliancemissionplanner.repository.swapi;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Une page de vaisseaux renvoyée par SWAPI : {"count": 36, "next": "...", "results": [...]}.
// Seule la première page est lue : la liste des vaisseaux suffit (count et next sont ignorés).
@JsonIgnoreProperties(ignoreUnknown = true)
record PageVaisseauxSwapi(List<VaisseauSwapi> results) {

    PageVaisseauxSwapi {
        results = results == null ? List.of() : results;
    }
}
