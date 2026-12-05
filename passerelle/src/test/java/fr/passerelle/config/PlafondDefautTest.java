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
 * Sans surcharge : la valeur de application.properties (150.00).
 */
@SpringBootTest
class PlafondDefautTest {

    @Autowired
    ControlePlafond plafond;

    @Test
    void le_plafond_par_defaut_est_150() {
        assertTrue(plafond.autorise(new BigDecimal("150.00")));
        assertFalse(plafond.autorise(new BigDecimal("150.01")));
    }
}
