package com.jerry.pet;

public final class FridayPhraseTest {
    public static void main(String[] args) {
        if (!FridayPhrase.matches("hey friday", "hey", .95, "friday", .85)) throw new AssertionError("exact phrase");
        for (String other : new String[] {null, "", "hey", "friday", "hi friday",
                "hey fried eggs", "hey friday night", "hey jarvis", "[unk] hey friday", "hey friday [unk]"}) {
            if (FridayPhrase.matches(other, "hey", 1, "friday", 1)) throw new AssertionError("accepted " + other);
        }
        for (double bad : new double[] {.34, .82, Double.NaN, 1.01}) {
            if (FridayPhrase.matches("hey friday", "hey", bad, "friday", 1)
                    || FridayPhrase.matches("hey friday", "hey", 1, "friday", bad)) {
                throw new AssertionError("bad confidence: " + bad);
            }
        }
        if (FridayPhrase.matches("hey friday", "hi", 1, "friday", 1)) throw new AssertionError("wrong token");
        if (!FridayPhrase.GRAMMAR.contains("\"hey friday\"") ||
                !FridayPhrase.GRAMMAR.contains("\"[unk]\"")) throw new AssertionError("competing grammar");
        System.out.println("Friday wake: completed exact phrase only");
    }
}
