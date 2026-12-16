package com.supdevinci.rebelalliancemissionplanner.exception;

// R1 : un élément désigné par son identifiant n'existe pas (catalogue ou missions).
public class ElementIntrouvableException extends MissionPlannerException {

    public ElementIntrouvableException(String typeElement, long id) {
        super(typeElement + " introuvable : aucun élément avec l'identifiant " + id);
    }
}
