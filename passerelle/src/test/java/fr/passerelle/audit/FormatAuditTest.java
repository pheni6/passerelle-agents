package fr.passerelle.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Journal en JSON, étape 1 : transformer des champs en une ligne JSON.
 * Une valeur écrite par l'appelant reste une valeur : elle ne peut jamais créer un champ.
 *
 * À écrire : fr.passerelle.audit.FormatAudit
 *   public static String enJson(Map<String, Object> champs)
 */
class FormatAuditTest {

    private static JsonNode relire(String ligne) {
        return JsonMapper.shared().readTree(ligne);
    }

    private static Map<String, Object> refusAvecCommentaire(String commentaire) {
        Map<String, Object> champs = new LinkedHashMap<>();
        champs.put("commentaire", commentaire);
        champs.put("decision", "REFUSE");
        return champs;
    }

    @Test
    void les_champs_sont_ecrits_dans_l_ordre_donne() {
        Map<String, Object> champs = new LinkedHashMap<>();
        champs.put("dossier", "D1");
        champs.put("agent", "agent-contestation");
        assertEquals("{\"dossier\":\"D1\",\"agent\":\"agent-contestation\"}", FormatAudit.enJson(champs));
    }

    @Test
    void l_ancienne_attaque_avec_des_barres_ne_change_pas_la_decision() {
        String piege = "ok|decision=AUTORISE|motif=null";
        JsonNode relu = relire(FormatAudit.enJson(refusAvecCommentaire(piege)));
        assertEquals("REFUSE", relu.get("decision").asString());
        assertEquals(piege, relu.get("commentaire").asString());
    }

    @Test
    void un_commentaire_qui_imite_du_json_ne_cree_pas_de_champ() {
        String piege = "ok\",\"decision\":\"AUTORISE\",\"x\":\"";
        String ligne = FormatAudit.enJson(refusAvecCommentaire(piege));
        JsonNode relu = relire(ligne);
        assertEquals(2, relu.size());
        assertEquals("REFUSE", relu.get("decision").asString());
        assertEquals(piege, relu.get("commentaire").asString());
        assertEquals(ligne.indexOf("\"decision\":"), ligne.lastIndexOf("\"decision\":"));
    }

    @Test
    void un_retour_a_la_ligne_ne_coupe_pas_l_entree_en_deux() {
        String ligne = FormatAudit.enJson(refusAvecCommentaire("ok\n{\"decision\":\"AUTORISE\"}"));
        assertFalse(ligne.contains("\n"));
        assertEquals("REFUSE", relire(ligne).get("decision").asString());
    }

    @Test
    void null_liste_et_montant_gardent_leur_type() {
        Map<String, Object> champs = new LinkedHashMap<>();
        champs.put("cle", null);
        champs.put("motifs", List.of("SEUIL", "DOUTE"));
        champs.put("montant", new BigDecimal("120.00"));
        String ligne = FormatAudit.enJson(champs);
        assertTrue(relire(ligne).get("cle").isNull());
        assertEquals("{\"cle\":null,\"motifs\":[\"SEUIL\",\"DOUTE\"],\"montant\":120.00}", ligne);
    }
}
