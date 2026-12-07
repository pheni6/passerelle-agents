package fr.passerelle.validation;


import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FileValidation {
    private final Duration delai;
    private final Clock horloge;
    private final Map<String, Attente> attentes = new ConcurrentHashMap<>();
    public FileValidation(Duration delai, Clock horloge) {
        this.delai=delai;
        this.horloge=horloge;
    }
    public String soumettre(String description) {
        String id= UUID.randomUUID().toString();
        attentes.put(id,new Attente(description,StatutValidation.EN_ATTENTE,horloge.instant().plus(delai)));
        return id;
    }
    public StatutValidation statut(String id){
        Attente att=attentes.get(id);
        if (att == null){
            throw new IllegalArgumentException("pas d'attente pour l'id:"+id);
        }
        if (att.statut()==StatutValidation.EN_ATTENTE && !horloge.instant().isBefore(att.echeance())) {
            return StatutValidation.EXPIREE;
        }
        return att.statut();
    }
    public synchronized boolean valider(String id){
        Attente att=attentes.get(id);
        StatutValidation statut=statut(id);
        if (statut!=StatutValidation.EN_ATTENTE){
            return false;
        }
        attentes.put(id,new Attente(att.description(),StatutValidation.VALIDEE,att.echeance()));
        return true;
    }
    public synchronized boolean refuser(String id){
        Attente att=attentes.get(id);
        StatutValidation statut=statut(id);
        if (statut!=StatutValidation.EN_ATTENTE){
            return false;
        }
        attentes.put(id,new Attente(att.description(),StatutValidation.REFUSEE,att.echeance()));
        return true;
    }
}
