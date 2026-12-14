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
    static boolean validKey(String key,GeminiChoice model){
        return key!=null&&model!=null&&(model.groq()?key.matches("gsk_[A-Za-z0-9_-]{20,150}")
            :!key.startsWith("gsk_")&&key.matches("[A-Za-z0-9_.-]{20,200}"));
    }
    static boolean looksCredential(String text){return text!=null&&text.matches("(?s).*(?:AQ\\.[A-Za-z0-9_-]{20,}|AIza[A-Za-z0-9_-]{25,}|gsk_[A-Za-z0-9_-]{20,}|gh[pousr]_[A-Za-z0-9_]{12,}|github_pat_[A-Za-z0-9_]{12,}|BEGIN (?:[A-Z]+ )?PRIVATE KEY|sk-[A-Za-z0-9_-]{20,}).*");}
    static boolean safeText(String text){
        return text!=null&&!text.trim().isEmpty()&&text.length()<=2200&&!looksCredential(text);
    }
    static Result send(String key,GeminiChoice model,String exactText,boolean test){
        if(!validKey(key,model))return fail("No readable key for that provider. Add a new key in Dashboard.");
        if(model==null||!safeText(exactText)||exactText.contains(key)||(test&&!TEST.equals(exactText)))
            return fail("This text can’t be sent. Remove credentials or shorten it.");
        HttpsURLConnection connection=null;
        try{
            connection=(HttpsURLConnection)new URL(model.groq()?"https://api.groq.com/openai/v1/chat/completions":ENDPOINT+model.id+":generateContent").openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(8000);connection.setReadTimeout(20000);
            connection.setRequestMethod("POST");connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json");
            if(model.groq())connection.setRequestProperty("Authorization","Bearer "+key);
            else connection.setRequestProperty("x-goog-api-key",key);
            byte[] request=(model.groq()?groqBody(model,exactText,test):body(exactText,test)).toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(request.length);
            try(OutputStream out=connection.getOutputStream()){out.write(request);}
            int status=connection.getResponseCode();
            if(status!=200)return fail(errorFor(status,model));
            try(InputStream in=connection.getInputStream()){
                ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] buf=new byte[4096];
                for(int n;(n=in.read(buf))!=-1;){
                    if(data.size()+n>262144)return fail("The cloud provider returned too much data.");
                    data.write(buf,0,n);
                }
                JSONObject json=new JSONObject(data.toString("UTF-8"));
                String text=model.groq()?groqReply(json):reply(json);
                if(text.isEmpty()||text.contains(key))return fail("The cloud provider didn’t return a usable text reply.");
                return new Result(text.length()>9000?text.substring(0,9000):text,null);
            }
        }catch(Exception e){return fail("Couldn’t complete the cloud request. Check your connection or try again.");}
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
    static JSONObject groqBody(GeminiChoice model,String text,boolean test)throws JSONException{
        JSONObject payload=new JSONObject().put("model",model.id).put("max_completion_tokens",test?128:2048)
            .put("messages",new JSONArray().put(new JSONObject().put("role","user").put("content",text)));
        if(model==GeminiChoice.GROQ)payload.put("reasoning_effort",test?"low":"medium");
        return payload;
    }
    static String groqReply(JSONObject data){
        JSONArray choices=data.optJSONArray("choices");
        JSONObject top=choices==null?null:choices.optJSONObject(0);
        JSONObject msg=top==null?null:top.optJSONObject("message");
        return msg==null?"":msg.optString("content","").trim();
    }
    static String errorFor(int status,GeminiChoice model){
        String provider=model.provider();
        if(status==401)return provider+" did not accept the API key.";
        if(status==403)return provider+" blocked this request. Check network access, API permissions, and model availability.";
        if(status==400||status==404)return "The selected model or request is unavailable for this "+provider+" account.";
        if(status==429)return provider+" quota or rate limit reached. No retry was sent.";
        if(status>=500)return provider+" is temporarily unavailable.";
        return provider+" did not accept the request.";
    }
    private static Result fail(String error){return new Result(null,error);}
    private CloudGemini(){}
}
