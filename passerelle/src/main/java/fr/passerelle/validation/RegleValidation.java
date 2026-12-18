package fr.passerelle.validation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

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
    public List<MotifValidation> motifs(BigDecimal montant, String commentaire)
    {
        List<MotifValidation> motifs = new ArrayList<MotifValidation>();
        if (montant.compareTo(seuil)>0){
            motifs.add(MotifValidation.SEUIL);
        }
        if (commentaire != null && !commentaire.isBlank()){
            motifs.add(MotifValidation.DOUTE);
        }
        return motifs;
    }
}
