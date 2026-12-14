package com.jerry.pet;

final class CompanionPromptsTest {
    public static void main(String[] args){
        for(CompanionLook look:CompanionLook.values()){
            String name=look.nameForUser();
            String chat=CompanionPrompts.chat(look), planner=CompanionPrompts.planner(look);
            if(!chat.startsWith("You are "+name+".")||!chat.contains("current profile")||
                !chat.contains("verified result")||!planner.startsWith("Plan on behalf of "+name+".")||
                !planner.contains("explicit Run tap"))throw new AssertionError(name);
        }
        if(CompanionPrompts.chat(CompanionLook.FRIDAY).equals(CompanionPrompts.chat(CompanionLook.JARVIS)))
            throw new AssertionError("Personas must differ");
        System.out.println("Friday and Jarvis prompts, execution honesty and review boundary passed");
    }
}
