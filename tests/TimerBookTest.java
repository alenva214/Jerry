package com.jerry.pet;
import java.util.List;
import static com.jerry.pet.TimerBook.Kind.*;

final class TimerBookTest {
    private static void check(boolean ok,String desc){if(!ok)throw new AssertionError(desc);}
    public static void main(String[] args){
        TimerBook.Action a=TimerBook.parse("Set a pasta timer for five minutes.");
        check(a.kind==START&&a.name.equals("pasta")&&a.seconds==300,"named timer");
        a=TimerBook.parse("Set a timer for 10 seconds called Tea.");
        check(a.kind==START&&a.name.equals("Tea")&&a.seconds==10,"suffix name");
        a=TimerBook.parse("Set a timer for five minutes");
        check(a.kind==START&&a.name.isEmpty()&&a.seconds==300,"unnamed timer");
        a=TimerBook.parse("Please remind me in ten minutes to check the oven.");
        check(a.kind==REMIND&&a.name.equals("check the oven")&&a.seconds==600,"relative reminder");
        check(TimerBook.parse("start a focus timer for ten minutes").kind==NONE,"focus goes to own skill");
        check(TimerBook.parse("How much time is left on my pasta timer?").name.equals("pasta"),"status");
        check(TimerBook.parse("Cancel the pasta timer.").name.equals("pasta"),"named cancel");
        check(TimerBook.parse("Cancel reminder for check the oven.").name.equals("check the oven"),"cancel reminder");
        check(TimerBook.parse("list my timers").kind==LIST,"list");
        check(TimerBook.parse("Check off milk").kind==NONE,"doesn't intercept checklist");
        check(TimerBook.parse("remind me in 0 seconds to eat").seconds<1,"invalid duration");
        check(TimerBook.parse("Set a tea timer for five minutes and make cake").seconds<1,"don't guess a duration");
        TimerBook.Entry tea=new TimerBook.Entry("Tea",1000,false,false);
        TimerBook.Entry pasta=new TimerBook.Entry("Pasta",2200,false,false);
        List<TimerBook.Entry> both=List.of(pasta,tea);
        check(TimerBook.lookup(both,"")==null,"never guess between several");
        check(TimerBook.lookup(both,"tea")==tea,"lookup exact label");
        check(TimerBook.next(both)==1000&&TimerBook.due(both,1750).equals(List.of(tea)),"staggered expiries");
        TimerBook.Entry reminder=new TimerBook.Entry("private reminder",1900,false,true);
        TimerBook.Entry focus=new TimerBook.Entry("Focus",1800,true,false);
        List<TimerBook.Entry> all=List.of(pasta,reminder,tea,focus);
        check(TimerBook.activeCountdowns(all,1000).equals(List.of(focus,pasta)),"future countdowns only in deadline order");
        check(TimerBook.activeCountdowns(all,2200).isEmpty()&&all.size()==4,"empty read preserves all entries");
        check(TimerBook.remaining(61001).equals("1 minute, 2 seconds"),"round up remaining time");
        System.out.println("Timers: parsing, independent expiry and ambiguity checks passed");
    }
}
