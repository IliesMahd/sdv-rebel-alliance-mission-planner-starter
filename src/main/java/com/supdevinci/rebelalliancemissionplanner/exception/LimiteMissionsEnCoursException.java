package com.supdevinci.rebelalliancemissionplanner.exception;

// R6 : l'Alliance a des ressources limitées, le nombre de missions en cours (non terminées) est plafonné.
// La limite est conservée pour être communiquée à l'appelant.
public class LimiteMissionsEnCoursException extends MissionPlannerException {

    private final int limite;

    public LimiteMissionsEnCoursException(int limite) {
        super("Limite atteinte : l'Alliance ne peut pas mener plus de " + limite + " missions en cours à la fois");
        this.limite = limite;
    }

    public int limite() {
        return limite;
    }
}
