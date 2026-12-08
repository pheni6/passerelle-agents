package fr.passerelle.api;

import java.math.BigDecimal;

public record Demande(String agent, String dossierEnCours, String dossierDemande, BigDecimal montant,String commentaire,String versionModele) {
    public Demande {
        if (commentaire == null) {
            commentaire = "";
        }
    }

}
