package com.jerry.pet;

import java.util.ArrayDeque;

/** Ephemeral, bounded context; saved voice notes are not passed to the model. */
final class LocalDialogue {
    private final ArrayDeque<String> turns=new ArrayDeque<>();
    private String last="";
    void rememberReply(String message){last=message;}
    String lastReply(){return last;}
    void addTurn(String input,String reply){
        if(turns.size()>=5)turns.removeFirst();
        turns.addLast("You: "+VoiceJournal.cap(input,180)+"\nJerry: "+VoiceJournal.cap(reply,270));
    }
    String context(){
        String out=String.join("\n",turns);
        while(out.length()>950&&turns.size()>1){turns.removeFirst();out=String.join("\n",turns);}
        return out;
    }
    void clear(){turns.clear();last="";}
}
