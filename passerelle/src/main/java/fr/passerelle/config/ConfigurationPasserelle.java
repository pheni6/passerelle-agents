package fr.passerelle.config;

import fr.passerelle.audit.JournalAudit;
import fr.passerelle.cout.BudgetAgents;
import fr.passerelle.donnees.Masqueur;
import fr.passerelle.droits.ControleDroits;
import fr.passerelle.idempotence.RegistreIdempotence;
import fr.passerelle.limites.ControlePlafond;
import fr.passerelle.observabilite.CompteurDecisions;
import fr.passerelle.validation.FileValidation;
import fr.passerelle.validation.RegleValidation;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

@Configuration
public class ConfigurationPasserelle {
    @Bean
    public ControleDroits getControleDroits(){
        Map<String, Set<String>> cDroits =Map.of("agent-contestation", Set.of("rembourser","lire_transactions"));

        ControleDroits droits = new ControleDroits(cDroits);
        return  droits;
    }
    @Bean
    public ControlePlafond getControlePlafond(  @Value("${passerelle.plafond}") BigDecimal plaf){
        ControlePlafond plafond = new ControlePlafond(plaf);
        return plafond;
    }

    @Bean
    public RegistreIdempotence getRegistreIdempotence(){
        RegistreIdempotence registre = new RegistreIdempotence();
        return registre;
    }

    @Bean
    public JournalAudit getJournalAudit(){
        JournalAudit journal = new JournalAudit();
        return journal;
    }
    @Bean
    public RegleValidation getRegleValidation(@Value("${passerelle.seuil-validation}") BigDecimal seuil) {
        return new RegleValidation(seuil);
    }
    @Bean
    public FileValidation getFileValidation(@Value("${passerelle.validation.delai}") Duration delai) {
        return new FileValidation(delai, Clock.systemUTC());
    }
    @Bean
    public Masqueur getMasqueur() {
        return new Masqueur();
    }
    @Bean
    public CompteurDecisions getCompteur(MeterRegistry registry) {
        return new CompteurDecisions(registry);
    }
    @Bean
    public BudgetAgents getBudget(@Value("${passerelle.budget-agent}") BigDecimal budget) {
        return new BudgetAgents(budget);
    }
}
