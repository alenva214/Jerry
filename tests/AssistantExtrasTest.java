package com.jerry.pet;

import static com.jerry.pet.AssistantExtras.Kind.*;
final class AssistantExtrasTest {
    private static void check(boolean ok,String desc){if(!ok)throw new AssertionError(desc);}
    public static void main(String[] args){
        check(AssistantExtras.parse("Repeat that").kind==REPEAT,"repeat");
        check(AssistantExtras.parse("forget this conversation").kind==CLEAR,"clear");
        check(AssistantExtras.parse("Calculate 25 times 4").payload.equals("100"),"multiply");
        check(AssistantExtras.parse("What is 12.5 percent of 80?").payload.equals("10"),"percentage");
        check(AssistantExtras.parse("12 divided by 0").payload.contains("zero"),"zero division");
        check(AssistantExtras.parse("Calculate 0.1 plus 0.2").payload.equals("0.3"),"decimal precision");
        check(AssistantExtras.parse("read my note with 5 plus 4").kind==NONE,"don't guess from other intents");
        AssistantExtras.Request a=AssistantExtras.parse("Prepare a calendar event called Design review");
        check(a.kind==CALENDAR&&a.payload.equals("Design review"),"calendar title only");
        check(AssistantExtras.parse("Send Alen a message").kind==NONE,"no autonomous sending path");
        a=AssistantExtras.parse("Prepare a draft saying I’ll be there.");
        check(a.kind==DRAFT&&a.payload.equals("I’ll be there."),"draft keeps supplied text");
        check(AssistantExtras.parse("Describe this image.").kind==IMAGE,"ask about selected image");
        check(AssistantExtras.parse("Describe this screenshot, focus on the error").payload.equals("focus on the error"),"image scope");
        check(AssistantExtras.parse("Take a screenshot").kind==NONE,"do not capture the screen");
        LocalDialogue d=new LocalDialogue();d.rememberReply("100");
        check(d.lastReply().equals("100"),"repeat uses last reply");
        for(int i=0;i<7;i++)d.addTurn("question "+i,"answer "+i);
        check(!d.context().contains("question 0")&&d.context().contains("answer 6"),"limit in-memory history");
        d.clear();check(d.lastReply().isEmpty()&&d.context().isEmpty(),"clear separate from notes");
        System.out.println("Extras: calculation, explicit review routes and ephemeral context passed");
    }
}
