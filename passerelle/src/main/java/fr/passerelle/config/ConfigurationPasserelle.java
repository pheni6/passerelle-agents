package fr.passerelle.config;

import fr.passerelle.droits.ControleDroits;
import fr.passerelle.limites.ControlePlafond;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.HashMap;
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
    public ControlePlafond getControlePlafond(){
        ControlePlafond plafond = new ControlePlafond(new BigDecimal(150.00));
        return plafond;
    }
}
