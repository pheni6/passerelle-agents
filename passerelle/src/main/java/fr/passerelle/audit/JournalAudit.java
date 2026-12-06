package fr.passerelle.audit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

public class JournalAudit {
    private final List<EntreeAudit> lstEntrees = new ArrayList<EntreeAudit>();
    private static final String ZEROS = "0".repeat(64);

    public static String calculerHash(int numero,String contenu,String hashPrecedent){
        String cle_hash=numero + "|"+contenu+"|"+hashPrecedent;
        byte [] hash;
        try {
            hash=MessageDigest.getInstance("SHA-256").digest(cle_hash.getBytes(StandardCharsets.UTF_8));
        }
        catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        String xHash = HexFormat.of().formatHex(hash);
        return xHash;
    }

    public synchronized EntreeAudit ajouter(String contenu){
        String hashPrecedent=ZEROS;
        EntreeAudit derniereEntree=null;
        if (!lstEntrees.isEmpty()){
            derniereEntree=lstEntrees.getLast();
        }


        if (derniereEntree!= null){
            hashPrecedent=derniereEntree.hash();
        }

        EntreeAudit newEntree=new EntreeAudit(lstEntrees.size()+1,contenu,hashPrecedent,calculerHash(lstEntrees.size()+1,contenu,hashPrecedent));
        lstEntrees.add(newEntree);
        return newEntree;
    }
    public List<EntreeAudit> entrees(){
        return List.copyOf(lstEntrees);
    }
    public static boolean verifier(List<EntreeAudit> entrees){
        String hashAttendu = ZEROS;

        for (int i = 0; i < entrees.size(); i++) {
           EntreeAudit e = entrees.get(i);
           int numeroAttendu = i+1;
           if (numeroAttendu != e.numero() || !e.hashPrecedent().equals(hashAttendu) || !calculerHash(e.numero(),e.contenu(),e.hashPrecedent()).equals(e.hash())){
               return false;
           }
           hashAttendu=e.hash();
        }
        return true;
    }
    public boolean verifier(){
        return verifier(lstEntrees);
    }
}
