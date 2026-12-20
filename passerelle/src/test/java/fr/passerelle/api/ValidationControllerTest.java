package fr.passerelle.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import fr.passerelle.audit.JournalAudit;
import fr.passerelle.validation.FileValidation;
import fr.passerelle.validation.HorlogeReglable;
import fr.passerelle.validation.StatutValidation;

/**
 * E5, étape 2 : les routes du conseiller.
 * POST /validations/{id}/valider  et  POST /validations/{id}/refuser
 * - 200 : décision prise, body {decision: VALIDEE|REFUSEE, idValidation}
 * - 409 : la demande n'est plus en attente, body {decision: REFUSE, motif: statut actuel}
 * - 404 : id inconnu
 * Toute décision, et toute tentative refusée (409), est écrite au journal.
 */
class ValidationControllerTest {

    private final HorlogeReglable horloge = new HorlogeReglable();
    private final FileValidation file = new FileValidation(Duration.ofMinutes(30), horloge);
    private final JournalAudit journal = new JournalAudit();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ValidationController(file, journal)).build();

    @Test
    void le_conseiller_valide() throws Exception {
        String id = file.soumettre("rembourser 120.00 sur DOSSIER-42");

        mvc.perform(post("/validations/{id}/valider", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("VALIDEE"))
                .andExpect(jsonPath("$.idValidation").value(id));

        assertThat(file.statut(id)).isEqualTo(StatutValidation.VALIDEE);
    }

    @Test
    void le_conseiller_refuse() throws Exception {
        String id = file.soumettre("a");

        mvc.perform(post("/validations/{id}/refuser", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("REFUSEE"));

        assertThat(file.statut(id)).isEqualTo(StatutValidation.REFUSEE);
    }

    @Test
    void une_demande_deja_decidee_donne_409() throws Exception {
        String id = file.soumettre("a");
        mvc.perform(post("/validations/{id}/valider", id));

        mvc.perform(post("/validations/{id}/refuser", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.decision").value("REFUSE"))
                .andExpect(jsonPath("$.motif").value("VALIDEE"));
    }

    @Test
    void une_validation_tardive_donne_409_expiree() throws Exception {
        String id = file.soumettre("a");
        horloge.avancer(Duration.ofMinutes(31));

        mvc.perform(post("/validations/{id}/valider", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.motif").value("EXPIREE"));
    }

    @Test
    void un_id_inconnu_donne_404() throws Exception {
        mvc.perform(post("/validations/{id}/valider", "inconnu"))
                .andExpect(status().isNotFound());
    }

    @Test
    void decisions_et_tentatives_tardives_sont_journalisees() throws Exception {
        String a = file.soumettre("a");
        String b = file.soumettre("b");
        mvc.perform(post("/validations/{id}/valider", a));
        horloge.avancer(Duration.ofMinutes(31));
        mvc.perform(post("/validations/{id}/refuser", b));

        assertThat(journal.entrees()).hasSize(2);
        assertThat(journal.entrees().get(0).contenu())
                .isEqualTo("{\"validation\":\"" + a + "\",\"decision\":\"VALIDEE\"}");
        assertThat(journal.entrees().get(1).contenu())
                .isEqualTo("{\"validation\":\"" + b + "\",\"decision\":\"REFUSE\",\"motif\":\"EXPIREE\"}");
    }
}
