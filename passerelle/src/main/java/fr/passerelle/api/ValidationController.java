package fr.passerelle.api;

import fr.passerelle.audit.JournalAudit;
import fr.passerelle.validation.FileValidation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ValidationController {
    private final FileValidation cFile;
    private final JournalAudit cJournal;
    public ValidationController(FileValidation file,JournalAudit cJournal) {
        this.cJournal=cJournal;
        this.cFile=file;
    }
    private  ResponseEntity<Reponse> traiter(String id,boolean reussi,String decisionReussi)
    {
      if (reussi) {
            String ajout="validation="+id+"|decision="+decisionReussi;
            cJournal.ajouter(ajout);
            return ResponseEntity.ok(new Reponse(decisionReussi, null, id));
        } else {
            String statut=cFile.statut(id).name();
            String ajout="validation="+id+"|decision=REFUSE"+"|motif="+statut;
            cJournal.ajouter(ajout);
            return ResponseEntity.status(409).body(new Reponse("REFUSE", statut, id));
        }

        }


    @PostMapping("/validations/{id}/valider")
    public ResponseEntity<Reponse> valider(@PathVariable String id) {
        try {
            return traiter(id, cFile.valider(id),"VALIDEE" );
        } catch (IllegalArgumentException e){
            return ResponseEntity.notFound().build();
        }

    }
    @PostMapping("/validations/{id}/refuser")
    public ResponseEntity<Reponse> refuser(@PathVariable String id) {
        try {
            return traiter(id, cFile.refuser(id),"REFUSEE" );
        } catch (IllegalArgumentException e){
        return ResponseEntity.notFound().build();
        }

    }

}
