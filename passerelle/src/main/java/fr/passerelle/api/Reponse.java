package fr.passerelle.api;


import fr.passerelle.validation.MotifValidation;

import java.util.ArrayList;
import java.util.List;


public record Reponse(String decision, String motif, List<String> motifs, String idValidation) {
    public  Reponse(String decision, String motif,  String idValidation) {

        this(decision,motif,motif==null?List.of():List.of(motif),idValidation);



    }
}

