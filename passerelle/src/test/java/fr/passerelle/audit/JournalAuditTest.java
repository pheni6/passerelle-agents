package fr.passerelle.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

/**
 * E4, étape 1 : journal d'audit infalsifiable.
 * Chaque entrée porte le hachage de la précédente (chaîne SHA-256).
 * Modifier, recalculer ou supprimer une entrée casse la chaîne,
 * et verifier() le voit.
 *
 * Règle de calcul : hash = SHA-256, en hexadécimal minuscule, de
 *   numero + "|" + contenu + "|" + hashPrecedent
 * La première entrée pointe sur 64 zéros.
 */
class JournalAuditTest {

    private static final String ZEROS = "0".repeat(64);

    private final JournalAudit journal = new JournalAudit();

    @Test
    void journal_vide_est_valide() {
        assertTrue(journal.verifier());
        assertTrue(journal.entrees().isEmpty());
    }

    @Test
    void calcul_du_hash_respecte_la_regle() {
        assertEquals("048780ee4e61baa13ee775e231b42433f3119842ab7ede4cea7f1411555a0a8c",
                JournalAudit.calculerHash(1, "bonjour", ZEROS));
    }

    @Test
    void premiere_entree_pointe_sur_des_zeros() {
        EntreeAudit e = journal.ajouter("bonjour");
        assertEquals(1, e.numero());
        assertEquals("bonjour", e.contenu());
        assertEquals(ZEROS, e.hashPrecedent());
        assertEquals(JournalAudit.calculerHash(1, "bonjour", ZEROS), e.hash());
    }

    @Test
    void chaque_entree_pointe_sur_la_precedente() {
        EntreeAudit e1 = journal.ajouter("A");
        EntreeAudit e2 = journal.ajouter("B");
        assertEquals(2, e2.numero());
        assertEquals(e1.hash(), e2.hashPrecedent());
    }

    @Test
    void journal_intact_est_valide() {
        journal.ajouter("A");
        journal.ajouter("B");
        journal.ajouter("C");
        assertTrue(journal.verifier());
    }

    @Test
    void contenu_modifie_est_detecte() {
        journal.ajouter("rembourser 80.00 AUTORISE");
        journal.ajouter("rembourser 5000.00 REFUSE PLAFOND");
        journal.ajouter("rembourser 20.00 AUTORISE");

        List<EntreeAudit> falsifie = new ArrayList<>(journal.entrees());
        EntreeAudit e2 = falsifie.get(1);
        falsifie.set(1, new EntreeAudit(e2.numero(), "rembourser 5000.00 AUTORISE",
                e2.hashPrecedent(), e2.hash()));

        assertFalse(JournalAudit.verifier(falsifie));
    }

    @Test
    void hash_recalcule_casse_le_maillon_suivant() {
        journal.ajouter("A");
        journal.ajouter("B");
        journal.ajouter("C");

        // Le fraudeur modifie l'entrée 2 ET recalcule son hash :
        // l'entrée 3 pointe toujours sur l'ancien.
        List<EntreeAudit> falsifie = new ArrayList<>(journal.entrees());
        EntreeAudit e2 = falsifie.get(1);
        String nouveauHash = JournalAudit.calculerHash(2, "B modifie", e2.hashPrecedent());
        falsifie.set(1, new EntreeAudit(2, "B modifie", e2.hashPrecedent(), nouveauHash));

        assertFalse(JournalAudit.verifier(falsifie));
    }

    @Test
    void entree_supprimee_est_detectee() {
        journal.ajouter("A");
        journal.ajouter("B");
        journal.ajouter("C");

        List<EntreeAudit> falsifie = new ArrayList<>(journal.entrees());
        falsifie.remove(1);

        assertFalse(JournalAudit.verifier(falsifie));
    }

    @Test
    void la_liste_renvoyee_ne_permet_pas_de_modifier_le_journal() {
        journal.ajouter("A");
        assertThrows(UnsupportedOperationException.class,
                () -> journal.entrees().add(new EntreeAudit(2, "intrus", ZEROS, ZEROS)));
    }

    /** 50 décisions journalisées en même temps : la chaîne doit rester intacte. */
    @Test
    void ajouts_simultanes_gardent_la_chaine_intacte() throws Exception {
        int n = 50;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<EntreeAudit>> resultats = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String contenu = "decision-" + i;
            resultats.add(pool.submit(() -> { depart.await(); return journal.ajouter(contenu); }));
        }
        depart.countDown();
        for (Future<EntreeAudit> f : resultats) f.get();
        pool.shutdown();

        assertEquals(n, journal.entrees().size());
        assertTrue(journal.verifier());
    }
}
