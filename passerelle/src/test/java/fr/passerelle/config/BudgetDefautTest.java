package fr.passerelle.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import fr.passerelle.cout.BudgetAgents;
import fr.passerelle.cout.DecisionBudget;

/**
 * E7, étape 2 : le budget par agent vient de la clé
 * passerelle.budget-agent (5.00 dans application.properties),
 * à ne pas confondre avec passerelle.cout-appel (0.10).
 */
@SpringBootTest
class BudgetDefautTest {

    @Autowired
    BudgetAgents budget;

    @Test
    void le_budget_par_agent_est_5() {
        assertEquals(DecisionBudget.ACCEPTE, budget.consommer("agent-config", new BigDecimal("5.00")));
        assertEquals(DecisionBudget.BUDGET_DEPASSE, budget.consommer("agent-config", new BigDecimal("0.01")));
    }
}
