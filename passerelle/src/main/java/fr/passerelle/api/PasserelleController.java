package fr.passerelle.api;

import fr.passerelle.audit.JournalAudit;
import fr.passerelle.donnees.Masqueur;
import fr.passerelle.idempotence.RegistreIdempotence;
import fr.passerelle.validation.FileValidation;
import fr.passerelle.validation.MotifValidation;
import fr.passerelle.validation.RegleValidation;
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
    private final FileValidation cFile;
    private final RegleValidation cRegle;
    private final Masqueur cMasqueur;
    public PasserelleController(ControleDroits cDroits, ControlePlafond cPlafonds, RegistreIdempotence cRegistre, JournalAudit cJournal, FileValidation file, RegleValidation regle,Masqueur masqueur) {
        this.cDroits = cDroits;
        this.cPlafonds = cPlafonds;
        this.cRegistre = cRegistre;
        this.cJournal = cJournal;
        this.cFile=file;
        this.cRegle = regle;
        this.cMasqueur = masqueur;
    }

    private ResponseEntity<Reponse> decider(int statut,String decision,String motif,Demande d,String cle,String idValidation){
        String cAudit="agent="+d.agent()+"|dossier="+d.dossierDemande()+"|montant="+d.montant()+"|commentaire="+cMasqueur.masquer(d.commentaire())+"|modele="+d.versionModele()+"|cle="+cle+"|decision="+decision+"|motif="+motif+"|plafond="+cPlafonds.getPlafond()+"|validation="+idValidation;
        cJournal.ajouter(cAudit);
        return ResponseEntity.status(statut).body(new Reponse(decision,motif,idValidation));
    }
    @PostMapping("/outils/rembourser")
    public ResponseEntity<Reponse> rembourser(@RequestBody Demande demande, @RequestHeader(value="Idempotency-Key",required=false) String key) {

        if( key == null || key.isBlank()){
            return decider(400,"REFUSE","CLE_ABSENTE",demande,key,null);
        }
        if (!cDroits.autorise(demande.agent(),"rembourser", demande.dossierEnCours(), demande.dossierDemande())){
            return decider(403,"REFUSE","DROITS",demande,key,null);
        }
        if (!cPlafonds.autorise(demande.montant())) {
            return decider(403, "REFUSE", "PLAFOND", demande, key,null);
        }
        if (!cRegistre.enregistrer(key)) {
            return decider(409, "REFUSE", "DEJA_TRAITE", demande, key,null);
        }
        MotifValidation motif=cRegle.evaluer(demande.montant(), demande.commentaire());
        if (!motif.equals(MotifValidation.AUCUN)){
            String idValidation=cFile.soumettre(demande.agent()+" rembourse "+demande.montant() +" sur "+demande.dossierDemande());
            return decider(202, "EN_ATTENTE", motif.toString(), demande, key,idValidation);
        }

        return decider(200, "AUTORISE", null, demande, key,null);
    }
}
