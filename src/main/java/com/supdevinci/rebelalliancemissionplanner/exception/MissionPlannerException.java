package com.supdevinci.rebelalliancemissionplanner.exception;

// Ancêtre commun des erreurs métier de l'application : permet de toutes les attraper d'un coup.
// Abstraite : on lève toujours une erreur précise, jamais l'ancêtre lui-même.
public abstract class MissionPlannerException extends RuntimeException {

    protected MissionPlannerException(String message) {
        super(message);
    }

    // Pour une erreur provoquée par une autre (ex. SWAPI injoignable) : la cause d'origine est conservée pour les logs.
    protected MissionPlannerException(String message, Throwable cause) {
        super(message, cause);
    }
}
