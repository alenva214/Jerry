package com.jerry.pet;

import java.util.Locale;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

/** Only these values can go from edited or stored data to the executor. */
final class RoutineSpec {
    enum Target {
        NONE("Nothing"), WIFI("Wi-Fi settings"), BLUETOOTH("Bluetooth settings"),
        DISPLAY("Display settings"), DND("Do Not Disturb settings"), BATTERY("Battery settings"), CLOCK("Phone Clock"), CAMERA("Camera app");
        final String label;
        Target(String label){this.label=label;}
    }
    final String name,id,timerLabel;
    final boolean checklist;
    final int minutes,volume;
    final Target target;
    RoutineSpec(String name,boolean checklist,int minutes,Target target){
        this(UUID.randomUUID().toString(),name,name,checklist,minutes,target);
    }
    RoutineSpec(String id,String name,String timerLabel,boolean checklist,int minutes,Target target){
        this(id,name,timerLabel,checklist,minutes,target,-1);
    }
    RoutineSpec(String id,String name,String timerLabel,boolean checklist,int minutes,Target target,int volume){
        if(!validId(id)||!validName(timerLabel)||!validName(name)||minutes<0||minutes>120||volume < -1||volume>100||target==null
            ||(!checklist&&minutes==0&&target==Target.NONE&&volume<0))throw new IllegalArgumentException("Invalid routine");
        this.id=id;this.timerLabel=timerLabel.trim();this.name=name.trim();this.checklist=checklist;this.minutes=minutes;this.target=target;this.volume=volume;
    }
    static boolean validName(String name){
        return name!=null&&name.trim().matches("[\\p{L}\\p{N}][\\p{L}\\p{N} _-]{0,31}");
    }
    static String key(String name){return name.trim().toLowerCase(Locale.ROOT);}
    static String request(String raw){
        if(raw==null||raw.length()>65)return null;
        String text=raw.trim().replaceFirst("[.!?]+$","");
        if(!text.regionMatches(true,0,"run routine ",0,12))return null;
        String name=text.substring(12).trim();
        return validName(name)?name:null;
    }
    static String legacyId(String name){
        return UUID.nameUUIDFromBytes(("jarvis-routines-v1:"+key(name)).getBytes(StandardCharsets.UTF_8)).toString();
    }
    static boolean validId(String id){
        return id!=null&&id.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    }
    boolean phoneTimer(){return minutes>0&&target==Target.CLOCK;}
    boolean jarvisTimer(){return minutes>0&&!phoneTimer();}
    String timerName(){return "Routine: "+timerLabel;}
}
