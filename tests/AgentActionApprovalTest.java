package com.jerry.pet;
import java.util.Map;
public final class AgentActionApprovalTest {
    private static void check(boolean valid){if(!valid)throw new AssertionError();}
    public static void main(String[] args){
        check(AgentActionApproval.timerMinutes(Map.of("minutes",4))==4);
        check(AgentActionApproval.timerMinutes(Map.of("minutes",4.0))==4);
        check(AgentActionApproval.timerMinutes(Map.of("minutes",4.5))==0);
        check(AgentActionApproval.timerMinutes(Map.of("minutes","4"))==0);
        check(AgentActionApproval.timerMinutes(Map.of("minutes",Double.POSITIVE_INFINITY))==0);
        check(AgentActionApproval.timerMinutes(Map.of("minutes",121))==0);
        check(AgentActionApproval.timerMinutes(Map.of("minutes",4,"other",true))==0);
        check(AgentActionApproval.volumePercent(Map.of("percent",0))==0);
        check(AgentActionApproval.volumePercent(Map.of("percent",100.0))==100);
        for(Map<String,?> invalid:java.util.List.<Map<String,?>>of(Map.of(),Map.of("percent",-1),Map.of("percent",101),
            Map.of("percent",12.5),Map.of("percent","50"),Map.of("minutes",25),Map.of("percent",25,"other",true)))
            check(AgentActionApproval.volumePercent(invalid)==-1);
        AgentActionApproval volume=AgentActionApproval.mediaVolume(25,200);
        check(volume.mediaPercent==25&&volume.minutes==0&&volume.approve(100)&&volume.consume(101)&&!volume.consume(102));
        check(AgentActionApproval.settingsPanel(Map.of("panel","wifi"))==AgentActionApproval.Panel.WIFI);
        check(AgentActionApproval.settingsPanel(Map.of("panel","bluetooth"))==AgentActionApproval.Panel.BLUETOOTH);
        check(AgentActionApproval.settingsPanel(Map.of("panel","display"))==AgentActionApproval.Panel.DISPLAY);
        check(AgentActionApproval.settingsPanel(Map.of("panel","android.settings.WIFI_SETTINGS"))==null);
        check(AgentActionApproval.settingsPanel(Map.of("panel","wifi","extra",true))==null);
        AgentActionApproval panels=AgentActionApproval.settings(AgentActionApproval.Panel.WIFI,200);
        check(panels.panel==AgentActionApproval.Panel.WIFI&&panels.mediaPercent<0&&!panels.consume(100));
        AgentActionApproval yes=new AgentActionApproval(4,200);
        check(!yes.consume(100)&&yes.pending(100)&&yes.approve(100)&&!yes.approve(100));
        yes.decline(); // Dismiss after positive button is not a second choice.
        check(yes.consume(105)&&!yes.consume(105));
        AgentActionApproval expired=new AgentActionApproval(4,200);
        check(expired.approve(199)&&!expired.consume(200));
        expired=new AgentActionApproval(4,200);
        check(!expired.approve(200)&&!expired.pending(200));
        AgentActionApproval cancelled=new AgentActionApproval(4,200);
        cancelled.decline();
        check(!cancelled.approve(101)&&!cancelled.consume(101));
        AgentActionApproval stopped=new AgentActionApproval(4,200);
        check(stopped.approve(100));stopped.revoke();
        check(!stopped.consume(101));
        System.out.println("v12 approval: strict minutes, reject/expiry, and one-time confirmation");
    }
}
