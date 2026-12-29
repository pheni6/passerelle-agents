package fr.passerelle.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.passerelle.observabilite.CompteurDecisions;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import fr.passerelle.audit.EntreeAudit;
import fr.passerelle.audit.JournalAudit;
import fr.passerelle.cout.BudgetAgents;
import fr.passerelle.donnees.Masqueur;
import fr.passerelle.droits.ControleDroits;
import fr.passerelle.idempotence.RegistreIdempotence;
import fr.passerelle.limites.ControlePlafond;
import fr.passerelle.validation.FileValidation;
import fr.passerelle.validation.RegleValidation;

/**
 * E7, étape 2 : le budget est branché dans la passerelle.
 *
 * Le coût n'est PAS annoncé par l'agent (il pourrait mentir) :
 * chaque appel d'outil coûte un tarif fixé dans la configuration
 * de la passerelle (passerelle.cout-appel).
 *
 * Ordre des contrôles :
 * 1. arrêt d'urgence → 503 ARRET_URGENCE (avant tout, même sans clé) ;
 * 2. clé absente → 400 ; 3. droits → 403 ;
 * 4. budget : l'appel est compté, dépassement → 429 BUDGET_DEPASSE,
 *    puis 429 AGENT_COUPE tant que l'agent n'est pas rétabli ;
 * 5. plafond, idempotence, validation comme avant.
 *
 * Un agent sans droit ne consomme rien. Un appel refusé ensuite
 * (plafond, doublon) a quand même coûté : c'est la boucle d'un agent
 * qui insiste qu'on veut arrêter.
 */
class PasserelleControllerBudgetTest {

    private final JournalAudit journal = new JournalAudit();

    // budget 1.00 par agent, 0.40 par appel : 2 appels passent, le 3e dépasse
    private final BudgetAgents budget = new BudgetAgents(new BigDecimal("1.00"));

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new PasserelleController(
                    new ControleDroits(Map.of(
                            "agent-contestation", Set.of("rembourser"),
                            "agent-b", Set.of("rembourser"))),
                    new ControlePlafond(new BigDecimal("150.00")),
                    new RegistreIdempotence(),
                    journal,
                    new FileValidation(Duration.ofMinutes(30), Clock.systemUTC()),
                    new RegleValidation(new BigDecimal("100.00")),
                    new Masqueur(),
                    budget,
                    new BigDecimal("0.40"), new CompteurDecisions(new SimpleMeterRegistry())))
            .build();

    private ResultActions envoyer(String agent, String cle, String montant) throws Exception {
        String json = """
                {
                  "agent": "%s",
                  "dossierEnCours": "DOSSIER-42",
                  "dossierDemande": "DOSSIER-42",
                  "montant": %s,
                  "commentaire": ""
                }
                """.formatted(agent, montant);
        var requete = post("/outils/rembourser")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
        if (cle != null) {
            requete = requete.header("Idempotency-Key", cle);
        }
        return mvc.perform(requete);
    }

    private ResultActions envoyer(String agent) throws Exception {
        return envoyer(agent, UUID.randomUUID().toString(), "50.00");
    }

    private String derniereEntree() {
        List<EntreeAudit> entrees = journal.entrees();
        return entrees.get(entrees.size() - 1).contenu();
    }

    @Test
    void deux_appels_dans_le_budget_passent() throws Exception {
        envoyer("agent-contestation").andExpect(status().isOk());
        envoyer("agent-contestation").andExpect(status().isOk());
        assertThat(budget.consomme("agent-contestation")).isEqualByComparingTo("0.80");
    }

    @Test
    void le_troisieme_appel_depasse_le_budget_429() throws Exception {
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        envoyer("agent-contestation")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.decision").value("REFUSE"))
                .andExpect(jsonPath("$.motif").value("BUDGET_DEPASSE"));
    }

    @Test
    void apres_le_depassement_l_agent_reste_coupe() throws Exception {
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        envoyer("agent-contestation")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.motif").value("AGENT_COUPE"));
    }

    @Test
    void un_agent_coupe_ne_bloque_pas_les_autres() throws Exception {
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        envoyer("agent-b").andExpect(status().isOk());
    }

    @Test
    void un_agent_sans_droit_ne_consomme_rien() throws Exception {
        envoyer("agent-inconnu").andExpect(status().isForbidden());
        assertThat(budget.consomme("agent-inconnu")).isEqualByComparingTo("0");
    }

    @Test
    void un_appel_refuse_par_le_plafond_a_quand_meme_coute() throws Exception {
        envoyer("agent-contestation", UUID.randomUUID().toString(), "500.00")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.motif").value("PLAFOND"));
        assertThat(budget.consomme("agent-contestation")).isEqualByComparingTo("0.40");
    }

    @Test
    void le_refus_budget_est_journalise() throws Exception {
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        assertThat(derniereEntree())
                .contains("\"agent\":\"agent-contestation\"")
                .contains("\"decision\":\"REFUSE\"")
                .contains("\"motif\":\"BUDGET_DEPASSE\"");
    }

    @Test
    void un_refus_budget_ne_consomme_pas_la_cle_d_idempotence() throws Exception {
        envoyer("agent-contestation");
        envoyer("agent-contestation");
        String cle = UUID.randomUUID().toString();
        envoyer("agent-contestation", cle, "50.00").andExpect(status().isTooManyRequests());

        budget.retablir("agent-contestation");

        envoyer("agent-contestation", cle, "50.00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("AUTORISE"));
    }

    @Test
    void arret_d_urgence_bloque_tout_le_monde_503() throws Exception {
        budget.arretUrgence();
        envoyer("agent-contestation")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.decision").value("REFUSE"))
                .andExpect(jsonPath("$.motif").value("ARRET_URGENCE"));
        envoyer("agent-b").andExpect(status().isServiceUnavailable());
    }

    @Test
    void arret_d_urgence_passe_avant_la_cle_absente() throws Exception {
        budget.arretUrgence();
        envoyer("agent-contestation", null, "50.00")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.motif").value("ARRET_URGENCE"));
    }

    @Test
    void arret_d_urgence_ne_consomme_rien_et_est_journalise() throws Exception {
        budget.arretUrgence();
        envoyer("agent-contestation");
        assertThat(budget.consomme("agent-contestation")).isEqualByComparingTo("0");
        assertThat(derniereEntree()).contains("\"motif\":\"ARRET_URGENCE\"");
    }

    @Test
    void apres_levee_de_l_arret_les_appels_repassent() throws Exception {
        budget.arretUrgence();
        envoyer("agent-contestation").andExpect(status().isServiceUnavailable());
        budget.leverArret();
        envoyer("agent-contestation").andExpect(status().isOk());
    }
}
