package fr.passerelle.api;

import fr.passerelle.audit.FormatAudit;
import fr.passerelle.audit.JournalAudit;
import fr.passerelle.cout.BudgetAgents;
import fr.passerelle.cout.DecisionBudget;
import fr.passerelle.donnees.Masqueur;
import fr.passerelle.idempotence.RegistreIdempotence;
import fr.passerelle.observabilite.CompteurDecisions;
import fr.passerelle.validation.FileValidation;
import fr.passerelle.validation.MotifValidation;
import fr.passerelle.validation.RegleValidation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import fr.passerelle.droits.ControleDroits;
import fr.passerelle.limites.ControlePlafond;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class PasserelleController {
    private final ControleDroits cDroits;
    private final ControlePlafond cPlafonds;
    private final RegistreIdempotence cRegistre;
    private final JournalAudit cJournal;
    private final FileValidation cFile;
    private final RegleValidation cRegle;
    private final Masqueur cMasqueur;
    private final BudgetAgents cBudget;
    private final BigDecimal cCout;
    private final CompteurDecisions cCompteur;
    public PasserelleController(ControleDroits cDroits, ControlePlafond cPlafonds, RegistreIdempotence cRegistre, JournalAudit cJournal, FileValidation file, RegleValidation regle, Masqueur masqueur, BudgetAgents budget, @Value("${passerelle.cout-appel}") BigDecimal cout, CompteurDecisions compteur) {
        this.cDroits = cDroits;
        this.cPlafonds = cPlafonds;
        this.cRegistre = cRegistre;
        this.cJournal = cJournal;
        this.cFile=file;
        this.cRegle = regle;
        this.cMasqueur = masqueur;
        this.cBudget = budget;
        this.cCout = cout;
        this.cCompteur = compteur;
    }


    private ResponseEntity<Reponse> decider(int statut,String decision,String motif,Demande d,String cle,String idValidation){


        return  decider(statut,decision,motif,motif==null?List.of():List.of(motif),d,cle,idValidation);
    }
    private ResponseEntity<Reponse> decider(int statut,String decision,String motif,List<String> motifs,Demande d,String cle,String idValidation){
        Map<String, Object> champsAudit = new LinkedHashMap<String, Object>();
        champsAudit.put("agent",d.agent());
        champsAudit.put("dossier",d.dossierDemande());
        champsAudit.put("montant",d.montant());
        champsAudit.put("commentaire",cMasqueur.masquer(d.commentaire()));
        champsAudit.put("modele",d.versionModele());
        champsAudit.put("cle",cle);
        champsAudit.put("decision",decision);
        champsAudit.put("motif",motif);
        champsAudit.put("motifs",motifs);
        champsAudit.put("plafond",cPlafonds.getPlafond());
        champsAudit.put("validation",idValidation);

        cJournal.ajouter(FormatAudit.enJson(champsAudit));
        cCompteur.compter(decision,motif);
        return ResponseEntity.status(statut).body(new Reponse(decision,motif,motifs,idValidation));
    }
    @PostMapping("/outils/rembourser")
    public ResponseEntity<Reponse> rembourser(@RequestBody Demande demande, @RequestHeader(value="Idempotency-Key",required=false) String key) {
        if(cBudget.estArrete()){
            return decider(503,"REFUSE","ARRET_URGENCE",demande,key,null);
        }
        if( key == null || key.isBlank()){
            return decider(400,"REFUSE","CLE_ABSENTE",demande,key,null);
        }
        if (!cDroits.autorise(demande.agent(),"rembourser", demande.dossierEnCours(), demande.dossierDemande())){
            return decider(403,"REFUSE","DROITS",demande,key,null);
        }
        DecisionBudget budget=cBudget.consommer(demande.agent(),cCout);
        if (DecisionBudget.ACCEPTE != budget) {
            if (DecisionBudget.ARRET_URGENCE == budget ){
                return decider(503, "REFUSE", budget.name(), demande, key,null);
            } else {
                return decider(429, "REFUSE", budget.name(), demande, key,null);
            }
        }
        if (!cPlafonds.autorise(demande.montant())) {
            return decider(403, "REFUSE", "PLAFOND", demande, key,null);
        }
        if (!cRegistre.enregistrer(key)) {
            return decider(409, "REFUSE", "DEJA_TRAITE", demande, key,null);
        }
        List<MotifValidation> motifs = cRegle.motifs(demande.montant(), demande.commentaire());
        List<String> motis=motifs.stream().map(MotifValidation::name).toList();
        if (!motifs.isEmpty()){
            String idValidation=cFile.soumettre(demande.agent()+" rembourse "+demande.montant() +" sur "+demande.dossierDemande());
            return decider(202, "EN_ATTENTE", motifs.get(0).toString(),motis, demande, key,idValidation);
        }


        return decider(200, "AUTORISE", null, demande, key,null);
    }
}
