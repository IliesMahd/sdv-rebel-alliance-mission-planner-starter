package com.supdevinci.rebelalliancemissionplanner.api.error;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.exception.EquipageTropNombreuxException;
import com.supdevinci.rebelalliancemissionplanner.exception.ReferenceInconnueException;
import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;

import jakarta.servlet.http.HttpServletRequest;

// Le seul endroit qui traduit les exceptions en réponses HTTP : les contrôleurs n'ont aucun try/catch.
// Toutes les erreurs sortent au format ProblemDetail (RFC 9457). En héritant de ResponseEntityExceptionHandler,
// les erreurs que Spring gère seul (URL inconnue, JSON illisible, mauvais verbe...) ont le même format.
@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreurs.class);

    // 404 : la ressource demandée n'existe pas.
    @ExceptionHandler(ElementIntrouvableException.class)
    public ProblemDetail introuvable(ElementIntrouvableException e, HttpServletRequest requete) {
        return probleme(requete, HttpStatus.NOT_FOUND, "Élément introuvable", e.getMessage());
    }

    // 422 : la demande est bien formée, mais désigne un élément du catalogue qui n'existe pas (R1).
    @ExceptionHandler(ReferenceInconnueException.class)
    public ProblemDetail referenceInconnue(ReferenceInconnueException e, HttpServletRequest requete) {
        return probleme(requete, HttpStatus.UNPROCESSABLE_CONTENT, "Référence inconnue", e.getMessage());
    }

    // 422 : la demande est bien formée, mais une règle métier la refuse (R2).
    @ExceptionHandler(EquipageTropNombreuxException.class)
    public ProblemDetail equipageTropNombreux(EquipageTropNombreuxException e, HttpServletRequest requete) {
        return probleme(requete, HttpStatus.UNPROCESSABLE_CONTENT, "Équipage trop nombreux", e.getMessage());
    }

    // 409 : la demande entre en conflit avec l'état actuel (R3). Elle passera quand le vaisseau sera libéré.
    @ExceptionHandler(VaisseauDejaEngageException.class)
    public ProblemDetail vaisseauDejaEngage(VaisseauDejaEngageException e, HttpServletRequest requete) {
        return probleme(requete, HttpStatus.CONFLICT, "Vaisseau déjà engagé", e.getMessage());
    }

    // 500 : filet de sécurité pour tout le reste, c'est-à-dire un bug. Le client reçoit un message neutre,
    // le détail (message, cause, stack trace) part uniquement dans les logs.
    @ExceptionHandler(Exception.class)
    public ProblemDetail erreurInattendue(Exception e, HttpServletRequest requete) {
        LOG.error("Erreur inattendue", e);
        return probleme(requete, HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne", "Une erreur inattendue est survenue");
    }

    // Point de passage des erreurs gérées par Spring : on y ajoute l'URL concernée, comme pour les nôtres.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object corps, HttpHeaders entetes,
                                                             HttpStatusCode status, WebRequest requete) {
        ResponseEntity<Object> reponse = super.handleExceptionInternal(e, corps, entetes, status, requete);
        if (reponse != null && reponse.getBody() instanceof ProblemDetail probleme
                && requete instanceof ServletWebRequest requeteServlet) {
            probleme.setInstance(URI.create(requeteServlet.getRequest().getRequestURI()));
        }
        return reponse;
    }

    private static ProblemDetail probleme(HttpServletRequest requete, HttpStatus status, String titre, String detail) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(status, detail);
        probleme.setTitle(titre);
        probleme.setInstance(URI.create(requete.getRequestURI()));
        return probleme;
    }
}
