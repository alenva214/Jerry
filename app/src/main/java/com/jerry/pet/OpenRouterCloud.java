package com.jerry.pet;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Fixed free-only OpenRouter transport; no tools, files, redirects or paid fallback. */
final class OpenRouterCloud {
    static final String LABEL="OpenRouter Free";
    static final String MODEL="openrouter/free";
    static final String TEST="Reply exactly OK";
    private static final String ENDPOINT="https://openrouter.ai/api/v1/chat/completions";
    static final class Result {
        final String text,error;
        Result(String text,String error){this.text=text;this.error=error;}
        boolean ok(){return text!=null;}
    }
    static boolean validKey(String key){return key!=null&&key.matches("sk-or-[A-Za-z0-9_-]{20,190}");}
    static boolean looksCredential(String text){
        return text!=null&&text.matches("(?s).*(?:AQ\\.[A-Za-z0-9_-]{20,}|AIza[A-Za-z0-9_-]{25,}|gsk_[A-Za-z0-9_-]{20,}|gh[pousr]_[A-Za-z0-9_]{12,}|github_pat_[A-Za-z0-9_]{12,}|BEGIN (?:[A-Z]+ )?PRIVATE KEY|sk-[A-Za-z0-9_-]{20,}).*");
    }
    static boolean safeText(String text){return text!=null&&!text.trim().isEmpty()&&text.length()<=2200&&!looksCredential(text);}
    static Result send(String key,String exactText,boolean test){
        if(!validKey(key))return fail("No readable OpenRouter key. Add one in Dashboard.");
        if(!safeText(exactText)||exactText.contains(key)||(test&&!TEST.equals(exactText)))
            return fail("This text can’t be sent. Remove credentials or shorten it.");
        HttpsURLConnection connection=null;
        try{
            connection=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(8000);connection.setReadTimeout(25000);
            connection.setRequestMethod("POST");connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json");
            connection.setRequestProperty("Authorization","Bearer "+key);
            byte[] request=body(exactText,test).toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(request.length);
            try(OutputStream out=connection.getOutputStream()){out.write(request);}
            int status=connection.getResponseCode();
            if(status!=200)return fail(errorFor(status));
            try(InputStream in=connection.getInputStream()){
                ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] buf=new byte[4096];
                for(int n;(n=in.read(buf))!=-1;){
                    if(data.size()+n>262144)return fail("OpenRouter returned too much data.");
                    data.write(buf,0,n);
                }
                JSONObject json=new JSONObject(data.toString("UTF-8"));
                if(json.has("error"))return fail("OpenRouter couldn’t complete the free request.");
                String text=reply(json);
                if(text.isEmpty()||text.contains(key))return fail("OpenRouter didn’t return a usable text reply.");
                return new Result(text.length()>9000?text.substring(0,9000):text,null);
            }
        }catch(Exception e){return fail("Couldn’t complete the OpenRouter request. Check the connection or try again.");}
        finally{if(connection!=null)connection.disconnect();}
    }
    static JSONObject body(String text,boolean test)throws JSONException{
        JSONObject cap=new JSONObject().put("prompt",0).put("completion",0).put("request",0);
        return new JSONObject().put("model",MODEL).put("max_tokens",test?128:1200)
            .put("provider",new JSONObject().put("max_price",cap).put("allow_fallbacks",false))
            .put("messages",new JSONArray().put(new JSONObject().put("role","user").put("content",text)));
    }
    static String reply(JSONObject data){
        JSONArray choices=data.optJSONArray("choices");
        JSONObject top=choices==null?null:choices.optJSONObject(0);
        JSONObject msg=top==null?null:top.optJSONObject("message");
        return msg==null?"":msg.optString("content","").trim();
    }
    static String errorFor(int status){
        if(status==401||status==403)return "OpenRouter didn’t accept this key or request. Check the key and access.";
        if(status==402||status==404)return "No eligible free route is available. No paid model was tried.";
        if(status==429)return "The free route is busy or at its quota. No paid model was tried.";
        if(status>=500)return "The OpenRouter free route is temporarily unavailable.";
        return "OpenRouter didn’t accept this free request.";
    }
    private static Result fail(String error){return new Result(null,error);}
    private OpenRouterCloud(){}
}
