package fr.passerelle.api;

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

    public PasserelleController(ControleDroits cDroits, ControlePlafond cPlafonds,RegistreIdempotence cRegistre) {
        this.cDroits = cDroits;
        this.cPlafonds = cPlafonds;
        this.cRegistre = cRegistre;
    }
    @PostMapping("/outils/rembourser")
    public ResponseEntity<Reponse> rembourser(@RequestBody Demande demande, @RequestHeader(value="Idempotency-Key",required=false) String key) {

        if( key == null || key.isBlank()){
            return ResponseEntity.status(400).body(new Reponse("REFUSE","CLE_ABSENTE"));
        }
        if (!cDroits.autorise(demande.agent(),"rembourser", demande.dossierEnCours(), demande.dossierDemande())){

            return ResponseEntity.status(403).body(new Reponse("REFUSE","DROITS"));
        }
        if (!cPlafonds.autorise(demande.montant())){

            return ResponseEntity.status(403).body(new Reponse("REFUSE","PLAFOND"));
        }
        boolean cEnreg=cRegistre.enregistrer(key);
        if (cEnreg == false){
            return ResponseEntity.status(409).body(new Reponse("REFUSE","DEJA_TRAITE"));
        }
        return ResponseEntity.status(200).body(new Reponse("AUTORISE",null));
    }
}
