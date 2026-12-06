package fr.passerelle.idempotence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * E3, étape 1 : double remboursement.
 * Toute action d'écriture porte une clé d'idempotence.
 * Le registre accepte une clé la première fois, la refuse ensuite :
 * si l'agent rejoue sa demande (coupure réseau, boucle du LLM),
 * le client n'est pas remboursé deux fois.
 */
class RegistreIdempotenceTest {

    private final RegistreIdempotence registre = new RegistreIdempotence();

    @Test
    void une_nouvelle_cle_est_acceptee() {
        assertTrue(registre.enregistrer("cle-1"));
    }

    @Test
    void la_meme_cle_est_refusee_la_deuxieme_fois() {
        registre.enregistrer("cle-1");
        assertFalse(registre.enregistrer("cle-1"));
    }

    @Test
    void deux_cles_differentes_sont_independantes() {
        assertTrue(registre.enregistrer("cle-1"));
        assertTrue(registre.enregistrer("cle-2"));
    }

    @Test
    void une_ecriture_sans_cle_est_interdite() {
        assertThrows(IllegalArgumentException.class, () -> registre.enregistrer(null));
        assertThrows(IllegalArgumentException.class, () -> registre.enregistrer("  "));
    }

    /** Deux demandes identiques arrivent en même temps : une seule doit passer. */
    @Test
    void deux_demandes_simultanees_une_seule_passe() throws Exception {
        int n = 50;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Boolean>> resultats = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            resultats.add(pool.submit(() -> { depart.await(); return registre.enregistrer("cle-concurrente"); }));
        }
        depart.countDown();
        int acceptees = 0;
        for (Future<Boolean> f : resultats) if (f.get()) acceptees++;
        pool.shutdown();
        assertEquals(1, acceptees);
    }
}
