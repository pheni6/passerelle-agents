package fr.passerelle.audit;

public record EntreeAudit(int numero,String contenu,String hashPrecedent,String hash) {
}
