package com.jerry.pet;

import java.util.*;
import org.json.*;

public final class OpenRouterCatalogTest {
    static JSONObject row(String id,String price,String output,boolean reason){
        return new JSONObject().put("id",id).put("context_length",65536)
            .put("pricing",new JSONObject().put("prompt",price).put("completion","0"))
            .put("architecture",new JSONObject().put("input_modalities",new JSONArray().put("text"))
                .put("output_modalities",new JSONArray().put(output)))
            .put("supported_parameters",new JSONArray().put("max_tokens").put(reason?"reasoning":"temperature"));
    }
    public static void main(String[] args)throws Exception{
        OpenRouterCatalog c=OpenRouterCatalog.read(new JSONObject().put("data",new JSONArray()
            .put(row("z-ai/glm-5.3:free","0","text",true))
            .put(row("google/gemma-4-31b-it:free","0.0","text",true))
            .put(row("nvidia/nemotron-3.5-lightning:free","0","text",false))
            .put(row("paid/model:free","0.20","text",true))
            .put(row("zero/unmarked","0","text",true))
            .put(row("voice/model:free","0","audio",true))));
        if(c.count()!=3)throw new AssertionError("free text filter");
        if(!c.rank("Debug a race condition",false).get(0).equals("z-ai/glm-5.3:free"))throw new AssertionError("reason");
        if(!c.rank("Draft a meeting agenda",false).get(0).equals("google/gemma-4-31b-it:free"))throw new AssertionError("prose");
        List<String> general=c.rank("What can you tell me about this?",false);
        if(!general.get(0).equals("nvidia/nemotron-3.5-lightning:free")||general.size()!=3||!general.get(2).equals("openrouter/free"))
            throw new AssertionError("general and bounded backup");
        if(OpenRouterCloud.retryableStatus(403,null)||OpenRouterCloud.retryableStatus(402,null)||
            OpenRouterCloud.retryableStatus(429,"0")||!OpenRouterCloud.retryableStatus(503,null))throw new AssertionError("retry gate");
        try{OpenRouterCloud.body("paid/model","a prompt",false);throw new AssertionError("paid body accepted");}
        catch(JSONException expected){}
        System.out.println("Live catalog filter, task ranking, free backups and no credential/refusal retries passed");
    }
}
