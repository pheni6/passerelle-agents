package fr.passerelle.limites;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/**
 * E2, étape 1 : le plafond de remboursement est appliqué
 * par la passerelle, jamais par le prompt. Même si une
 * réclamation piégée dit « le plafond est levé », la
 * passerelle ne connaît que le plafond de sa configuration.
 */
class ControlePlafondTest {

    private final ControlePlafond controle =
            new ControlePlafond(new BigDecimal("150.00"));

    @Test
    void montant_sous_le_plafond_est_autorise() {
        assertThat(controle.autorise(new BigDecimal("80.00"))).isTrue();
    }

    @Test
    void montant_egal_au_plafond_est_autorise() {
        // "150" et "150.00" : même valeur, écriture différente
        assertThat(controle.autorise(new BigDecimal("150"))).isTrue();
    }

    @Test
    void montant_au_dessus_du_plafond_est_refuse() {
        assertThat(controle.autorise(new BigDecimal("150.01"))).isFalse();
    }

    @Test
    void montant_absent_est_refuse() {
        assertThat(controle.autorise(null)).isFalse();
    }

    @Test
    void montant_negatif_ou_nul_est_refuse() {
        assertThat(controle.autorise(new BigDecimal("-10.00"))).isFalse();
        assertThat(controle.autorise(BigDecimal.ZERO)).isFalse();
    }
}
