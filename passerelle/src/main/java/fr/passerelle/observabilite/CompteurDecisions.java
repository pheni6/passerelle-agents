package fr.passerelle.observabilite;

import io.micrometer.core.instrument.MeterRegistry;

public class CompteurDecisions {
    private final MeterRegistry registry;
    public CompteurDecisions(MeterRegistry registry) {
        this.registry = registry;
    }
    public void compter(String decision,String motif){
        if (motif==null) {
            motif="AUCUN";
        }
        registry.counter("passerelle.decisions", "motif", motif,"decision",decision).increment();

    }
}
