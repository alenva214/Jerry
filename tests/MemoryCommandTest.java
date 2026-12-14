package com.jerry.pet;
final class MemoryCommandTest {
    private static void expect(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        expect(MemoryCommand.saves(" Remember that I prefer tea "));
        expect("I prefer tea".equals(MemoryCommand.fact(" Remember that I prefer tea ")));
        expect(MemoryCommand.fact("Remember that") == null);
        expect(MemoryCommand.fact("Remember that " + "x".repeat(301)) == null);
        expect(MemoryCommand.fact("I wish you'd remember that fact") == null);
        expect(MemoryCommand.reads("What do you remember?"));
        expect(!MemoryCommand.reads("Tell me what you remember about cats"));
        expect(!MemoryCommand.reads("show memory and open Gmail"));
        expect("first second".equals(MemoryCommand.clean("first\nsecond")));
        System.out.println("Explicit memory command tests passed");
    }
}
