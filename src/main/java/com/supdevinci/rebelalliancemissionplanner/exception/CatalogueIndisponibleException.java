package com.supdevinci.rebelalliancemissionplanner.exception;

// Le catalogue (ex. les vaisseaux lus depuis SWAPI) ne peut pas être consulté : source injoignable, trop lente ou
// réponse inexploitable. À ne pas confondre avec un élément introuvable : ici on ne sait pas si l'élément existe.
// Le message reste neutre (il part au client) ; le détail technique, avec l'adresse de la source, est dans la cause.
public class CatalogueIndisponibleException extends MissionPlannerException {

    public CatalogueIndisponibleException(String catalogue, Throwable cause) {
        super("Le catalogue des " + catalogue + " est momentanément indisponible, réessayez plus tard", cause);
    }
}
