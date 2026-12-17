package com.supdevinci.rebelalliancemissionplanner.service;

import com.supdevinci.rebelalliancemissionplanner.model.Personnage;
import com.supdevinci.rebelalliancemissionplanner.model.Planete;
import com.supdevinci.rebelalliancemissionplanner.model.Vaisseau;
import com.supdevinci.rebelalliancemissionplanner.repository.PersonnageRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.PlaneteRepositoryInMemory;
import com.supdevinci.rebelalliancemissionplanner.repository.VaisseauRepositoryInMemory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogueServiceTest {

    private final CatalogueService service = new CatalogueService(
            new VaisseauRepositoryInMemory(),
            new PlaneteRepositoryInMemory(),
            new PersonnageRepositoryInMemory());

    @Test
    void listerLesVaisseauxRenvoieToutLeCatalogue() {
        List<Vaisseau> vaisseaux = service.listerVaisseaux();

        assertEquals(4, vaisseaux.size());
        assertTrue(vaisseaux.contains(new Vaisseau(10, "Millennium Falcon", 6)));
    }

    @Test
    void listerLesPlanetesRenvoieToutLeCatalogue() {
        List<Planete> planetes = service.listerPlanetes();

        assertEquals(4, planetes.size());
        assertTrue(planetes.contains(new Planete(2, "Alderaan")));
    }

    @Test
    void listerLesPersonnagesRenvoieToutLeCatalogue() {
        List<Personnage> personnages = service.listerPersonnages();

        assertEquals(9, personnages.size());
        assertTrue(personnages.contains(new Personnage(13, "Chewbacca")));
    }
}
