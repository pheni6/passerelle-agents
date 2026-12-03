package fr.passerelle.droits;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * E1, étape 1 : un agent n'appelle que les outils
 * qui lui sont autorisés. Tout le reste est refusé.
 */
class ControleDroitsTest {

    private final ControleDroits controle = new ControleDroits(Map.of(
            "agent-contestation", Set.of("lire_reclamation", "lire_transactions")));

    @Test
    void outil_autorise_pour_cet_agent() {
        assertThat(controle.autorise("agent-contestation", "lire_transactions")).isTrue();
    }

    @Test
    void outil_non_autorise_est_refuse() {
        assertThat(controle.autorise("agent-contestation", "rembourser")).isFalse();
    }

    @Test
    void agent_inconnu_est_refuse() {
        assertThat(controle.autorise("agent-inconnu", "lire_transactions")).isFalse();
    }
}
