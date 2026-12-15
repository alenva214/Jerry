package com.jerry.pet;
import java.io.ByteArrayInputStream;
final class HomeLightRequestTest {
    public static void main(String[] args)throws Exception{
        HomeLightRequest request=HomeLightRequest.create("https://ha.example.org:8123/","light.office",25);
        check(request.endpoint.toString().equals("https://ha.example.org:8123/api/services/light/turn_on"));
        check(request.body.equals("{\"entity_id\":\"light.office\",\"brightness_pct\":25}"));
        check(HomeLightRequest.create("https://a.example","light.a",0).endpoint.getPath().endsWith("/turn_off"));
        for(String origin:new String[]{"http://a.example","https://a.example/path","https://a.example/#x","https://x@a.example","https://a.example/?q=x"})
            reject(origin,"light.office",10);
        reject("https://a.example","switch.heater",75);
        reject("https://a.example","light.all,wildcard",75);
        reject("https://a.example","light.a",101);
        check(ToolTransport.read(new ByteArrayInputStream(new byte[4]),4).length==4);
        try{ToolTransport.read(new ByteArrayInputStream(new byte[5]),4);throw new AssertionError();}
        catch(java.io.IOException expected){}
        System.out.println("Home lights: exact HTTPS origin, fixed light services, bounded reply bytes");
    }
    private static void reject(String server,String entity,int percent){
        try{HomeLightRequest.create(server,entity,percent);throw new AssertionError();}
        catch(IllegalArgumentException expected){}
    }
    private static void check(boolean value){if(!value)throw new AssertionError();}
}
