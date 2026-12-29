package fr.passerelle.charge;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import java.util.UUID;

import static io.gatling.javaapi.http.HttpDsl.*;
import static io.gatling.javaapi.core.CoreDsl.*;
public class RemboursementSimulation extends Simulation {
    HttpProtocolBuilder protocol =http.baseUrl("http://localhost:8080");
    ScenarioBuilder postRbt=scenario("demande de remboursement").exec(http("demande de remboursmenet").post("/outils/rembourser")
            .header("Content-Type", "application/json")
            .header("Idempotency-Key", session -> UUID.randomUUID().toString())
            .body(StringBody("""
        {"agent":"agent-contestation", "dossierEnCours":"D1","dossierDemande":"D1" ,"montant":50.00, "commentaire":"","versionModele":"v1" }
        """)).check(status().is(200)).check(jsonPath("$.decision").is("AUTORISE")));
    {
        setUp(postRbt.injectOpen(rampUsersPerSec(1).to(100).during(10),
                constantUsersPerSec(100).during(30))).protocols(protocol);
    }
}
