package fr.passerelle.validation;

import java.math.BigDecimal;

public class RegleValidation {
    private BigDecimal seuil;

    public RegleValidation(BigDecimal seuil) {
        this.seuil=seuil;
    }
    public MotifValidation evaluer(BigDecimal montant,String commentaire){
        if (montant.compareTo(seuil)>0) {
            return MotifValidation.SEUIL;
        }
        if (commentaire != null && !commentaire.isBlank()){
            return MotifValidation.DOUTE;
        }
        return  MotifValidation.AUCUN;
    }
}
