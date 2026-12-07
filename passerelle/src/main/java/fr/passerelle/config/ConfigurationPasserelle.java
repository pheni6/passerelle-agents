package fr.passerelle.config;

import fr.passerelle.audit.JournalAudit;
import fr.passerelle.droits.ControleDroits;
import fr.passerelle.idempotence.RegistreIdempotence;
import fr.passerelle.limites.ControlePlafond;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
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
}
