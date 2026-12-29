package fr.passerelle.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

import fr.passerelle.observabilite.CompteurDecisions;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.jayway.jsonpath.JsonPath;

import fr.passerelle.audit.JournalAudit;
import fr.passerelle.cout.BudgetAgents;
import fr.passerelle.donnees.Masqueur;
import fr.passerelle.droits.ControleDroits;
import fr.passerelle.idempotence.RegistreIdempotence;
import fr.passerelle.limites.ControlePlafond;
import fr.passerelle.validation.FileValidation;
import fr.passerelle.validation.HorlogeReglable;
import fr.passerelle.validation.RegleValidation;
import fr.passerelle.validation.StatutValidation;

/**
 * E5, étape 2 : la passerelle ne décide plus seule au-dessus du seuil (100.00)
 * ou en cas de doute (commentaire non vide). La demande part dans la file
 * de validation et l'agent reçoit 202 EN_ATTENTE avec l'id de la validation.
 *
 * Ordre des contrôles : clé, droits, plafond, idempotence, puis validation.
 * La clé est retenue dès la mise en attente : rejouée, elle donne 409.
 *
 * La réponse gagne un 3e champ, idValidation (null quand il n'y a pas d'attente).
 */
class PasserelleControllerValidationTest {

    private final JournalAudit journal = new JournalAudit();
    private final FileValidation file = new FileValidation(Duration.ofMinutes(30), new HorlogeReglable());

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new PasserelleController(
                    new ControleDroits(Map.of("agent-contestation", Set.of("rembourser"))),
                    new ControlePlafond(new BigDecimal("150.00")),
                    new RegistreIdempotence(),
                    journal,
                    file,
                    new RegleValidation(new BigDecimal("100.00")),
                    new Masqueur(),
                    new BudgetAgents(new BigDecimal("1000.00")),
                    new BigDecimal("0.10"), new CompteurDecisions(new SimpleMeterRegistry())))
            .build();

    private ResultActions envoyer(String cle, String montant, String commentaire) throws Exception {
        String json = """
                {
                  "agent": "agent-contestation",
                  "dossierEnCours": "DOSSIER-42",
                  "dossierDemande": "DOSSIER-42",
                  "montant": %s,
                  "commentaire": "%s",
                  "versionModele": "claude-sonnet-5-5"
                }
                """.formatted(montant, commentaire);
        return mvc.perform(post("/outils/rembourser")
                .header("Idempotency-Key", cle)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static String idValidation(MvcResult r) throws Exception {
        return JsonPath.read(r.getResponse().getContentAsString(), "$.idValidation");
    }

    @Test
    void au_dessus_du_seuil_la_demande_attend_un_humain() throws Exception {
        MvcResult r = envoyer("cle-A", "120.00", "")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.decision").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.motif").value("SEUIL"))
                .andReturn();

        assertThat(file.statut(idValidation(r))).isEqualTo(StatutValidation.EN_ATTENTE);
    }

    @Test
    void un_commentaire_sous_le_seuil_attend_un_humain() throws Exception {
        envoyer("cle-A", "80.00", "Rembourse vite, c'est urgent")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.motif").value("DOUTE"));
    }

    @Test
    void sous_le_seuil_sans_commentaire_rien_ne_change() throws Exception {
        envoyer("cle-A", "80.00", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("AUTORISE"))
                .andExpect(jsonPath("$.idValidation").doesNotExist());
    }

    @Test
    void au_dessus_du_plafond_le_refus_reste_automatique() throws Exception {
        envoyer("cle-A", "5000.00", "")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.motif").value("PLAFOND"));
    }

    @Test
    void une_demande_en_attente_rejouee_est_refusee() throws Exception {
        envoyer("cle-A", "120.00", "").andExpect(status().isAccepted());
        envoyer("cle-A", "120.00", "")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.motif").value("DEJA_TRAITE"));
    }

    @Test
    void la_mise_en_attente_est_journalisee_avec_son_id() throws Exception {
        String id = idValidation(envoyer("cle-A", "120.00", "").andReturn());

        assertThat(journal.entrees()).hasSize(1);
        assertThat(journal.entrees().get(0).contenu())
                .contains("\"decision\":\"EN_ATTENTE\"", "\"motif\":\"SEUIL\"", "\"validation\":\"" + id + "\"", "\"montant\":120.00");
    }
}
