package fr.passerelle.cout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

/**
 * E7, étape 1 : budget par agent, coupure automatique, arrêt d'urgence.
 *
 * Règles :
 * - chaque agent a le même budget (en euros) ;
 * - une consommation qui ferait dépasser le budget est refusée
 *   (BUDGET_DEPASSE) et l'agent est COUPÉ : un agent qui tente
 *   de dépasser est suspect (boucle), il attend un humain ;
 * - un agent coupé est refusé (AGENT_COUPE), même pour 0,01 € ;
 * - retablir(agent) remet son compteur à zéro et lève la coupure ;
 * - l'arrêt d'urgence refuse TOUT, pour tous les agents
 *   (ARRET_URGENCE), et passe avant la coupure ;
 * - une consommation refusée n'est jamais comptée.
 */
class BudgetAgentsTest {

    private static BigDecimal eur(String montant) {
        return new BigDecimal(montant);
    }

    private final BudgetAgents budget = new BudgetAgents(eur("10.00"));

    @Test
    void une_consommation_sous_le_budget_est_acceptee_et_comptee() {
        assertEquals(DecisionBudget.ACCEPTE, budget.consommer("a", eur("4.00")));
        assertEquals(0, eur("4.00").compareTo(budget.consomme("a")));
    }

    @Test
    void atteindre_exactement_le_budget_est_accepte() {
        budget.consommer("a", eur("6.00"));
        assertEquals(DecisionBudget.ACCEPTE, budget.consommer("a", eur("4")));
        assertEquals(0, eur("10").compareTo(budget.consomme("a")));
    }

    @Test
    void depasser_le_budget_est_refuse_et_pas_compte() {
        budget.consommer("a", eur("8.00"));
        assertEquals(DecisionBudget.BUDGET_DEPASSE, budget.consommer("a", eur("3.00")));
        assertEquals(0, eur("8.00").compareTo(budget.consomme("a")));
    }

    @Test
    void apres_un_depassement_l_agent_est_coupe_meme_pour_un_centime() {
        budget.consommer("a", eur("11.00"));
        assertTrue(budget.estCoupe("a"));
        assertEquals(DecisionBudget.AGENT_COUPE, budget.consommer("a", eur("0.01")));
    }

    @Test
    void les_budgets_des_agents_sont_independants() {
        budget.consommer("a", eur("11.00"));
        assertEquals(DecisionBudget.ACCEPTE, budget.consommer("b", eur("9.00")));
        assertFalse(budget.estCoupe("b"));
    }

    @Test
    void un_agent_inconnu_n_a_rien_consomme() {
        assertEquals(0, BigDecimal.ZERO.compareTo(budget.consomme("jamais-vu")));
        assertFalse(budget.estCoupe("jamais-vu"));
    }

    @Test
    void retablir_remet_le_compteur_a_zero_et_leve_la_coupure() {
        budget.consommer("a", eur("9.00"));
        budget.consommer("a", eur("2.00"));
        budget.retablir("a");
        assertFalse(budget.estCoupe("a"));
        assertEquals(0, BigDecimal.ZERO.compareTo(budget.consomme("a")));
        assertEquals(DecisionBudget.ACCEPTE, budget.consommer("a", eur("10.00")));
    }

    @Test
    void l_arret_d_urgence_refuse_tous_les_agents_sans_compter() {
        budget.arretUrgence();
        assertTrue(budget.estArrete());
        assertEquals(DecisionBudget.ARRET_URGENCE, budget.consommer("a", eur("1.00")));
        assertEquals(DecisionBudget.ARRET_URGENCE, budget.consommer("nouveau", eur("0.00")));
        assertEquals(0, BigDecimal.ZERO.compareTo(budget.consomme("a")));
    }

    @Test
    void l_arret_d_urgence_passe_avant_la_coupure() {
        budget.consommer("a", eur("11.00"));
        budget.arretUrgence();
        assertEquals(DecisionBudget.ARRET_URGENCE, budget.consommer("a", eur("1.00")));
    }

    @Test
    void lever_l_arret_rend_la_main_aux_agents() {
        budget.arretUrgence();
        budget.leverArret();
        assertFalse(budget.estArrete());
        assertEquals(DecisionBudget.ACCEPTE, budget.consommer("a", eur("1.00")));
    }

    @Test
    void un_cout_nul_est_accepte() {
        assertEquals(DecisionBudget.ACCEPTE, budget.consommer("a", BigDecimal.ZERO));
    }

    @Test
    void entrees_invalides_refusees() {
        assertThrows(IllegalArgumentException.class, () -> budget.consommer("a", null));
        assertThrows(IllegalArgumentException.class, () -> budget.consommer("a", eur("-1.00")));
        assertThrows(IllegalArgumentException.class, () -> budget.consommer(null, eur("1.00")));
        assertThrows(IllegalArgumentException.class, () -> budget.consommer(" ", eur("1.00")));
    }

    @Test
    void budget_invalide_refuse_au_demarrage() {
        assertThrows(IllegalArgumentException.class, () -> new BudgetAgents(null));
        assertThrows(IllegalArgumentException.class, () -> new BudgetAgents(BigDecimal.ZERO));
    }

    @Test
    void cinquante_appels_simultanes_ne_depassent_jamais_le_budget() throws Exception {
        int n = 50;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<DecisionBudget>> resultats = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            resultats.add(pool.submit(() -> {
                depart.await();
                return budget.consommer("a", eur("1.00"));
            }));
        }
        depart.countDown();
        int acceptes = 0;
        for (Future<DecisionBudget> r : resultats) {
            if (r.get() == DecisionBudget.ACCEPTE) {
                acceptes++;
            }
        }
        pool.shutdown();

        assertEquals(10, acceptes);
        assertEquals(0, eur("10.00").compareTo(budget.consomme("a")));
    }
}
