package com.jerry.pet;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/** Foreground tools only, fixed size and timeout, no redirects or credential reuse. */
final class ToolTransport {
    static final class Reply {
        final int status;final String text;
        Reply(int status,String text){this.status=status;this.text=text;}
        boolean ok(){return status>=200&&status<300;}
    }
    static Reply send(URI uri,String token,String body,int max)throws IOException{
        if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getFragment()!=null)
            throw new IOException("Invalid HTTPS address.");
        HttpsURLConnection c=(HttpsURLConnection)uri.toURL().openConnection();
        try{
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(6500);c.setReadTimeout(8000);
            c.setRequestProperty("Accept","application/json, application/rss+xml, text/xml, application/xml");
            c.setRequestProperty("User-Agent","Friday-Android/9.0");
            if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
            if(body!=null){
                byte[] bytes=body.getBytes(StandardCharsets.UTF_8);
                c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(bytes.length);
                c.setRequestProperty("Content-Type","application/json");
                try(OutputStream out=c.getOutputStream()){out.write(bytes);}
            }
            int status=c.getResponseCode();
            if(status<200||status>=300)return new Reply(status,"");
            try(InputStream in=c.getInputStream()){
                return new Reply(status,new String(read(in,max),StandardCharsets.UTF_8));
            }
        }finally{c.disconnect();}
    }
    static byte[] read(InputStream in,int max)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] chunk=new byte[4096];for(int n;(n=in.read(chunk))!=-1;){
            if(n>max-out.size())throw new IOException("Response too large.");
            out.write(chunk,0,n);
        }
        return out.toByteArray();
    }
    private ToolTransport(){}
}
