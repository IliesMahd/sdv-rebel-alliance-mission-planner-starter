package com.supdevinci.rebelalliancemissionplanner.exception;

// L'élément demandé n'existe pas (par exemple GET /v1/missions/99).
public class ElementIntrouvableException extends MissionPlannerException {

    public ElementIntrouvableException(String typeElement, long id) {
        super(typeElement + " introuvable : aucun élément avec l'identifiant " + id);
    }
}
