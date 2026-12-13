package com.jerry.pet;

public final class ContactCommandTest {
    public static void main(String[] args){
        eq("Call Mom",ContactCommand.Kind.NAME,"Mom");
        eq("Please, call Asha O’Neil.",ContactCommand.Kind.NAME,"Asha O’Neil");
        eq("call അച്ഛൻ",ContactCommand.Kind.NAME,"അച്ഛൻ");
        eq("Call +91 (987) 654-3210",ContactCommand.Kind.NUMBER,"+919876543210");
        eq("Call plus nine one nine eight seven six five four three two one zero",ContactCommand.Kind.NUMBER,"+919876543210");
        eq("Call 112",ContactCommand.Kind.NUMBER,"112");
        for(String raw:new String[]{"Call","Call *#06#","Call **21*12345678#","Call 8881234;911","Call 8881234,911","Call 5550101 ext 3","Call +00000","Call 0111122233344455"}){
            eq(raw,ContactCommand.Kind.INVALID,"");
        }
        eq("Call me when it's ready",ContactCommand.Kind.NONE,"");
        eq("Call it a day",ContactCommand.Kind.NONE,"");
        eq("Don't call Mom",ContactCommand.Kind.NONE,"");
        if(!ContactCommand.nameKey(" HéLen  O’Neil ").equals(ContactCommand.nameKey("HE\u0301LEN O'NEIL")))throw new AssertionError("name key");
        System.out.println("Contact commands: exact name normalization, ordinary numbers, and special-code rejection passed");
    }
    private static void eq(String raw,ContactCommand.Kind kind,String target){
        ContactCommand c=ContactCommand.parse(raw);
        if(c.kind!=kind||!c.target.equals(target))throw new AssertionError("Classification mismatch for "+raw);
    }
}
