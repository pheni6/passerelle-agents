package fr.passerelle.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import fr.passerelle.limites.ControlePlafond;

/**
 * E2, étape 3 : le plafond n'est plus écrit dans le code ;
 * il vient de la clé passerelle.plafond.
 * Surcharge, comme le ferait une variable d'environnement en production.
 */
@SpringBootTest(properties = "passerelle.plafond=200.00")
class PlafondSurchargeTest {

    @Autowired
    ControlePlafond plafond;

    @Test
    void le_plafond_suit_la_configuration() {
        assertTrue(plafond.autorise(new BigDecimal("180.00")));
        assertFalse(plafond.autorise(new BigDecimal("200.01")));
    }
}
