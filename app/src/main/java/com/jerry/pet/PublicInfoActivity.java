package com.jerry.pet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.util.Xml;
import android.widget.*;
import java.io.StringReader;
import java.net.URI;
import java.util.*;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;

/** User-started information lookups. No device location, background polling, or AI exposure. */
public final class PublicInfoActivity extends Activity {
    private static final String NEWS="https://feeds.bbci.co.uk/news/world/rss.xml",
        SPORTS="https://feeds.bbci.co.uk/sport/rss.xml", ISS="https://api.wheretheiss.at/v1/satellites/25544";
    private LinearLayout root;
    private TextView results;
    private boolean busy;
    static Intent launch(Context c){return new Intent(c,PublicInfoActivity.class);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);
        root.setPadding(24,24,24,30);scroll.addView(root);setContentView(scroll);
        label("Live information",24);
        label("Each button contacts the listed service once. Nothing runs in the background.",14);
        button("BBC world headlines",()->run(()->rss(NEWS,"BBC News")));
        button("BBC sports headlines",()->run(()->rss(SPORTS,"BBC Sport")));
        button("ISS position",()->run(this::iss));
        label("Aircraft near a point · adsb.lol (25 nautical miles)",17);
        EditText lat=field("Latitude (for example 8.52)",14),lon=field("Longitude (for example 76.94)",14);
        button("Check aircraft around this point",()->{
            try{
                double a=Double.parseDouble(lat.getText().toString().trim()),b=Double.parseDouble(lon.getText().toString().trim());
                if(!Double.isFinite(a)||!Double.isFinite(b)||Math.abs(a)>89.5||Math.abs(b)>179.5)throw new IllegalArgumentException();
                run(()->planes(a,b));
            }catch(IllegalArgumentException bad){results.setText("Enter valid latitude and longitude (within ±89.5° and ±179.5°).");}
        });
        label("Trip and web",17);
        EditText query=field("Destination or search words",180);
        button("Review route in Maps",()->handoff(query,true));
        button("Open web search",()->handoff(query,false));
        results=label("",15);
    }
    private void handoff(EditText query,boolean map){
        String q=query.getText().toString().trim();if(q.isEmpty()){query.setError("Enter a destination or search.");return;}
        Uri u=map?Uri.parse("https://www.google.com/maps/dir/").buildUpon().appendQueryParameter("api","1").appendQueryParameter("destination",q).build():
            Uri.parse("https://duckduckgo.com/").buildUpon().appendQueryParameter("q",q).build();
        try{startActivity(new Intent(Intent.ACTION_VIEW,u));}
        catch(RuntimeException e){results.setText("No browser or map app can open the request.");}
    }
    private interface Work{String get()throws Exception;}
    private void run(Work work){
        if(busy||isFinishing())return;busy=true;results.setText("Fetching public information…");
        new Thread(()->{
            String value;
            try{value=work.get();}catch(Exception e){value="This source didn’t respond. Try again later.";}
            final String render=value;runOnUiThread(()->{if(!isDestroyed()){busy=false;results.setText(render);}});
        },"Friday public lookup").start();
    }
    private String source(String url,int max)throws Exception{
        ToolTransport.Reply response=ToolTransport.send(URI.create(url),null,null,max);
        if(!response.ok())throw new java.io.IOException("Source unavailable "+response.status);
        return response.text;
    }
    private String iss()throws Exception{
        JSONObject j=new JSONObject(source(ISS,24_000));
        if(j.getInt("id")!=25544)throw new IllegalArgumentException();
        double lat=j.getDouble("latitude"),lon=j.getDouble("longitude"),alt=j.getDouble("altitude");
        return String.format(Locale.ROOT,"ISS estimated position · Where the ISS at?%nLatitude %.2f°, longitude %.2f°%nAltitude %.0f km",lat,lon,alt);
    }
    private String planes(double a,double b)throws Exception{
        String url=String.format(Locale.ROOT,"https://api.adsb.lol/v2/lat/%.3f/lon/%.3f/dist/25",a,b);
        JSONObject snapshot=new JSONObject(source(url,350_000));JSONArray rows=snapshot.optJSONArray("ac");
        int count=0;List<String> seen=new ArrayList<>();
        if(rows!=null)for(int i=0;i<rows.length();i++){
            JSONObject x=rows.optJSONObject(i);if(x==null||"ground".equals(x.optString("alt_baro")))continue;
            int feet=x.optInt("alt_baro",-1);
            if(feet<0||feet>70000||x.optDouble("seen_pos",999)>90)continue;
            count++;
            String call=x.optString("flight").trim();
            if(seen.size()<7&&call.matches("[A-Z0-9]{2,10}"))seen.add(call+" · "+feet+" ft");
        }
        return "adsb.lol reports "+count+" recently seen airborne aircraft within 25 nautical miles. Coverage may be incomplete."
            +(seen.isEmpty()?"":"\n\n"+String.join("\n",seen))+"\n\nData: adsb.lol (ODbL).";
    }
    private String rss(String url,String name)throws Exception{
        String xml=source(url,250_000);
        if(xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE"))throw new IllegalArgumentException();
        XmlPullParser p=Xml.newPullParser();
        p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);
        p.setInput(new StringReader(xml));
        List<String> headlines=new ArrayList<>();int item=-1;
        for(int e=p.getEventType();e!=XmlPullParser.END_DOCUMENT&&headlines.size()<8;e=p.next()){
            if(e==XmlPullParser.START_TAG&&"item".equals(p.getName()))item=p.getDepth();
            else if(e==XmlPullParser.END_TAG&&p.getDepth()==item)item=-1;
            else if(e==XmlPullParser.START_TAG&&item>=0&&p.getDepth()==item+1&&"title".equals(p.getName())){
                String text=p.nextText().trim();if(!text.isEmpty()&&text.length()<=220)headlines.add("• "+text);
            }
        }
        return headlines.isEmpty()?"No headlines returned.":name+"\n\n"+String.join("\n\n",headlines);
    }
    private void button(String text,Runnable f){Button b=new Button(this);b.setAllCaps(false);b.setText(text);b.setOnClickListener(v->f.run());root.addView(b);}
    private TextView label(String text,int size){TextView t=new TextView(this);t.setText(text);t.setTextSize(size);root.addView(t);return t;}
    private EditText field(String hint,int max){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setSaveEnabled(false);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});root.addView(e);return e;}
}
