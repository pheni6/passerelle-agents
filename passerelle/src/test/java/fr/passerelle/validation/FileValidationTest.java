package fr.passerelle.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

/**
 * E5, étape 1 : action sensible.
 * Une demande soumise à validation attend un humain (un conseiller).
 * Il la valide ou la refuse. S'il ne fait rien avant l'échéance,
 * elle expire : on ne rembourse jamais « par défaut ».
 *
 * L'heure vient d'une Clock injectée : en test, on la fait avancer à la main.
 */
class FileValidationTest {

    private static final Duration DELAI = Duration.ofMinutes(30);

    private final HorlogeReglable horloge = new HorlogeReglable();
    private final FileValidation file = new FileValidation(DELAI, horloge);

    @Test
    void une_demande_soumise_est_en_attente() {
        String id = file.soumettre("rembourser 120.00 sur DOSSIER-42");

        assertFalse(id == null || id.isBlank());
        assertEquals(StatutValidation.EN_ATTENTE, file.statut(id));
    }

    @Test
    void deux_demandes_ont_des_identifiants_differents() {
        assertNotEquals(file.soumettre("a"), file.soumettre("b"));
    }

    @Test
    void un_humain_valide_avant_l_echeance() {
        String id = file.soumettre("a");
        horloge.avancer(Duration.ofMinutes(10));

        assertTrue(file.valider(id));
        assertEquals(StatutValidation.VALIDEE, file.statut(id));
    }

    @Test
    void un_humain_refuse() {
        String id = file.soumettre("a");

        assertTrue(file.refuser(id));
        assertEquals(StatutValidation.REFUSEE, file.statut(id));
    }

    @Test
    void sans_reponse_la_demande_expire() {
        String id = file.soumettre("a");
        horloge.avancer(DELAI.plusSeconds(1));

        assertEquals(StatutValidation.EXPIREE, file.statut(id));
    }

    @Test
    void une_seconde_avant_l_echeance_on_peut_encore_valider() {
        String id = file.soumettre("a");
        horloge.avancer(DELAI.minusSeconds(1));

        assertTrue(file.valider(id));
    }

    /** Pile à l'échéance, c'est trop tard : l'échéance est exclue. */
    @Test
    void pile_a_l_echeance_c_est_trop_tard() {
        String id = file.soumettre("a");
        horloge.avancer(DELAI);

        assertFalse(file.valider(id));
        assertEquals(StatutValidation.EXPIREE, file.statut(id));
    }

    @Test
    void une_decision_prise_ne_change_plus() {
        String id = file.soumettre("a");
        file.valider(id);

        assertFalse(file.valider(id));
        assertFalse(file.refuser(id));
        assertEquals(StatutValidation.VALIDEE, file.statut(id));
    }

    /** Une validation arrivée après l'échéance ne ressuscite pas la demande. */
    @Test
    void une_demande_expiree_ne_peut_plus_etre_validee() {
        String id = file.soumettre("a");
        horloge.avancer(Duration.ofHours(2));

        assertFalse(file.valider(id));
        assertFalse(file.refuser(id));
        assertEquals(StatutValidation.EXPIREE, file.statut(id));
    }

    @Test
    void un_identifiant_inconnu_est_une_erreur() {
        assertThrows(IllegalArgumentException.class, () -> file.statut("inconnu"));
        assertThrows(IllegalArgumentException.class, () -> file.valider("inconnu"));
        assertThrows(IllegalArgumentException.class, () -> file.refuser("inconnu"));
    }

    /** Deux conseillers cliquent en même temps : un seul « valider » gagne. */
    @Test
    void deux_validations_simultanees_une_seule_gagne() throws Exception {
        String id = file.soumettre("a");
        int n = 50;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Boolean>> resultats = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            resultats.add(pool.submit(() -> { depart.await(); return file.valider(id); }));
        }
        depart.countDown();
        int gagnants = 0;
        for (Future<Boolean> r : resultats) {
            if (r.get()) {
                gagnants++;
            }
        }
        pool.shutdown();

        assertEquals(1, gagnants);
    }
}
