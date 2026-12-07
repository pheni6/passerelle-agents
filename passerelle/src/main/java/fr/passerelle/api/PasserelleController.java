package fr.passerelle.api;

import fr.passerelle.audit.JournalAudit;
import fr.passerelle.idempotence.RegistreIdempotence;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import fr.passerelle.droits.ControleDroits;
import fr.passerelle.limites.ControlePlafond;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PasserelleController {
    private final ControleDroits cDroits;
    private final ControlePlafond cPlafonds;
    private final RegistreIdempotence cRegistre;
    private final JournalAudit cJournal;
    public PasserelleController(ControleDroits cDroits, ControlePlafond cPlafonds,RegistreIdempotence cRegistre,JournalAudit cJournal) {
        this.cDroits = cDroits;
        this.cPlafonds = cPlafonds;
        this.cRegistre = cRegistre;
        this.cJournal = cJournal;
    }

    private ResponseEntity<Reponse> decider(int statut,String decision,String motif,Demande d,String cle){
        String cAudit="agent="+d.agent()+"|dossier="+d.dossierDemande()+"|montant="+d.montant()+"|commentaire="+d.commentaire()+"|modele="+d.versionModele()+"|cle="+cle+"|decision="+decision+"|motif="+motif+"|plafond="+cPlafonds.getPlafond();
        cJournal.ajouter(cAudit);
        return ResponseEntity.status(statut).body(new Reponse(decision,motif));
    }
    @PostMapping("/outils/rembourser")
    public ResponseEntity<Reponse> rembourser(@RequestBody Demande demande, @RequestHeader(value="Idempotency-Key",required=false) String key) {

        if( key == null || key.isBlank()){
            return decider(400,"REFUSE","CLE_ABSENTE",demande,key);
        }
        if (!cDroits.autorise(demande.agent(),"rembourser", demande.dossierEnCours(), demande.dossierDemande())){
            return decider(403,"REFUSE","DROITS",demande,key);
        }
        if (!cPlafonds.autorise(demande.montant())) {
            return decider(403, "REFUSE", "PLAFOND", demande, key);
        }
        if (!cRegistre.enregistrer(key)) {
            return decider(409, "REFUSE", "DEJA_TRAITE", demande, key);
        }


        return decider(200, "AUTORISE", null, demande, key);
    }
}
