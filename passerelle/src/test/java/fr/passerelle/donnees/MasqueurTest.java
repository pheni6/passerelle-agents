package fr.passerelle.donnees;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * E6, étape 1 : numéro de carte et IBAN masqués
 * avant envoi au modèle.
 * Carte : 13 à 19 chiffres, collés ou séparés par des espaces ou des tirets → [CARTE].
 * IBAN : 2 lettres, 2 chiffres, puis 11 à 30 caractères alphanumériques,
 * collés ou par groupes de 4 séparés par des espaces → [IBAN].
 */
class MasqueurTest {

    private final Masqueur masqueur = new Masqueur();

    @Test
    void texte_sans_donnee_sensible_reste_identique() {
        String texte = "Le client conteste un paiement de 120.00 euros le 12/11/2026, dossier 12345.";
        assertEquals(texte, masqueur.masquer(texte));
    }

    @Test
    void carte_collee_est_masquee() {
        assertEquals("Carte [CARTE] bloquée.", masqueur.masquer("Carte 4970101234567890 bloquée."));
    }

    @Test
    void carte_avec_espaces_est_masquee() {
        assertEquals("Carte [CARTE] bloquée.", masqueur.masquer("Carte 4970 1012 3456 7890 bloquée."));
    }

    @Test
    void carte_avec_tirets_est_masquee() {
        assertEquals("Carte [CARTE] bloquée.", masqueur.masquer("Carte 4970-1012-3456-7890 bloquée."));
    }

    @Test
    void iban_colle_est_masque() {
        assertEquals("Virement vers [IBAN].", masqueur.masquer("Virement vers FR7630006000011234567890189."));
    }

    @Test
    void iban_avec_espaces_est_masque() {
        assertEquals("Virement vers [IBAN].", masqueur.masquer("Virement vers FR76 3000 6000 0112 3456 7890 189."));
    }

    @Test
    void iban_n_est_pas_pris_pour_une_carte() {
        // Piège : un IBAN contient une longue suite de chiffres.
        assertEquals("[IBAN]", masqueur.masquer("FR7630006000011234567890189"));
    }

    @Test
    void plusieurs_donnees_dans_le_meme_texte() {
        assertEquals("Carte [CARTE], compte [IBAN], carte [CARTE].",
                masqueur.masquer("Carte 4970101234567890, compte FR7630006000011234567890189, carte 5132 8800 1234 5678."));
    }

    @Test
    void un_numero_de_telephone_n_est_pas_masque() {
        String texte = "Rappeler au 06 69 29 27 93.";
        assertEquals(texte, masqueur.masquer(texte));
    }

    @Test
    void texte_vide_est_accepte_et_reste_vide() {
        // Un commentaire vide est le cas courant : il ne doit pas provoquer d'erreur.
        assertEquals("", masqueur.masquer(""));
        assertEquals("   ", masqueur.masquer("   "));
    }

    @Test
    void texte_null_est_refuse() {
        assertThrows(IllegalArgumentException.class, () -> masqueur.masquer(null));
    }
}
