package com.jerry.pet;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import org.json.*;

/** Uses live price and modality declarations; curated preferences only break ties within free candidates. */
final class OpenRouterCatalog {
    private static final Pattern FREE=Pattern.compile("~?[a-z0-9][a-z0-9._~-]{0,80}/[a-z0-9][a-z0-9._~-]{0,110}:free");
    private static final Pattern REASONING=Pattern.compile("(?i)\\b(debug|diagnose|troubleshoot|prove|derive|algorithm|deadlock|race condition|stack trace|complexity|code|program|calculate|solve|analy[sz]e|why does|compare)\\b");
    private static final Pattern WRITING=Pattern.compile("(?i)\\b(draft|write|rewrite|summari[sz]e|essay|story|email|translate|outline|brainstorm)\\b");
    static final String DEFAULT="openrouter/free";
    static final int MAX_ATTEMPTS=3;
    private static final class Entry{
        final String id;final boolean reasoning;final int context;
        Entry(String id,boolean reasoning,int context){this.id=id;this.reasoning=reasoning;this.context=context;}
    }
    private final List<Entry> entries;
    private OpenRouterCatalog(List<Entry> entries){this.entries=Collections.unmodifiableList(new ArrayList<>(entries));}
    static OpenRouterCatalog empty(){return new OpenRouterCatalog(Collections.emptyList());}
    static boolean freeId(String id){return id!=null&&(DEFAULT.equals(id)||FREE.matcher(id).matches());}
    static OpenRouterCatalog read(JSONObject response){
        List<Entry> nodes=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        JSONArray rows=response.optJSONArray("data");
        for(int i=0;rows!=null&&i<Math.min(4000,rows.length());i++){
            JSONObject item=rows.optJSONObject(i);
            if(item==null)continue;
            String id=item.optString("id","");
            if(!freeId(id)||DEFAULT.equals(id)||!seen.add(id))continue;
            JSONObject prices=item.optJSONObject("pricing"), arch=item.optJSONObject("architecture");
            if(prices==null||arch==null||!zero(prices.opt("prompt"))||!zero(prices.opt("completion"))
                ||(prices.has("request")&&!zero(prices.opt("request")))
                ||(prices.has("internal_reasoning")&&!zero(prices.opt("internal_reasoning")))
                ||!contains(arch.optJSONArray("input_modalities"),"text")||!contains(arch.optJSONArray("output_modalities"),"text"))continue;
            JSONArray params=item.optJSONArray("supported_parameters");
            if(params!=null&&!contains(params,"max_tokens"))continue;
            nodes.add(new Entry(id,contains(params,"reasoning")||contains(params,"reasoning_effort"),
                Math.max(0,item.optInt("context_length",0))));
        }
        return new OpenRouterCatalog(nodes);
    }
    private static boolean contains(JSONArray arr,String expected){
        if(arr!=null)for(int j=0;j<arr.length();j++)if(expected.equals(arr.optString(j)))return true;
        return false;
    }
    private static boolean zero(Object value){
        if(value==null||value==JSONObject.NULL)return false;
        try{return new BigDecimal(value.toString()).signum()==0;}
        catch(NumberFormatException e){return false;}
    }
    static boolean shortHard(String text){
        return text!=null&&text.length()>=22&&text.matches(
            "(?is)^(?:please )?(?:debug|diagnose|troubleshoot|prove|derive|solve|analy[sz]e|why does|compare)\\b.*")
            &&text.matches("(?is).*\\b(?:deadlock|race condition|stack trace|algorithm|runtime|complexity|segfault|regression|invariant|differential|eigenvalue|cryptographic|concurrency|recursion|memory leak|data leakage)\\b.*");
    }
    int count(){return entries.size();}
    List<String> rank(String request,boolean test){
        if(test||entries.isEmpty())return Collections.singletonList(DEFAULT);
        List<Entry> sorted=new ArrayList<>(entries);
        boolean reason=REASONING.matcher(request).find(), prose=!reason&&WRITING.matcher(request).find();
        sorted.sort(Comparator.<Entry>comparingInt(x->score(x,reason,prose)).reversed().thenComparing(x->x.id));
        List<String> list=new ArrayList<>();
        for(Entry e:sorted){
            if(list.size()==MAX_ATTEMPTS-1)break;
            list.add(e.id);
        }
        list.add(DEFAULT);return Collections.unmodifiableList(list);
    }
    private static int score(Entry e,boolean reason,boolean prose){
        int points=Math.min(20,e.context/8192);
        if(reason&&e.reasoning)points+=20;
        if(e.id.equals("z-ai/glm-5.3:free"))points+=reason?55:8;
        if(e.id.equals("google/gemma-4-31b-it:free"))points+=prose?55:12;
        if(e.id.equals("nvidia/nemotron-3.5-lightning:free"))points+=!reason&&!prose?50:4;
        return points;
    }
}
