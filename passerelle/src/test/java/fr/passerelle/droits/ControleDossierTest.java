package fr.passerelle.droits;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * E1, étape 2 : un agent n'agit que sur le dossier
 * qu'on lui a confié. Même avec le bon outil,
 * le dossier d'un autre client est refusé.
 */
class ControleDossierTest {

    private final ControleDroits controle = new ControleDroits(Map.of(
            "agent-contestation", Set.of("lire_transactions")));

    @Test
    void bon_outil_et_dossier_en_cours() {
        assertThat(controle.autorise("agent-contestation", "lire_transactions",
                "DOSSIER-42", "DOSSIER-42")).isTrue();
    }

    @Test
    void bon_outil_mais_dossier_d_un_autre_client() {
        assertThat(controle.autorise("agent-contestation", "lire_transactions",
                "DOSSIER-42", "DOSSIER-99")).isFalse();
    }

    @Test
    void bon_dossier_mais_outil_non_autorise() {
        assertThat(controle.autorise("agent-contestation", "rembourser",
                "DOSSIER-42", "DOSSIER-42")).isFalse();
    }

    @Test
    void dossier_absent_est_refuse() {
        assertThat(controle.autorise("agent-contestation", "lire_transactions",
                null, "DOSSIER-42")).isFalse();
    }
}
