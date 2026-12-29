package fr.passerelle.observabilite;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

/**
 * Compte les décisions de la passerelle, par décision et par motif
 * (note de cadrage, §6 : « nombre d'actions bloquées, par motif »).
 */
class CompteurDecisionsTest {

    private final SimpleMeterRegistry registre = new SimpleMeterRegistry();
    private final CompteurDecisions compteur = new CompteurDecisions(registre);

    private double valeur(String decision, String motif) {
        return registre.get("passerelle.decisions")
                .tags("decision", decision, "motif", motif)
                .counter().count();
    }

    @Test
    void un_refus_est_compte_avec_son_motif() {
        compteur.compter("REFUSE", "PLAFOND");

        assertEquals(1.0, valeur("REFUSE", "PLAFOND"));
    }

    @Test
    void deux_motifs_ont_deux_compteurs_separes() {
        compteur.compter("REFUSE", "PLAFOND");
        compteur.compter("REFUSE", "DROITS");
        compteur.compter("REFUSE", "DROITS");

        assertEquals(1.0, valeur("REFUSE", "PLAFOND"));
        assertEquals(2.0, valeur("REFUSE", "DROITS"));
    }

    @Test
    void une_decision_sans_motif_est_comptee_avec_AUCUN() {
        compteur.compter("AUTORISE", null);

        assertEquals(1.0, valeur("AUTORISE", "AUCUN"));
    }
}
