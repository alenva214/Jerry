package com.jerry.pet;
public final class ChatSpeechTest {
    public static void main(String[] args){
        eq("Title\nBold and light\nA label and code.",
           ChatSpeech.plain("## Title\n- **Bold** and _light_\n> A [label](https://example.org) and `code`.",200));
        eq("Résumé മലയാളം 2 * 3 player_name",ChatSpeech.plain("**Résumé മലയാളം** 2 * 3 player_name",200));
        eq("a",ChatSpeech.plain("a😀c",2));
        eq("",ChatSpeech.plain(null,8));
        eq("Bold goes deeper. Useful label and escaped *star*.",ChatSpeech.plain(
            "**Bold goes _deeper_.** [Useful **label**](https://example.org/a_(b)) and escaped \\*star\\*.",200));
        eq("A & B\nC",ChatSpeech.plain("1. A &amp; B\n2. C",200));
        eq("code *punctuation*",ChatSpeech.plain("```java\ncode *punctuation*\n```",200));
        eq("Stay here.",ChatSpeech.plain("<span aria-label='Never spoken'>Stay here.</span>",200));
        eq("xxxxxxxxxx",ChatSpeech.plain("x".repeat(50_000),10));
        System.out.println("Chat speech: Markdown-free pronunciation, Unicode and speech length passed");
    }
    private static void eq(String expected,String actual){
        if(!expected.equals(actual))throw new AssertionError("Expected "+expected+" but got "+actual);
    }
}
