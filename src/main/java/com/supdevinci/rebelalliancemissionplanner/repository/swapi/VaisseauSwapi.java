package com.supdevinci.rebelalliancemissionplanner.repository.swapi;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;

// Un vaisseau tel que SWAPI le renvoie : seuls les champs utiles sont lus, les autres sont ignorés.
// Objet distinct du modèle : le format de SWAPI (noms anglais, nombres en texte, identifiant dans l'URL)
// ne sort pas de ce package. versVaisseau() est le SEUL endroit qui convertit SWAPI → modèle.
@JsonIgnoreProperties(ignoreUnknown = true)
record VaisseauSwapi(String name, String passengers, String url) {

    private static final Logger LOG = LoggerFactory.getLogger(VaisseauSwapi.class);

    // SWAPI ne donne pas d'identifiant : il est le dernier segment de l'URL (".../starships/10/").
    private static final Pattern URL_VAISSEAU = Pattern.compile(".*/starships/(\\d+)/?");

    // Un nombre entier, avec ou sans séparateurs de milliers à l'anglaise ("843,342").
    private static final Pattern NOMBRE = Pattern.compile("\\d{1,3}(,\\d{3})+|\\d+");

    // "n/a" : le vaisseau n'est pas prévu pour des passagers.
    private static final String NON_APPLICABLE = "n/a";

    // La décision sur les données inexploitables est prise ici, et nulle part ailleurs :
    // - séparateurs de milliers : convertis ("843,342" → 843342) ;
    // - "n/a" : 0 passager, seul le pilote embarque (R2 reste vérifiable, du côté prudent) ;
    // - capacité inconnue ("unknown") ou mal formée, identifiant ou nom absent : le vaisseau est exclu du catalogue,
    //   avec un WARN. Inventer une capacité ferait accepter ou refuser des équipages au hasard.
    Optional<Vaisseau> versVaisseau() {
        OptionalInt id = identifiant(url);
        if (id.isEmpty()) {
            LOG.warn("Vaisseau SWAPI « {} » exclu : pas d'identifiant dans son URL ({})", name, url);
            return Optional.empty();
        }
        if (name == null || name.isBlank()) {
            LOG.warn("Vaisseau SWAPI {} exclu : nom absent", id.getAsInt());
            return Optional.empty();
        }
        OptionalInt capacite = capacitePassagers(passengers);
        if (capacite.isEmpty()) {
            LOG.warn("Vaisseau SWAPI {} « {} » exclu : capacité en passagers inexploitable ({})", id.getAsInt(), name, passengers);
            return Optional.empty();
        }
        return Optional.of(new Vaisseau(id.getAsInt(), name, capacite.getAsInt()));
    }

    static OptionalInt identifiant(String url) {
        if (url == null) {
            return OptionalInt.empty();
        }
        Matcher correspondance = URL_VAISSEAU.matcher(url.strip());
        return correspondance.matches() ? entier(correspondance.group(1)) : OptionalInt.empty();
    }

    static OptionalInt capacitePassagers(String valeur) {
        if (valeur == null) {
            return OptionalInt.empty();
        }
        String texte = valeur.strip();
        if (texte.equalsIgnoreCase(NON_APPLICABLE)) {
            return OptionalInt.of(0);
        }
        return NOMBRE.matcher(texte).matches() ? entier(texte.replace(",", "")) : OptionalInt.empty();
    }

    // Un nombre trop grand pour un int est traité comme mal formé, plutôt que de faire planter la conversion.
    private static OptionalInt entier(String chiffres) {
        try {
            return OptionalInt.of(Integer.parseInt(chiffres));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
