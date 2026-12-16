package com.jerry.pet;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
public final class SearxPreviewTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        check("https://search.example.org".equals(SearxPreview.origin("HTTPS://search.example.org/")));
        for(String invalid:new String[]{"http://search.example.org","https://127.0.0.1","https://service.local",
            "https://user@search.example.org","https://search.example.org:444","https://search.example.org/api",
            "https://search.example.org/?q=secret"})
            check(SearxPreview.origin(invalid)==null);
        check(SearxPreview.query("Search web: What is rainfall & pasture yield?").equals("What is rainfall & pasture yield?"));
        check(SearxPreview.requestUrl("https://search.example.org","rain & pasture").endsWith("q=rain+%26+pasture"));
        check(SearxPreview.query("Search web: what is my password?")==null);
        String good="{\"url\":\"https://example.org/report\",\"title\":\"<b>Title</b>\",\"content\":\"Summary\"}";
        String bad="{\"url\":\"javascript:alert(1)\"}";
        String json="{\"results\":["+bad+","+good+","+good+"]}";
        var results=SearxPreview.decode(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
        check(results.size()==1&&results.get(0).title.equals("Title"));
        try{SearxPreview.decode(new ByteArrayInputStream(new byte[210*1024]));throw new AssertionError();}
        catch(java.io.IOException expected){}
        System.out.println("SearXNG: fixed HTTPS origin, exact query encoding, private markers, validated bounded results");
    }
}
