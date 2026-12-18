package com.supdevinci.rebelalliancemissionplanner.repository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.supdevinci.rebelalliancemissionplanner.model.Mission;
import com.supdevinci.rebelalliancemissionplanner.model.StatutMission;

import tools.jackson.databind.json.JsonMapper;

// Stockage dans un fichier JSON : les missions survivent au redémarrage de l'application.
// Choisi par configuration (mission-planner.missions.stockage: fichier) ; le service ne voit que MissionRepository.
// Le fichier est lu une seule fois, au démarrage. Les lectures se font ensuite sur une copie en mémoire,
// et le fichier est réécrit en entier à chaque modification (save, update).
@Repository
@ConditionalOnProperty(name = "mission-planner.missions.stockage", havingValue = "fichier")
public class MissionRepositoryFichier implements MissionRepository {

    private static final Logger LOG = LoggerFactory.getLogger(MissionRepositoryFichier.class);

    // Un mapper propre au fichier : changer la configuration JSON de l'API ne change pas le format du fichier.
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path fichier;
    // LinkedHashMap : accès direct par identifiant, et findAll() conserve l'ordre de création.
    private Map<Long, Mission> missions = new LinkedHashMap<>();
    private long prochainId = 1;

    public MissionRepositoryFichier(@Value("${mission-planner.missions.fichier}") Path fichier) {
        this.fichier = fichier;
        if (Files.exists(fichier)) {
            charger();
        } else {
            // Premier lancement : aucune mission. Le fichier (et son dossier) sera créé à la première écriture.
            LOG.info("Fichier des missions {} absent : démarrage sans mission", fichier.toAbsolutePath());
        }
    }

    @Override
    public Mission save(Mission mission) {
        if (mission.id() != null) {
            throw new IllegalArgumentException("La mission « " + mission.nom() + " » est déjà enregistrée (" + mission.id() + ")");
        }
        Mission enregistree = mission.avecId(prochainId);
        enregistrer(enregistree);
        prochainId++;
        return enregistree;
    }

    @Override
    public Optional<Mission> findById(long id) {
        return Optional.ofNullable(missions.get(id));
    }

    @Override
    public List<Mission> findAll() {
        return List.copyOf(missions.values());
    }

    @Override
    public Mission update(Mission mission) {
        if (mission.id() == null || !missions.containsKey(mission.id())) {
            throw new IllegalArgumentException("La mission « " + mission.nom() + " » n'est pas enregistrée (" + mission.id() + ")");
        }
        enregistrer(mission);
        return mission;
    }

    @Override
    public List<Mission> findByVaisseauId(int vaisseauId) {
        return missions.values().stream()
                .filter(mission -> mission.vaisseauId() == vaisseauId)
                .toList();
    }

    private void charger() {
        ContenuFichier contenu = JSON.readValue(fichier, ContenuFichier.class);
        for (MissionFichier mission : contenu.missions()) {
            missions.put(mission.id(), mission.versMission());
        }
        // Les identifiants reprennent après le plus grand déjà attribué : jamais deux missions avec le même.
        prochainId = missions.keySet().stream().mapToLong(Long::longValue).max().orElse(0) + 1;
        LOG.info("{} mission(s) chargée(s) depuis {}", missions.size(), fichier.toAbsolutePath());
    }

    // Le fichier est écrit avant de mettre à jour la copie en mémoire : si l'écriture échoue,
    // la mémoire reste identique au fichier, et l'erreur remonte (500 pour le client).
    private void enregistrer(Mission mission) {
        Map<Long, Mission> nouvelEtat = new LinkedHashMap<>(missions);
        nouvelEtat.put(mission.id(), mission);
        ecrire(nouvelEtat.values());
        missions = nouvelEtat;
    }

    private void ecrire(Collection<Mission> aEcrire) {
        try {
            Path dossier = fichier.toAbsolutePath().getParent();
            if (dossier != null) {
                Files.createDirectories(dossier);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de créer le dossier du fichier des missions " + fichier.toAbsolutePath(), e);
        }
        List<MissionFichier> contenu = aEcrire.stream().map(MissionFichier::depuis).toList();
        JSON.writerWithDefaultPrettyPrinter().writeValue(fichier, new ContenuFichier(contenu));
    }

    // Le format du fichier, distinct du modèle : renommer un champ de Mission ne change pas le fichier,
    // seule la conversion ci-dessous est à adapter. Une liste dans un objet, comme dans l'API : on peut ajouter des champs.
    record ContenuFichier(List<MissionFichier> missions) {

        ContenuFichier {
            missions = missions == null ? List.of() : List.copyOf(missions);
        }
    }

    record MissionFichier(long id, String nom, int planeteId, int vaisseauId, List<Integer> equipageIds, StatutMission statut) {

        static MissionFichier depuis(Mission mission) {
            return new MissionFichier(mission.id(), mission.nom(), mission.planeteId(), mission.vaisseauId(),
                    mission.equipageIds(), mission.statut());
        }

        // Passe par le constructeur de Mission : une mission invalide dans le fichier est refusée au chargement.
        Mission versMission() {
            return new Mission(id, nom, planeteId, vaisseauId, equipageIds, statut);
        }
    }
}
