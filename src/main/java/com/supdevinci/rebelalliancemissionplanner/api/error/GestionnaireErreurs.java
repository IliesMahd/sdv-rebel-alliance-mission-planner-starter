package com.supdevinci.rebelalliancemissionplanner.api.error;

import java.net.URI;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.supdevinci.rebelalliancemissionplanner.exception.CatalogueIndisponibleException;
import com.supdevinci.rebelalliancemissionplanner.exception.ElementIntrouvableException;
import com.supdevinci.rebelalliancemissionplanner.exception.EquipageTropNombreuxException;
import com.supdevinci.rebelalliancemissionplanner.exception.LimiteMissionsEnCoursException;
import com.supdevinci.rebelalliancemissionplanner.exception.MissionDejaTermineeException;
import com.supdevinci.rebelalliancemissionplanner.exception.ReferenceInconnueException;
import com.supdevinci.rebelalliancemissionplanner.exception.VaisseauDejaEngageException;

import jakarta.servlet.http.HttpServletRequest;

// Le seul endroit qui traduit les exceptions en réponses HTTP : les contrôleurs n'ont aucun try/catch.
// Toutes les erreurs sortent au format ProblemDetail (RFC 9457). En héritant de ResponseEntityExceptionHandler,
// les erreurs que Spring gère seul (URL inconnue, JSON illisible, mauvais verbe...) ont le même format.
// C'est aussi le seul endroit qui journalise les erreurs : WARN pour une requête refusée (4xx), ERROR pour un bug (500).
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

    // 409 : la mission est déjà dans l'état terminé (R5).
    @ExceptionHandler(MissionDejaTermineeException.class)
    public ProblemDetail missionDejaTerminee(MissionDejaTermineeException e, HttpServletRequest requete) {
        return probleme(requete, HttpStatus.CONFLICT, "Mission déjà terminée", e.getMessage());
    }

    // 409 : la limite de missions en cours est atteinte (R6). Comme R3, c'est l'état actuel qui bloque :
    // la même demande passera quand une mission sera terminée. La limite est renvoyée dans un champ dédié.
    @ExceptionHandler(LimiteMissionsEnCoursException.class)
    public ProblemDetail limiteMissionsEnCours(LimiteMissionsEnCoursException e, HttpServletRequest requete) {
        ProblemDetail probleme = probleme(requete, HttpStatus.CONFLICT, "Limite de missions atteinte", e.getMessage());
        probleme.setProperty("limite", e.limite());
        return probleme;
    }

    // 503 : une source extérieure (SWAPI) est injoignable ou trop lente. Ce n'est ni la faute du client, ni un bug :
    // la même requête passera quand la source répondra. Le client reçoit un message neutre, sans l'adresse de la source ;
    // la cause d'origine (avec cette adresse) part uniquement dans les logs.
    @ExceptionHandler(CatalogueIndisponibleException.class)
    public ProblemDetail catalogueIndisponible(CatalogueIndisponibleException e, HttpServletRequest requete) {
        LOG.warn("Service indisponible (503) {} {} : {} Cause : {}", requete.getMethod(), requete.getRequestURI(),
                e.getMessage(), e.getCause() == null ? "inconnue" : e.getCause().getMessage());
        return probleme(requete, HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible", e.getMessage());
    }

    // 500 : filet de sécurité pour tout le reste, c'est-à-dire un bug. Le client reçoit un message neutre,
    // le détail (message, cause, stack trace) part uniquement dans les logs.
    @ExceptionHandler(Exception.class)
    public ProblemDetail erreurInattendue(Exception e, HttpServletRequest requete) {
        LOG.error("Erreur inattendue sur {} {}", requete.getMethod(), requete.getRequestURI(), e);
        return probleme(requete, HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne", "Une erreur inattendue est survenue");
    }

    // 400 : le corps ne respecte pas les contraintes du DTO (@Valid). On liste chaque champ fautif.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders entetes,
                                                                  HttpStatusCode status, WebRequest requete) {
        Map<String, String> erreurs = new TreeMap<>();
        for (FieldError erreur : e.getBindingResult().getFieldErrors()) {
            erreurs.merge(erreur.getField(), erreur.getDefaultMessage(), (a, b) -> a + " ; " + b);
        }
        return requeteInvalide(e, erreurs, entetes, status, requete);
    }

    // 400 : un paramètre de la méthode (ex. @PathVariable @Positive long id) ne respecte pas sa contrainte.
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
                                                                            HttpHeaders entetes, HttpStatusCode status,
                                                                            WebRequest requete) {
        Map<String, String> erreurs = new TreeMap<>();
        e.getParameterValidationResults().forEach(resultat -> resultat.getResolvableErrors().forEach(erreur ->
                erreurs.merge(resultat.getMethodParameter().getParameterName(), erreur.getDefaultMessage(),
                        (a, b) -> a + " ; " + b)));
        return requeteInvalide(e, erreurs, entetes, status, requete);
    }

    // 400 : un paramètre de l'URL n'a pas le bon type (ex. /v1/missions/abc).
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders entetes,
                                                        HttpStatusCode status, WebRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(status,
                "La valeur « " + e.getValue() + " » n'est pas valide pour " + e.getPropertyName());
        probleme.setTitle("Requête invalide");
        return handleExceptionInternal(e, probleme, entetes, status, requete);
    }

    // 400 : le corps n'est pas du JSON lisible.
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e, HttpHeaders entetes,
                                                                  HttpStatusCode status, WebRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(status, "Le corps de la requête est illisible : JSON attendu");
        probleme.setTitle("Requête invalide");
        return handleExceptionInternal(e, probleme, entetes, status, requete);
    }

    private ResponseEntity<Object> requeteInvalide(Exception e, Map<String, String> erreurs, HttpHeaders entetes,
                                                   HttpStatusCode status, WebRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(status, "La requête contient des champs invalides");
        probleme.setTitle("Requête invalide");
        probleme.setProperty("erreurs", erreurs);
        return handleExceptionInternal(e, probleme, entetes, status, requete);
    }

    // Point de passage des erreurs gérées par Spring : on y ajoute l'URL concernée, comme pour les nôtres.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object corps, HttpHeaders entetes,
                                                             HttpStatusCode status, WebRequest requete) {
        ResponseEntity<Object> reponse = super.handleExceptionInternal(e, corps, entetes, status, requete);
        if (reponse != null && reponse.getBody() instanceof ProblemDetail probleme
                && requete instanceof ServletWebRequest requeteServlet) {
            probleme.setInstance(URI.create(requeteServlet.getRequest().getRequestURI()));
            signalerRefus(requeteServlet.getRequest(), probleme);
        }
        return reponse;
    }

    private static ProblemDetail probleme(HttpServletRequest requete, HttpStatus status, String titre, String detail) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(status, detail);
        probleme.setTitle(titre);
        probleme.setInstance(URI.create(requete.getRequestURI()));
        if (status.is4xxClientError()) {
            signalerRefus(requete, probleme);
        }
        return probleme;
    }

    // Une ligne par requête refusée : le code, la requête et la raison (avec les champs en cause s'il y en a).
    private static void signalerRefus(HttpServletRequest requete, ProblemDetail probleme) {
        Object erreurs = probleme.getProperties() == null ? null : probleme.getProperties().get("erreurs");
        LOG.warn("Requête refusée ({}) {} {} : {}{}", probleme.getStatus(), requete.getMethod(), requete.getRequestURI(),
                probleme.getDetail(), erreurs == null ? "" : " " + erreurs);
    }
}
