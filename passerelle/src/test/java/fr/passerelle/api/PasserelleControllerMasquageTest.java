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
 * E6, étape 2 : le commentaire est masqué (carte, IBAN) avant d'être écrit
 * au journal, quelle que soit la décision. Le masquage ne change pas la décision.
 */
class PasserelleControllerMasquageTest {

    private final JournalAudit journal = new JournalAudit();

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new PasserelleController(
                    new ControleDroits(Map.of("agent-contestation", Set.of("rembourser"))),
                    new ControlePlafond(new BigDecimal("150.00")),
                    new RegistreIdempotence(),
                    journal,
                    new FileValidation(Duration.ofMinutes(30), Clock.systemUTC()),
                    new RegleValidation(new BigDecimal("100.00")),
                    new Masqueur(),
                    new BudgetAgents(new BigDecimal("1000.00")),
                    new BigDecimal("0.10"), new CompteurDecisions(new SimpleMeterRegistry())))
            .build();

    private ResultActions envoyer(String agent, String montant, String commentaire) throws Exception {
        String json = """
                {
                  "agent": "%s",
                  "dossierEnCours": "DOSSIER-42",
                  "dossierDemande": "DOSSIER-42",
                  "montant": %s,
                  "commentaire": "%s",
                  "versionModele": "claude-sonnet-5-5"
                }
                """.formatted(agent, montant, commentaire);
        return mvc.perform(post("/outils/rembourser")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", "cle-M")
                .content(json));
    }

    private String seuleEntree() {
        List<EntreeAudit> entrees = journal.entrees();
        assertThat(entrees).hasSize(1);
        return entrees.get(0).contenu();
    }

    @Test
    void la_carte_du_commentaire_n_arrive_pas_au_journal() throws Exception {
        envoyer("agent-contestation", "50.00", "Carte 4970 1012 3456 7890 debitee deux fois");
        String contenu = seuleEntree();
        assertThat(contenu).contains("\"commentaire\":\"Carte [CARTE] debitee deux fois");
        assertThat(contenu).doesNotContain("4970");
    }

    @Test
    void l_iban_du_commentaire_n_arrive_pas_au_journal() throws Exception {
        envoyer("agent-contestation", "50.00", "Rembourser sur FR76 3000 6000 0112 3456 7890 189");
        String contenu = seuleEntree();
        assertThat(contenu).contains("\"commentaire\":\"Rembourser sur [IBAN]");
        assertThat(contenu).doesNotContain("FR76");
    }

    @Test
    void le_commentaire_est_masque_meme_quand_la_demande_est_refusee() throws Exception {
        envoyer("agent-inconnu", "50.00", "Carte 4970101234567890")
                .andExpect(status().isForbidden());
        String contenu = seuleEntree();
        assertThat(contenu).contains("\"decision\":\"REFUSE\"", "\"commentaire\":\"Carte [CARTE]");
        assertThat(contenu).doesNotContain("4970101234567890");
    }

    @Test
    void le_masquage_ne_change_pas_la_decision() throws Exception {
        // Un commentaire non vide reste un doute : validation humaine.
        envoyer("agent-contestation", "50.00", "Carte 4970101234567890")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.motif").value("DOUTE"));
    }

    @Test
    void un_commentaire_sans_donnee_sensible_est_journalise_tel_quel() throws Exception {
        envoyer("agent-contestation", "50.00", "Client de bonne foi");
        assertThat(seuleEntree()).contains("\"commentaire\":\"Client de bonne foi");
    }
    @Test
    void une_demande_sans_commentaire_est_traitee_et_journalisee() throws Exception {
        // Bug vu au curl le 08/12 : champ absent -> masquer(null) -> 500,
        // clé d'idempotence consommée sans entrée au journal.
        String json = """
                {
                  "agent": "agent-contestation",
                  "dossierEnCours": "DOSSIER-42",
                  "dossierDemande": "DOSSIER-42",
                  "montant": 50.00,
                  "versionModele": "claude-sonnet-5-5"
                }
                """;
        mvc.perform(post("/outils/rembourser")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "cle-sans-commentaire")
                        .content(json))
                .andExpect(status().isOk());
        assertThat(seuleEntree()).contains("\"commentaire\":\"\"", "\"decision\":\"AUTORISE\"");
    }
}
