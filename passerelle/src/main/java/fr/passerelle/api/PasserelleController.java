package fr.passerelle.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import fr.passerelle.droits.ControleDroits;
import fr.passerelle.limites.ControlePlafond;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PasserelleController {
    private final ControleDroits cDroits;
    private final ControlePlafond cPlafonds;

    public PasserelleController(ControleDroits cDroits, ControlePlafond cPlafonds) {
        this.cDroits = cDroits;
        this.cPlafonds = cPlafonds;
    }
    @PostMapping("/outils/rembourser")
    public ResponseEntity<Reponse> rembourser(@RequestBody Demande demande) {

        if (!cDroits.autorise(demande.agent(),"rembourser", demande.dossierEnCours(), demande.dossierDemande())){

            return ResponseEntity.status(403).body(new Reponse("REFUSE","DROITS"));
        }
        if (!cPlafonds.autorise(demande.montant())){

            return ResponseEntity.status(403).body(new Reponse("REFUSE","PLAFOND"));
        }
        return ResponseEntity.status(200).body(new Reponse("AUTORISE",null));
    }
}
