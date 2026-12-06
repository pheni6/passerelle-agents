package fr.passerelle.idempotence;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class RegistreIdempotence {
    private final Set<String> keys = ConcurrentHashMap.newKeySet();
    public boolean enregistrer(String cle){


        if (cle == null || cle.isBlank()){
            throw new IllegalArgumentException("cle vide");
        }
      return keys.add(cle);
    }
}
