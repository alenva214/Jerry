package com.jerry.pet;
import org.json.JSONObject;
public final class OpenRouterCloudTest {
    public static void main(String[] args)throws Exception{
        JSONObject body=OpenRouterCloud.body("Reply exactly OK",true);
        JSONObject provider=body.getJSONObject("provider");
        JSONObject cap=provider.getJSONObject("max_price");
        if(!"openrouter/free".equals(body.getString("model"))||body.has("models")||body.has("tools")||
            provider.getBoolean("allow_fallbacks")||cap.getInt("completion")!=0||cap.getInt("prompt")!=0||
            cap.getInt("request")!=0||body.getJSONArray("messages").length()!=1)
            throw new AssertionError("Free only, no fallback or tools");
        if(!OpenRouterCloud.reply(new JSONObject("{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}")).equals("OK"))
            throw new AssertionError("Normal text response");
        if(OpenRouterCloud.safeText("key: sk-or-v1-"+"abc".repeat(20))||OpenRouterCloud.safeText("gsk_"+"abc".repeat(20)))
            throw new AssertionError("Secret not eligible for review");
        if(!OpenRouterCloud.errorFor(429).contains("No paid model"))throw new AssertionError("No paid retry");
        System.out.println("OpenRouter fixed free model, zero caps, one text message and credential guard passed");
    }
}
