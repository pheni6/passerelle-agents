package fr.passerelle.audit;

import java.util.Map;
import tools.jackson.databind.json.JsonMapper;
public class FormatAudit {
    public static String enJson(Map<String,Object> champs){
        return JsonMapper.shared().writeValueAsString(champs);
    }
}
