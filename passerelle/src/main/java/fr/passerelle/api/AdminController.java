package fr.passerelle.api;

import fr.passerelle.audit.FormatAudit;
import fr.passerelle.audit.JournalAudit;
import fr.passerelle.cout.BudgetAgents;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class AdminController {
    private final BudgetAgents cBudgets;
    private final JournalAudit cJournal;

    public AdminController(BudgetAgents cBudgets, JournalAudit cJournal) {
        this.cBudgets = cBudgets;
        this.cJournal = cJournal;
    }
    private ResponseEntity<ReponseAdmin> repondre(String decision,String agent) {
        Map<String,Object> champs = new LinkedHashMap<String, Object>();


        champs.put("admin",decision);
        champs.put("agent",agent);

        cJournal.ajouter(FormatAudit.enJson(champs));
        return ResponseEntity.ok(new ReponseAdmin(decision, agent));
    }
    @PostMapping("/admin/arret-urgence")
    public ResponseEntity<ReponseAdmin> arretUrgence(){
        cBudgets.arretUrgence();
        return repondre("ARRET_URGENCE_ACTIF",null);
    }
    @DeleteMapping("/admin/arret-urgence")
    public ResponseEntity<ReponseAdmin> leverArret(){
        cBudgets.leverArret();
        return repondre("ARRET_URGENCE_LEVE",null);

    }
    @PostMapping("/admin/agents/{agent}/retablir")
    public ResponseEntity<ReponseAdmin> retablir(@PathVariable String agent){
        cBudgets.retablir(agent);
        return repondre("AGENT_RETABLI",agent);

    }
}
