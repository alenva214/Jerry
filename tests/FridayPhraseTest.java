package com.jerry.pet;

public final class FridayPhraseTest {
    public static void main(String[] args) {
        if (!FridayPhrase.matches("hey friday")) throw new AssertionError("exact phrase");
        for (String other : new String[] {null, "", "hey", "friday", "hi friday",
                "hey fried eggs", "hey friday night", "hey jarvis", "[unk] hey friday", "hey friday [unk]"}) {
            if (FridayPhrase.matches(other)) throw new AssertionError("accepted " + other);
        }
        if (!FridayPhrase.GRAMMAR.contains("\"hey friday\"") ||
                !FridayPhrase.GRAMMAR.contains("\"[unk]\"")) throw new AssertionError("competing grammar");
        System.out.println("Friday wake: completed exact phrase only");
    }
}
