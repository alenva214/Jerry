package com.jerry.pet;

import static com.jerry.pet.DotHandoff.Kind.*;

final class DotHandoffTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        String fake="exampleDot0001~ExampleHost0001";
        DotHandoff.Command c=DotHandoff.parse("Ask my Dot to find papers on pasture yield.");
        check(c.kind==NEW&&c.text.equals("find papers on pasture yield."),"voice command preserves task wording");
        c=DotHandoff.parse("Please send this task to my Dot: Review the outline.");
        check(c.kind==NEW&&c.text.equals("Review the outline."),"spoken send still just creates a draft");
        check(DotHandoff.parse("Ask my Dot.").text.isEmpty(),"no accidental empty draft");
        check(DotHandoff.parse("Add to my Dot draft, focus on journals").kind==APPEND,"append");
        check(DotHandoff.parse("Replace my Dot draft with find papers").kind==REPLACE,"explicit replacement");
        check(DotHandoff.parse("Open my Dot draft.").kind==OPEN,"open draft");
        check(DotHandoff.parse("Tell my doctor something").kind==NONE,"don't intercept unrelated speech");
        check(DotHandoff.parse("Take a note: ask my Dot to check this").kind==NONE,"don't convert a note into a draft");
        check(DotHandoff.append("First","Second").equals("First\nSecond"),"append with separator");
        check(DotHandoff.append("x".repeat(DotHandoff.LIMIT),"no")==null,"do not silently truncate a full draft");
        check(fake.equals(DotHandoff.idFromLink("https://chatgpt.com/dots?id="+fake.replace("~","%7E")+"&message_id=not_needed")),"canonical valid Dot link");
        check(DotHandoff.destination(fake).equals("https://chatgpt.com/dots?id="+fake),"launch contains only the Dot identifier");
        String[] wrong={"http://chatgpt.com/dots?id=","https://chatgpt.com.evil.test/dots?id=",
                "https://chatgpt.com@elsewhere.test/dots?id=","https://chatgpt.com:444/dots?id=",
                "https://chatgpt.com/c/conversation?id=","https://chatgpt.com/dots?id="+fake+"&i%64="};
        for(String prefix:wrong)check(DotHandoff.idFromLink(prefix+fake)==null,"reject ambiguous or non-Dot links");
        check(DotHandoff.idFromLink("https://chatgpt.com/dots?id="+fake+"%26secret%3Dvalue")==null,"never smuggle extra parameters");
        check(DotHandoff.destination("https://elsewhere.test").equals(DotHandoff.DOTS_HOME),"safe fallback");
        System.out.println("Dot handoff: anchored commands, draft boundaries and canonical destinations passed");
    }
}
