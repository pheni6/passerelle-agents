package fr.passerelle.cout;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BudgetAgents {
    private final BigDecimal budgetParAgent;
    private record EtatAgent(BigDecimal consomme, DecisionBudget etat){};
    private Map<String,EtatAgent> coutsAgents= new ConcurrentHashMap<String,EtatAgent>();
    private volatile boolean arrete;
    public BudgetAgents(BigDecimal budgetParAgent) {
        if(budgetParAgent==null || budgetParAgent.compareTo(BigDecimal.ZERO)<=0) {
            throw new IllegalArgumentException("budget invalide");
        }
        this.budgetParAgent = budgetParAgent;
    }

    public synchronized DecisionBudget consommer(String agent,BigDecimal cout){
        if(agent==null || agent.isBlank()|| cout==null ||  cout.compareTo(BigDecimal.ZERO)<0) {
            throw new IllegalArgumentException("agent ou cout invalide");
        }
        if (arrete) {
            return DecisionBudget.ARRET_URGENCE;
        }
        EtatAgent etatAgent=coutsAgents.getOrDefault(agent,new EtatAgent(BigDecimal.ZERO,null));
        if(DecisionBudget.AGENT_COUPE == etatAgent.etat){
            return DecisionBudget.AGENT_COUPE;
        }
        BigDecimal total = etatAgent.consomme.add(cout);
        if (total.compareTo(budgetParAgent)<=0) {
            coutsAgents.put(agent,new EtatAgent(total,DecisionBudget.ACCEPTE));
            return DecisionBudget.ACCEPTE;
        } else {
            coutsAgents.put(agent,new EtatAgent(etatAgent.consomme,DecisionBudget.AGENT_COUPE));
            return DecisionBudget.BUDGET_DEPASSE;
        }

    }

    public BigDecimal consomme(String agent){
        try{
            EtatAgent etatAgent=coutsAgents.getOrDefault(agent,new EtatAgent(BigDecimal.ZERO,null));
            return etatAgent.consomme;
        }
        catch (IllegalArgumentException e){
            return new BigDecimal(0);
        }
    }

    public boolean estCoupe(String agent){
        try{
            EtatAgent etatAgent=coutsAgents.getOrDefault(agent,new EtatAgent(BigDecimal.ZERO,null));

            if (DecisionBudget.AGENT_COUPE==etatAgent.etat){
                return true;
            } else {
                return false;
            }
        }
        catch (IllegalArgumentException e){
            return false;
        }

    }

    public synchronized void retablir(String agent) {

        coutsAgents.put(agent,new EtatAgent(new BigDecimal(0),null));

    }
    public void arretUrgence(){
        arrete = true;
    }
    public void leverArret(){
        arrete = false;
    }
    public boolean estArrete(){
        return arrete;

    }
}
