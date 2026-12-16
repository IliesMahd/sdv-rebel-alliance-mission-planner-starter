package com.supdevinci.rebelalliancemissionplanner.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaisseauTest {

    private final Vaisseau faucon = new Vaisseau(10, "Millennium Falcon", 6);
    private final Vaisseau xWing = new Vaisseau(12, "X-wing", 0);

    @Test
    void unVaisseauAccueilleSesPassagersPlusUnPilote() {
        assertEquals(7, faucon.nombreMaxPersonnes());
        assertEquals(1, xWing.nombreMaxPersonnes());
    }

    @Test
    void unEquipageDeCapacitePlusUnPeutEmbarquer() {
        assertTrue(faucon.peutEmbarquer(7));
        assertTrue(xWing.peutEmbarquer(1));
    }

    @Test
    void unEquipageDeCapacitePlusDeuxNePeutPasEmbarquer() {
        assertFalse(faucon.peutEmbarquer(8));
        assertFalse(xWing.peutEmbarquer(2));
    }
}
