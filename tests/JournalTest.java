package com.jerry.pet;
import java.util.List;

final class JournalTest {
    static void check(boolean ok,String desc){if(!ok)throw new AssertionError(desc);}
    public static void main(String[] args){
        check(VoiceJournal.saveText("Please take a note: report due tomorrow.").equals("report due tomorrow."),"save explicit text");
        check(VoiceJournal.saveText("remember this") .isEmpty(),"empty save prompts");
        check(VoiceJournal.saveText("The report is on the desk.")==null,"doesn't auto-save speech");
        check(VoiceJournal.query("Find my notes about the exam").equals("the exam"),"search speech");
        VoiceJournal.Note recent=new VoiceJournal.Note("Send Élan the exam notes",30);
        VoiceJournal.Note old=new VoiceJournal.Note("Exam schedule on paper",20);
        VoiceJournal.Note unrelated=new VoiceJournal.Note("Examination results",10);
        List<VoiceJournal.Note> all=List.of(recent,old,unrelated);
        check(VoiceJournal.find(all,"exam?").equals(List.of(recent,old)),"complete keyword, newest first");
        check(VoiceJournal.find(all,"elan EXAM").equals(List.of(recent)),"accent and case-insensitive intersection");
        check(VoiceJournal.find(all,"???").isEmpty(),"empty queries cannot dump all notes");
        check(VoiceJournal.cap("test🐭",5).equals("test"),"no split surrogate");
        System.out.println("Journal: explicit capture, safe queries and ordered matches passed");
    }
}
