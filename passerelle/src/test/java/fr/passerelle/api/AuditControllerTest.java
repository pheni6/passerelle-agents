package fr.passerelle.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import fr.passerelle.audit.JournalAudit;

/**
 * E4, étape 2 bis : GET /audit, en lecture seule, montre le journal.
 * Réponse : { "valide": true|false, "entrees": [ {numero, contenu, hashPrecedent, hash}, ... ] }
 */
class AuditControllerTest {

    private final JournalAudit journal = new JournalAudit();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new AuditController(journal)).build();

    @Test
    void journal_vide_est_valide() throws Exception {
        mvc.perform(get("/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valide").value(true))
                .andExpect(jsonPath("$.entrees.length()").value(0));
    }

    @Test
    void journal_montre_les_entrees_dans_l_ordre_avec_leur_chainage() throws Exception {
        journal.ajouter("premiere");
        journal.ajouter("seconde");

        mvc.perform(get("/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valide").value(true))
                .andExpect(jsonPath("$.entrees.length()").value(2))
                .andExpect(jsonPath("$.entrees[0].numero").value(1))
                .andExpect(jsonPath("$.entrees[0].contenu").value("premiere"))
                .andExpect(jsonPath("$.entrees[1].contenu").value("seconde"))
                .andExpect(jsonPath("$.entrees[1].hashPrecedent").value(journal.entrees().get(0).hash()));
    }
}
