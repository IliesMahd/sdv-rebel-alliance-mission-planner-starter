package com.supdevinci.rebelalliancemissionplanner.exception;

// R1 : la mission à créer désigne un élément du catalogue (planète, vaisseau, personnage) qui n'existe pas.
// Différente d'ElementIntrouvableException : ici ce n'est pas la ressource demandée qui manque,
// c'est le contenu de la demande qui est incohérent.
public class ReferenceInconnueException extends MissionPlannerException {

    public ReferenceInconnueException(String typeElement, long id) {
        super("La mission désigne un élément qui n'existe pas : " + typeElement + " " + id);
    }
}
