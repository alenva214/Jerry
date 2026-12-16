package com.jerry.pet;

import java.io.*;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class SearxPreview {
    static final String ORIGIN="v12_searx_origin";
    private static final int LIMIT=192*1024;
    static final class Hit {
        final String title,url,summary;
        Hit(String title,String url,String summary){this.title=title;this.url=url;this.summary=summary;}
    }
    static String origin(String value){
        if(value==null||value.length()>240)return null;
        try{
            URI uri=URI.create(value.trim());
            String host=uri.getHost();
            if(!"https".equalsIgnoreCase(uri.getScheme())||host==null||
                !host.matches("(?i)(?:[a-z0-9-]+\\.)+[a-z][a-z0-9-]*")||host.toLowerCase(Locale.ROOT).endsWith(".local")||
                uri.getUserInfo()!=null||uri.getPort()!=-1||uri.getRawFragment()!=null||uri.getRawQuery()!=null||
                !(uri.getRawPath().isEmpty()||uri.getRawPath().equals("/")))return null;
            return "https://"+host.toLowerCase(Locale.ROOT);
        }catch(IllegalArgumentException e){return null;}
    }
    static String query(String raw){
        if(raw==null||raw.length()>250)return null;
        String q=raw.trim().replaceFirst("(?i)^(?:search the web|search web|web search) *: *","");
        return q.length()<=180&&MessageRoute.cloudConsultable(q)?q:null;
    }
    static String requestUrl(String configured,String exact)throws IOException{
        String site=origin(configured);
        if(site==null||exact==null||!exact.equals(query(exact)))throw new IOException("Invalid search request");
        return site+"/search?format=json&q="+URLEncoder.encode(exact,"UTF-8");
    }
    static List<Hit> lookup(String configured,String exact)throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)URI.create(requestUrl(configured,exact)).toURL().openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(4000);c.setReadTimeout(5000);
        c.setRequestProperty("Accept","application/json");
        try{
            if(c.getResponseCode()!=200)throw new IOException("Search unavailable");
            try(InputStream in=c.getInputStream()){return decode(in);}
        }finally{c.disconnect();}
    }
    static List<Hit> decode(InputStream in)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buffer=new byte[4096];
        long start=System.nanoTime();
        for(int n;(n=in.read(buffer))!=-1;){
            if(bytes.size()+n>LIMIT||System.nanoTime()-start>8_000_000_000L)throw new IOException("Search response exceeded its limit");
            bytes.write(buffer,0,n);
        }
        JSONArray rows=new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8)).getJSONArray("results");
        List<Hit> hits=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        for(int i=0;i<Math.min(rows.length(),30)&&hits.size()<3;i++){
            JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            String url=row.optString("url","");
            if(!safeLink(url)||!seen.add(url))continue;
            hits.add(new Hit(plain(row.optString("title",""),90),url,plain(row.optString("content",""),220)));
        }
        return hits;
    }
    private static boolean safeLink(String raw){
        if(raw.length()>320||raw.contains("(")||raw.contains(")"))return false;
        try{
            URI u=URI.create(raw);
            return ("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))
                &&u.getHost()!=null&&u.getUserInfo()==null;
        }catch(IllegalArgumentException e){return false;}
    }
    private static String plain(String s,int length){
        s=s.substring(0,Math.min(s.length(),2000)).replaceAll("<[^>]{0,400}>"," ")
            .replaceAll("[\\p{Cntrl}\\p{Cf}]+"," ").replaceAll("\\s+"," ").trim();
        return s.substring(0,Math.min(s.length(),length));
    }
    private SearxPreview(){}
}
