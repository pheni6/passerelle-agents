package fr.passerelle.validation;

import java.time.Instant;

public record Attente(String description, StatutValidation statut, Instant echeance) {
}
