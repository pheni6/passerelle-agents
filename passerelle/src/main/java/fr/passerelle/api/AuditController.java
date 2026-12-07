package fr.passerelle.api;

import fr.passerelle.audit.JournalAudit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuditController {
    private final JournalAudit cJournal;
    public AuditController(JournalAudit cJournal) {
        this.cJournal=cJournal;
    }

    @GetMapping("/audit")
    public VueAudit getAudit() {
         return new VueAudit(cJournal.verifier(),cJournal.entrees());
    }
}
