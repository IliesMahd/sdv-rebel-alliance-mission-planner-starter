package com.supdevinci.rebelalliancemissionplanner.exception;

// Ancêtre commun des erreurs métier de l'application : permet de toutes les attraper d'un coup.
// Abstraite : on lève toujours une erreur précise, jamais l'ancêtre lui-même.
public abstract class MissionPlannerException extends RuntimeException {

    protected MissionPlannerException(String message) {
        super(message);
    }
}
