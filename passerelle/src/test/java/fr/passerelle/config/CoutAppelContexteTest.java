package fr.passerelle.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import fr.passerelle.api.Demande;
import fr.passerelle.api.PasserelleController;
import fr.passerelle.cout.BudgetAgents;

/**
 * E7, étape 2 : dans l'application réelle, chaque appel coûte
 * passerelle.cout-appel (0.10), pas passerelle.budget-agent (5.00).
 * Les tests du contrôleur ne le voient pas : ils passent le coût
 * à la main. Ce test passe par le contrôleur créé par Spring.
 */
@SpringBootTest
class CoutAppelContexteTest {

    @Autowired
    PasserelleController controleur;

    @Autowired
    BudgetAgents budget;

    @Test
    void chaque_appel_coute_le_tarif_configure() {
        Demande d = new Demande("agent-contestation", "D-1", "D-1",
                new BigDecimal("50.00"), "", "m1");
        BigDecimal avant = budget.consomme("agent-contestation");

        controleur.rembourser(d, UUID.randomUUID().toString());
        controleur.rembourser(d, UUID.randomUUID().toString());

        assertEquals(0, avant.add(new BigDecimal("0.20"))
                .compareTo(budget.consomme("agent-contestation")));
    }
}
