package fr.passerelle.donnees;

import java.util.regex.Pattern;

public class Masqueur {
    private static final Pattern IBAN= Pattern.compile("\\b[A-Z]{2}\\d{2}(?: ?[A-Z0-9]{4}){2,7}(?: ?[A-Z0-9]{1,4})?\\b");
    private static final Pattern CARTE= Pattern.compile("\\b\\d(?:[ -]?\\d){12,18}\\b");
    public String masquer(String texte) {
        if (texte == null || texte.isBlank())
        {
            throw new IllegalArgumentException("texte n'est pas reseigné");
        }
        String mask=texte.replaceAll(IBAN.pattern(),"[IBAN]");
        String mask2=mask.replaceAll(CARTE.pattern(),"[CARTE]");
        return mask2;
    }
}
