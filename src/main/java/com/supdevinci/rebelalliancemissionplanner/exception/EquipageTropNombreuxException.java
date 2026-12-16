package com.supdevinci.rebelalliancemissionplanner.exception;

import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

// R2 : l'équipage dépasse la capacité du vaisseau (un pilote + ses passagers).
public class EquipageTropNombreuxException extends MissionPlannerException {

    public EquipageTropNombreuxException(Vaisseau vaisseau, int tailleEquipage) {
        super("Équipage trop nombreux pour le vaisseau " + vaisseau.nom() + " (" + vaisseau.id() + ") : "
                + tailleEquipage + " personnes pour 1 pilote et " + vaisseau.capacitePassagers() + " passager(s)");
    }
}
