package fr.passerelle.api;

import fr.passerelle.audit.EntreeAudit;

import java.util.List;

public record VueAudit(boolean valide, List<EntreeAudit> entrees) {
}
