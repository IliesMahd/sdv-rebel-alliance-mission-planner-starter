package com.supdevinci.rebelalliancemissionplanner.exception;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;

// R5 : une mission terminée ne peut pas être terminée une seconde fois.
public class MissionDejaTermineeException extends MissionPlannerException {

    public MissionDejaTermineeException(Mission mission) {
        super("La mission « " + mission.nom() + " » (" + mission.id() + ") est déjà terminée");
    }
}
