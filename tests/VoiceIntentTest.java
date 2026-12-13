package com.jerry.pet;
public final class VoiceIntentTest {
    private static void expect(Object got,Object wanted){
        if(!got.equals(wanted))throw new AssertionError("Expected "+wanted+" got "+got);
    }
    public static void main(String[] args){
        expect(VoiceIntent.command("HEY JERRY, SET A TIMER FOR FIVE MINUTES",true),"SET A TIMER FOR FIVE MINUTES");
        expect(VoiceIntent.command("Jerry",true),"");
        expect(VoiceIntent.command("I like cherry pie",true),"I like cherry pie");
        expect(VoiceIntent.command("Jerry, read my note",false),"Jerry, read my note");
        expect(VoiceIntent.timerSeconds("set a timer for five minutes"),300);
        expect(VoiceIntent.timerSeconds("set a timer for 40 seconds"),40);
        expect(VoiceIntent.timerSeconds("timer for twenty five minutes"),1500);
        expect(VoiceIntent.timerSeconds("timer for two hours"),7200);
        expect(VoiceIntent.timerSeconds("timer for five days"),-1);
        expect(VoiceIntent.timerSeconds("timer for 999 hours"),-1);
        expect(VoiceIntent.normalize("    STOP talking! "), "stop talking");
        System.out.println("VoiceIntent: 11 cases passed");
    }
}
