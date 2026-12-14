package com.jerry.pet;

import java.util.Locale;
import java.util.regex.*;

final class DeviceCommand {
    enum Kind { NONE, MEDIA_READ, MEDIA_SET, UP, DOWN, MUTE, UNMUTE, TORCH_ON, TORCH_OFF, PANEL }
    enum Panel { INTERNET, WIFI, BLUETOOTH, NFC, AIRPLANE, DND, DISPLAY, BATTERY, NOTIFICATIONS, LOCATION, VOLUME, APP }
    static final DeviceCommand NONE=new DeviceCommand(Kind.NONE,null,-1);
    private static final Pattern VOLUME=Pattern.compile("^set (?:the )?(?:media )?volume to ([a-z0-9 ]+?)(?: percent)?$");
    private static final String[] SMALL={"zero","one","two","three","four","five","six","seven","eight","nine","ten","eleven","twelve","thirteen","fourteen","fifteen","sixteen","seventeen","eighteen","nineteen"};
    private static final String[] TENS={"","","twenty","thirty","forty","fifty","sixty","seventy","eighty","ninety"};
    final Kind kind;
    final Panel panel;
    final int percent;
    private DeviceCommand(Kind k,Panel p,int v){kind=k;panel=p;percent=v;}
    private static DeviceCommand action(Kind k){return new DeviceCommand(k,null,-1);}
    private static DeviceCommand panel(Panel p){return new DeviceCommand(Kind.PANEL,p,-1);}

    static DeviceCommand parse(String raw){
        if(raw==null||raw.length()>128||raw.contains("\n")||raw.contains("\r"))return NONE;
        String s=raw.toLowerCase(Locale.ROOT).trim().replace("’","'").replace("wi-fi","wifi")
            .replaceAll("(?<=[a-z])-(?=[a-z])"," ").replace('%',' ').replaceFirst("[.!?]+$","")
            .replaceAll("[ \\t]+"," ").trim().replaceFirst("^please[ ,]+","");
        Matcher m=VOLUME.matcher(s);
        if(m.matches()){
            int v=percent(m.group(1));
            return v>=0&&v<=100?new DeviceCommand(Kind.MEDIA_SET,null,v):NONE;
        }
        switch(s){
            case "media volume":case "what is the media volume":case "what's the media volume":case "what is my media volume": return action(Kind.MEDIA_READ);
            case "volume up":case "media volume up":case "raise media volume":case "turn up the volume": return action(Kind.UP);
            case "volume down":case "media volume down":case "lower media volume":case "turn down the volume":return action(Kind.DOWN);
            case "mute media":case "mute media volume":return action(Kind.MUTE);
            case "unmute media":case "unmute media volume":return action(Kind.UNMUTE);
            case "flashlight on":case "torch on":case "turn on the flashlight":case "turn on flashlight":case "turn on the torch":case "turn on torch":return action(Kind.TORCH_ON);
            case "flashlight off":case "torch off":case "turn off the flashlight":case "turn off flashlight":case "turn off the torch":case "turn off torch":return action(Kind.TORCH_OFF);
            case "open internet settings":case "show internet settings":return panel(Panel.INTERNET);
            case "open wifi settings":case "show wifi settings":return panel(Panel.WIFI);
            case "open bluetooth settings":case "show bluetooth settings":return panel(Panel.BLUETOOTH);
            case "open nfc settings":return panel(Panel.NFC);
            case "open airplane mode settings":return panel(Panel.AIRPLANE);
            case "open do not disturb settings":case "open dnd settings":return panel(Panel.DND);
            case "open display settings":case "open brightness settings":return panel(Panel.DISPLAY);
            case "open battery settings":case "open battery saver settings":return panel(Panel.BATTERY);
            case "open notification settings":case "open notifications settings":return panel(Panel.NOTIFICATIONS);
            case "open location settings":return panel(Panel.LOCATION);
            case "open volume settings":case "open sound settings":return panel(Panel.VOLUME);
            case "open friday app settings":case "open friday permissions":case "open emo app settings":case "open emo permissions":case "open jarvis app settings":case "open jarvis permissions":case "open jerry app settings":case "open jerry permissions":return panel(Panel.APP);
            default:return NONE;
        }
    }
    private static int percent(String s){
        if(s.matches("[0-9]{1,3}"))return Integer.parseInt(s);
        if(s.equals("one hundred")||s.equals("a hundred")||s.equals("hundred"))return 100;
        String[] p=s.split(" ");
        if(p.length==1)for(int i=0;i<SMALL.length;i++)if(p[0].equals(SMALL[i]))return i;
        if(p.length<=2)for(int i=2;i<TENS.length;i++)if(p[0].equals(TENS[i])){
            if(p.length==1)return i*10;
            for(int j=1;j<10;j++)if(p[1].equals(SMALL[j]))return i*10+j;
        }
        return -1;
    }
}
