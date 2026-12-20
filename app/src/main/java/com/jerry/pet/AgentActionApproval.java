package com.jerry.pet;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** In-memory, expiring approval tied to one specifically displayed action. */
final class AgentActionApproval {
    private static final int PENDING=0, APPROVED=1, DENIED=2, USED=3;
    private final AtomicInteger state=new AtomicInteger(PENDING);
    final int minutes;
    final int mediaPercent;
    enum Panel {
        WIFI("wifi","Wi-Fi"), BLUETOOTH("bluetooth","Bluetooth"), DISPLAY("display","Display");
        final String id,label;
        Panel(String id,String label){this.id=id;this.label=label;}
    }
    final Panel panel;
    final long until;
    AgentActionApproval(int minutes,long until){this(minutes,-1,null,until);}
    private AgentActionApproval(int minutes,int percent,Panel panel,long until){
        this.minutes=minutes;this.mediaPercent=percent;this.panel=panel;this.until=until;
    }
    static AgentActionApproval mediaVolume(int percent,long until){
        if(percent<0||percent>100)throw new IllegalArgumentException("Invalid volume percent");
        return new AgentActionApproval(0,percent,null,until);
    }
    static AgentActionApproval settings(Panel panel,long until){
        return new AgentActionApproval(0,-1,java.util.Objects.requireNonNull(panel),until);
    }
    static Panel settingsPanel(Map<String,?> args){
        if(args.size()!=1||!(args.get("panel") instanceof String))return null;
        for(Panel entry:Panel.values())if(entry.id.equals(args.get("panel")))return entry;
        return null;
    }
    static int volumePercent(Map<String,?> args){
        if(args.size()!=1||!(args.get("percent") instanceof Number))return -1;
        double n=((Number)args.get("percent")).doubleValue();
        return n>=0&&n<=100&&n==Math.rint(n)?(int)n:-1;
    }
    static int timerMinutes(Map<String,?> args){
        if(args.size()!=1||!(args.get("minutes") instanceof Number))return 0;
        double n=((Number)args.get("minutes")).doubleValue();
        return n>=1&&n<=120&&n==Math.rint(n)?(int)n:0;
    }
    boolean approve(long now){return now<until&&state.compareAndSet(PENDING,APPROVED);}
    void decline(){state.compareAndSet(PENDING,DENIED);}
    boolean pending(long now){return now<until&&state.get()==PENDING;}
    boolean consume(long now){return now<until&&state.compareAndSet(APPROVED,USED);}
    void revoke(){state.getAndUpdate(value->value==USED?USED:DENIED);}
}
