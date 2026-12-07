package fr.passerelle.limites;

import java.math.BigDecimal;

public class ControlePlafond {
    private BigDecimal plafond;
    public ControlePlafond(BigDecimal plaf) {
        plafond = plaf;
    }
    public Boolean autorise(BigDecimal montant) {

        return (montant!=null &&  montant.compareTo(new BigDecimal(0)) >0  && montant.compareTo(plafond) <=0);
    }

    public BigDecimal getPlafond() {
        return plafond;
    }
}
