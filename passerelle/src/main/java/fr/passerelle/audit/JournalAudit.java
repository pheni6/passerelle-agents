package fr.passerelle.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

public class JournalAudit {

    public static String calculerHash(int numero,String contenu,String hashPrecedent){
        String cle_hash=numero + "|"+contenu+"|"+hashPrecedent;
        byte [] hash=[];
        try {
            hash=MessageDigest.getInstance("SHA-256").digest(cle_hash.getBytes(StandardCharsets.UTF_8));
        }
        catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        String xHash = HexFormat.of().formatHex(hash);
        return xHash;
    }
    private final List<EntreeAudit> = new ArrayList<EntreeAudit>();
    public EntreeAudit ajouter(String contenu){

    }
    public List<EntreeAudit> entrees(){

    }
    public static boolean verifier(List<EntreeAudit> entrees){

    }
    public boolean verifier(){

    }
}
