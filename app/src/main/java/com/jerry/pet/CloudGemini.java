package com.jerry.pet;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Fixed official endpoint. No tools, attachments, redirects, raw API errors or background requests. */
final class CloudGemini {
    static final String TEST="Reply exactly OK";
    private static final String ENDPOINT="https://generativelanguage.googleapis.com/v1beta/models/";
    static final class Result {
        final String text,error;
        Result(String text,String error){this.text=text;this.error=error;}
        boolean ok(){return text!=null;}
    }
    static boolean validKey(String key){return key!=null&&key.matches("[A-Za-z0-9_.-]{20,200}");}
    static boolean looksCredential(String text){return text!=null&&text.matches("(?s).*(?:AQ\\.[A-Za-z0-9_-]{20,}|AIza[A-Za-z0-9_-]{25,}|gh[pousr]_[A-Za-z0-9_]{12,}|github_pat_[A-Za-z0-9_]{12,}|BEGIN (?:[A-Z]+ )?PRIVATE KEY|sk-[A-Za-z0-9_-]{20,}).*");}
    static boolean safeText(String text){
        return text!=null&&!text.trim().isEmpty()&&text.length()<=2200&&!looksCredential(text);
    }
    static Result send(String key,GeminiChoice model,String exactText,boolean test){
        if(!validKey(key))return fail("No readable Gemini key. Add a new key in Dashboard.");
        if(model==null||!safeText(exactText)||exactText.contains(key)||(test&&!TEST.equals(exactText)))
            return fail("This text can’t be sent. Remove credentials or shorten it.");
        HttpsURLConnection connection=null;
        try{
            connection=(HttpsURLConnection)new URL(ENDPOINT+model.id+":generateContent").openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(8000);connection.setReadTimeout(20000);
            connection.setRequestMethod("POST");connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json");
            connection.setRequestProperty("x-goog-api-key",key);
            byte[] request=body(exactText,test).toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(request.length);
            try(OutputStream out=connection.getOutputStream()){out.write(request);}
            int status=connection.getResponseCode();
            if(status!=200)return fail(errorFor(status));
            try(InputStream in=connection.getInputStream()){
                ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] buf=new byte[4096];
                for(int n;(n=in.read(buf))!=-1;){
                    if(data.size()+n>262144)return fail("Gemini returned too much data.");
                    data.write(buf,0,n);
                }
                String text=reply(new JSONObject(data.toString("UTF-8")));
                if(text.isEmpty()||text.contains(key))return fail("Gemini didn’t return a usable text reply.");
                return new Result(text.length()>9000?text.substring(0,9000):text,null);
            }
        }catch(Exception e){return fail("Couldn’t complete the Gemini request. Check your connection or try again.");}
        finally{if(connection!=null)connection.disconnect();}
    }
    static JSONObject body(String text,boolean test)throws JSONException{
        return new JSONObject().put("contents",new JSONArray().put(new JSONObject().put("parts",
            new JSONArray().put(new JSONObject().put("text",text)))))
            .put("generationConfig",new JSONObject().put("maxOutputTokens",test?64:1200));
    }
    static String reply(JSONObject data){
        JSONArray candidates=data.optJSONArray("candidates");
        if(candidates==null||candidates.length()==0)return "";
        JSONObject c=candidates.optJSONObject(0);
        JSONObject content=c==null?null:c.optJSONObject("content");
        JSONArray parts=content==null?null:content.optJSONArray("parts");
        StringBuilder text=new StringBuilder();
        if(parts!=null)for(int i=0;i<parts.length();i++){
            JSONObject p=parts.optJSONObject(i);
            if(p!=null&&!p.optBoolean("thought"))text.append(p.optString("text",""));
        }
        return text.toString().trim();
    }
    static String errorFor(int status){
        if(status==400||status==401||status==403)return "Google rejected the request. Check the key, API access, and model availability.";
        if(status==404)return "This Gemini model isn’t available for the key. Try another model in Dashboard.";
        if(status==429)return "Gemini quota or rate limit reached. Nothing else was sent.";
        if(status>=500)return "Google Gemini is temporarily unavailable.";
        return "Google didn’t accept the Gemini request.";
    }
    private static Result fail(String error){return new Result(null,error);}
    private CloudGemini(){}
}
