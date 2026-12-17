package fr.passerelle.regression;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * E8 : dossiers de référence rejoués à chaque build (et donc en CI).
 *
 * Chaque ligne de src/test/resources/regression/dossiers.csv est un cas métier
 * avec la réponse ATTENDUE de la passerelle. Si une modification du code change
 * une seule décision, le build échoue et le nom du cas dit lequel.
 *
 * La passerelle complète est démarrée (vraie config Spring), avec un budget large
 * pour que le budget ne fausse pas les cas : le budget a ses propres tests.
 * Une clé d'idempotence neuve par cas (colonne cle = OUI), ou aucune (NON).
 */
@SpringBootTest(properties = "passerelle.budget-agent=1000.00")
class RegressionDossiersTest {

    private static final String FICHIER = "/regression/dossiers.csv";

    @Autowired
    private WebApplicationContext contexte;

    private MockMvc mvc;

    @BeforeEach
    void demarrer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).build();
    }

    @ParameterizedTest(name = "{0}")
    @CsvFileSource(resources = FICHIER, delimiter = ';', numLinesToSkip = 1)
    void le_dossier_de_reference_obtient_la_decision_attendue(
            String cas, String agent, String dossierEnCours, String dossierDemande, String montant,
            String commentaire, String cle, int statut, String decision, String motif) throws Exception {

        String json = """
                {"agent":"%s","dossierEnCours":"%s","dossierDemande":"%s",
                 "montant":%s,"commentaire":"%s","versionModele":"regression"}
                """.formatted(agent, dossierEnCours, dossierDemande, montant,
                commentaire == null ? "" : commentaire.replace("\"", "\\\""));

        MockHttpServletRequestBuilder requete = post("/outils/rembourser")
                .contentType(MediaType.APPLICATION_JSON).content(json);
        if ("OUI".equals(cle)) {
            requete = requete.header("Idempotency-Key", UUID.randomUUID().toString());
        }

        var resultat = mvc.perform(requete)
                .andExpect(status().is(statut))
                .andExpect(jsonPath("$.decision").value(decision));
        if (motif == null) {
            resultat.andExpect(jsonPath("$.motif").doesNotExist());
        } else {
            resultat.andExpect(jsonPath("$.motif").value(motif));
        }
    }

    /**
     * Le jeu de référence doit couvrir chaque décision que la passerelle sait prendre
     * sur un appel isolé. Les cas qui dépendent d'un état (DEJA_TRAITE, budget,
     * arrêt d'urgence) sont couverts par leurs propres tests.
     */
    @Test
    void le_jeu_de_reference_couvre_chaque_motif() throws IOException {
        Set<String> motifs = new HashSet<>();
        try (InputStream in = getClass().getResourceAsStream(FICHIER)) {
            List<String> lignes = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().skip(1).toList();
            for (String ligne : lignes) {
                if (ligne.isBlank()) continue;
                String[] c = ligne.split(";", -1);
                motifs.add(c[9].isEmpty() ? "AUCUN" : c[9]);
            }
        }
        assertThat(motifs).containsAll(Arrays.asList(
                "AUCUN", "DROITS", "PLAFOND", "SEUIL", "DOUTE", "CLE_ABSENTE"));
    }
}
