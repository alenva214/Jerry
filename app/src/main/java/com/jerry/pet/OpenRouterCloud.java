package com.jerry.pet;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Fixed free-only OpenRouter transport; no tools, files, redirects or paid fallback. */
final class OpenRouterCloud {
    static final String LABEL="OpenRouter Free";
    static final String MODEL=OpenRouterCatalog.DEFAULT;
    static final String TEST="Reply exactly OK";
    private static final String ENDPOINT="https://openrouter.ai/api/v1/chat/completions";
    static final class Result {
        final String text,error,model;
        final int catalogCount;
        Result(String text,String error,String model,int catalogCount){this.text=text;this.error=error;this.model=model;this.catalogCount=catalogCount;}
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
        long deadline=System.nanoTime()/1_000_000L+32_000L;
        OpenRouterCatalog catalog=catalog();
        Result last=fail("No eligible free route is available. No paid model was tried.");
        for(String model:catalog.rank(exactText,test)){
            if(System.nanoTime()/1_000_000L>=deadline)break;
            Attempt attempt=request(key,model,exactText,test,deadline,catalog.count());
            last=attempt.result;
            if(last.ok()||!attempt.retry)break;
        }
        return last;
    }
    static boolean retryableStatus(int status,String remaining){
        // Do not retry a refusal, an authentication problem, a budget error, or a timed-out request.
        return status==404||status==502||status==503||status==504||(status==429&&!"0".equals(remaining));
    }
    private static final class Attempt{
        final Result result;final boolean retry;
        Attempt(Result result,boolean retry){this.result=result;this.retry=retry;}
    }
    private static Attempt request(String key,String model,String exactText,boolean test,long deadline,int count){
        HttpsURLConnection connection=null;
        try{
            connection=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(4500);
            connection.setReadTimeout((int)Math.max(1000,Math.min(16000,deadline-(System.nanoTime()/1_000_000L))));
            connection.setRequestMethod("POST");connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json");
            connection.setRequestProperty("Authorization","Bearer "+key);
            byte[] request=body(model,exactText,test).toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(request.length);
            try(OutputStream out=connection.getOutputStream()){out.write(request);}
            int status=connection.getResponseCode();
            if(status!=200){
                return new Attempt(fail(errorFor(status)),retryableStatus(status,connection.getHeaderField("X-RateLimit-Remaining")));
            }
            try(InputStream in=connection.getInputStream()){
                JSONObject json=readJson(in,262144);
                if(json.has("error"))return new Attempt(fail("OpenRouter couldn’t complete the free request."),false);
                String text=reply(json);
                if(text.isEmpty()||text.contains(key))return new Attempt(fail("OpenRouter didn’t return a usable text reply."),false);
                String used=displayModel(json.optString("model",model),model);
                return new Attempt(new Result(text.length()>9000?text.substring(0,9000):text,null,used,count),false);
            }
        }catch(Exception e){return new Attempt(fail("Couldn’t complete the OpenRouter request. Check the connection or try again."),false);}
        finally{if(connection!=null)connection.disconnect();}
    }
    private static JSONObject readJson(InputStream in,int limit)throws Exception{
        ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] buf=new byte[8192];
        for(int n;(n=in.read(buf))!=-1;){
            if(data.size()+n>limit)throw new IOException("Response size");
            data.write(buf,0,n);
        }
        return new JSONObject(data.toString("UTF-8"));
    }
    private static OpenRouterCatalog cached=OpenRouterCatalog.empty();
    private static long loadedAt=Long.MIN_VALUE;
    private static synchronized OpenRouterCatalog catalog(){
        long now=System.nanoTime()/1_000_000L;
        if(loadedAt!=Long.MIN_VALUE&&now-loadedAt<900000L)return cached;
        loadedAt=now;
        HttpsURLConnection connection=null;
        try{
            // Public catalog: no API key, user text, or other personal data.
            connection=(HttpsURLConnection)new URL("https://openrouter.ai/api/v1/models").openConnection();
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(3100);connection.setReadTimeout(4000);
            if(connection.getResponseCode()==200)try(InputStream in=connection.getInputStream()){
                cached=OpenRouterCatalog.read(readJson(in,4*1024*1024));
            }else cached=OpenRouterCatalog.empty();
        }catch(Exception e){cached=OpenRouterCatalog.empty();}
        finally{if(connection!=null)connection.disconnect();}
        return cached;
    }
    static String displayModel(String name,String fallback){
        return name!=null&&name.matches("~?[A-Za-z0-9][A-Za-z0-9._~-]{0,80}/[A-Za-z0-9][A-Za-z0-9._~:-]{0,115}")?name:fallback;
    }
    static JSONObject body(String text,boolean test)throws JSONException{return body(MODEL,text,test);}
    static JSONObject body(String model,String text,boolean test)throws JSONException{
        if(!OpenRouterCatalog.freeId(model))throw new JSONException("Paid route not allowed");
        JSONObject cap=new JSONObject().put("prompt",0).put("completion",0).put("request",0);
        return new JSONObject().put("model",model).put("max_tokens",test?128:1200)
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
    private static Result fail(String error){return new Result(null,error,null,0);}
    private OpenRouterCloud(){}
}
