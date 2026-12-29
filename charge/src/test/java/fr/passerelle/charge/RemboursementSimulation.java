package fr.passerelle.charge;


import io.gatling.javaapi.core.ChainBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import java.util.UUID;

import static io.gatling.javaapi.http.HttpDsl.*;
import static io.gatling.javaapi.core.CoreDsl.*;
public class RemboursementSimulation extends Simulation {
    HttpProtocolBuilder protocol =http.baseUrl("http://localhost:8080");
    ScenarioBuilder postRbt = scenario("demande de remboursement")
            .exec(randomSwitch().on(
                    percent(70.0).then(demande("accepté", "50.00", 200, "AUTORISE")),
                    percent(20.0).then(demande("attente", "120.00", 202, "EN_ATTENTE")),
                    percent(10.0).then(demande("refus", "5000.00", 403, "REFUSE"))));
    {
        setUp(postRbt.injectOpen(rampUsersPerSec(1).to(100).during(10),
                constantUsersPerSec(100).during(30))).protocols(protocol);

    }
    private static ChainBuilder demande(String nom, String montant, int statut, String decision) {
        return exec(http(nom).post("/outils/rembourser")
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", session -> UUID.randomUUID().toString())
                .body(StringBody("""
        {"agent":"agent-contestation", "dossierEnCours":"D1","dossierDemande":"D1" ,"montant":%s, "commentaire":"","versionModele":"v1" }
        """.formatted(montant))).check(status().is(statut)).check(jsonPath("$.decision").is(decision)));
    }
}
