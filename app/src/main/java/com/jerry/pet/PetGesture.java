package com.jerry.pet;

/** Resolves tap/hold sequences on one touch target. It has no Android dependencies. */
final class PetGesture {
    static final long GAP=290, TALK_HOLD=310, SCREEN_HOLD=2000;
    enum Action { NONE, REACT, TALK_START, TALK_STOP, TALK_CANCEL, LOCK_START, LOCK_STOP, SCREEN, CLEAR }
    private boolean down,move,fired,locked,holdRecording;
    private int taps;
    private long deadline=Long.MAX_VALUE;
    long due(){return deadline;}
    void lock(boolean value){locked=value;}
    boolean locked(){return locked;}
    Action down(long now){
        Action due=advance(now);
        down=true;move=false;fired=false;
        deadline=locked||taps>=2?Long.MAX_VALUE:now+(taps==1?SCREEN_HOLD:TALK_HOLD);
        return due;
    }
    Action advance(long now){
        if(now<deadline)return Action.NONE;
        deadline=Long.MAX_VALUE;
        if(down){
            if(move||locked)return Action.NONE;
            fired=true;
            if(taps==1){taps=0;return Action.SCREEN;}
            taps=0;holdRecording=true;return Action.TALK_START;
        }
        int count=taps;taps=0;
        return count==2?Action.LOCK_START:count==1?Action.REACT:Action.NONE;
    }
    void drag(){
        if(!down||fired)return;
        move=true;taps=0;deadline=Long.MAX_VALUE;
    }
    boolean canDrag(){return down&&!fired&&!locked;}
    Action up(long now){
        if(!down)return Action.NONE;
        if(holdRecording){holdRecording=false;down=false;deadline=Long.MAX_VALUE;return Action.TALK_STOP;}
        down=false;
        if(locked){resetTouch();return move?Action.NONE:Action.LOCK_STOP;}
        if(fired||move){resetTouch();return Action.NONE;}
        if(++taps==3){resetTouch();return Action.CLEAR;}
        deadline=now+GAP;
        return Action.NONE;
    }
    Action cancel(){
        boolean finish=holdRecording;
        holdRecording=false;resetTouch();
        return finish?Action.TALK_CANCEL:Action.NONE;
    }
    private void resetTouch(){taps=0;down=false;deadline=Long.MAX_VALUE;}
}
