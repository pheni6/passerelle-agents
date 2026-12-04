package fr.passerelle.droits;
import java.util.Map;
import java.util.Set;
public class ControleDroits {
    private Map<String, Set<String>> droits;
    public ControleDroits(Map<String, Set<String>> agentsTools) {
        droits=agentsTools;
    }
    public Boolean autorise(String agent,String tool){
        return droits.getOrDefault(agent,Set.of()).contains(tool);
    }
    public Boolean autorise(String agent,String tool,String dossierEnCours,String dossierDemande){
        if (dossierEnCours==null) {
            return Boolean.FALSE;
        }
        if (droits.getOrDefault(agent,Set.of()).contains(tool)  && dossierEnCours.equals(dossierDemande)){
            return Boolean.TRUE;
        } else if(droits.getOrDefault(agent,Set.of()).contains(tool) && !dossierEnCours.equals(dossierDemande)){
            return Boolean.FALSE;
        } else if(!droits.getOrDefault(agent,Set.of()).contains(tool) && dossierEnCours.equals(dossierDemande)){
            return Boolean.FALSE;
        }
        return Boolean.FALSE;
    }
}
