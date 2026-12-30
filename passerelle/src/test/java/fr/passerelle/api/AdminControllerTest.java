package fr.passerelle.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import fr.passerelle.audit.EntreeAudit;
import fr.passerelle.audit.JournalAudit;
import fr.passerelle.cout.BudgetAgents;
import fr.passerelle.cout.DecisionBudget;
import fr.passerelle.donnees.Masqueur;
import fr.passerelle.droits.ControleDroits;
import fr.passerelle.idempotence.RegistreIdempotence;
import fr.passerelle.limites.ControlePlafond;
import fr.passerelle.validation.FileValidation;
import fr.passerelle.validation.RegleValidation;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * E7, étape 2b : les routes d'administration du budget.
 *
 * POST   /admin/arret-urgence          → 200 {"action":"ARRET_URGENCE_ACTIF","agent":null}
 * DELETE /admin/arret-urgence          → 200 {"action":"ARRET_URGENCE_LEVE","agent":null}
 * POST   /admin/agents/{agent}/retablir → 200 {"action":"AGENT_RETABLI","agent":"..."}
 *
 * Chaque action est écrite au journal d'audit :
 * {"admin":"ARRET_URGENCE_ACTIF","agent":null}
 *
 * Limite v1 (à écrire dans le README) : ces routes ne sont pas protégées.
 */
class AdminControllerTest {

    private final JournalAudit journal = new JournalAudit();
    private final BudgetAgents budget = new BudgetAgents(new BigDecimal("1.00"));

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new AdminController(budget, journal),
            new PasserelleController(
                    new ControleDroits(Map.of("agent-contestation", Set.of("rembourser"))),
                    new ControlePlafond(new BigDecimal("150.00")),
                    new RegistreIdempotence(),
                    journal,
                    new FileValidation(Duration.ofMinutes(30), Clock.systemUTC()),
                    new RegleValidation(new BigDecimal("100.00")),
                    new Masqueur(),
                    budget,
                    new BigDecimal("0.40"), new CompteurDecisions(new SimpleMeterRegistry())))
            .build();

    private String derniereEntree() {
        List<EntreeAudit> entrees = journal.entrees();
        return entrees.get(entrees.size() - 1).contenu();
    }

    @Test
    void declencher_l_arret_d_urgence() throws Exception {
        mvc.perform(post("/admin/arret-urgence"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("ARRET_URGENCE_ACTIF"));
        assertThat(budget.estArrete()).isTrue();
    }

    @Test
    void lever_l_arret_d_urgence() throws Exception {
        budget.arretUrgence();
        mvc.perform(delete("/admin/arret-urgence"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("ARRET_URGENCE_LEVE"));
        assertThat(budget.estArrete()).isFalse();
    }

    @Test
    void retablir_un_agent_coupe() throws Exception {
        budget.consommer("agent-x", new BigDecimal("2.00"));
        assertThat(budget.estCoupe("agent-x")).isTrue();

        mvc.perform(post("/admin/agents/agent-x/retablir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("AGENT_RETABLI"))
                .andExpect(jsonPath("$.agent").value("agent-x"));

        assertThat(budget.estCoupe("agent-x")).isFalse();
        assertThat(budget.consomme("agent-x")).isEqualByComparingTo("0");
        assertThat(budget.consommer("agent-x", new BigDecimal("0.50"))).isEqualTo(DecisionBudget.ACCEPTE);
    }

    @Test
    void chaque_action_d_admin_est_journalisee() throws Exception {
        mvc.perform(post("/admin/arret-urgence"));
        assertThat(derniereEntree()).isEqualTo("{\"admin\":\"ARRET_URGENCE_ACTIF\",\"agent\":null}");

        mvc.perform(delete("/admin/arret-urgence"));
        assertThat(derniereEntree()).isEqualTo("{\"admin\":\"ARRET_URGENCE_LEVE\",\"agent\":null}");

        mvc.perform(post("/admin/agents/agent-x/retablir"));
        assertThat(derniereEntree()).isEqualTo("{\"admin\":\"AGENT_RETABLI\",\"agent\":\"agent-x\"}");

        assertThat(journal.verifier()).isTrue();
    }

    @Test
    void un_nom_d_agent_piege_ne_cree_pas_de_champ() throws Exception {
        String piege = "x\",\"admin\":\"ARRET_URGENCE_LEVE";
        mvc.perform(post("/admin/agents/{agent}/retablir", piege)).andExpect(status().isOk());

        JsonNode relu = JsonMapper.shared().readTree(derniereEntree());
        assertThat(relu.size()).isEqualTo(2);
        assertThat(relu.get("admin").asString()).isEqualTo("AGENT_RETABLI");
        assertThat(relu.get("agent").asString()).isEqualTo(piege);
    }

    @Test
    void de_bout_en_bout_arret_puis_levee() throws Exception {
        String json = """
                {"agent":"agent-contestation","dossierEnCours":"D-1","dossierDemande":"D-1",
                 "montant":50.00,"commentaire":"","versionModele":"m1"}
                """;

        mvc.perform(post("/admin/arret-urgence"));
        mvc.perform(post("/outils/rembourser").header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isServiceUnavailable());

        mvc.perform(delete("/admin/arret-urgence"));
        mvc.perform(post("/outils/rembourser").header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());
    }
}
