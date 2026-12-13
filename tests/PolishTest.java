package com.jerry.pet;

import java.util.List;
import static com.jerry.pet.LocalSkills.Kind.*;

final class PolishTest {
    static void check(boolean actual,String message){if(!actual)throw new AssertionError(message);}
    public static void main(String[] args){
        check(LocalSkills.pick("What day is it?").kind==DATE,"date");
        check(LocalSkills.pick("Battery level.").kind==BATTERY,"battery");
        check(LocalSkills.pick("Start a focus timer").seconds==1500,"default focus");
        check(LocalSkills.pick("Start a focus timer for ten minutes").seconds==600,"custom focus");
        check(LocalSkills.pick("Start focus timer for zero minutes").seconds<1,"invalid focus");
        check(LocalSkills.pick("Set a timer for one minute").kind==NONE,"let normal timer handle it");
        check(LocalSkills.pick("Add fresh milk to my checklist.").item.equals("fresh milk"),"add item");
        check(LocalSkills.pick("Please add milk to my checklist.").item.equals("milk"),"polite input");
        check(LocalSkills.pick("Ad milk to my checklist.").item.equals("milk"),"common add homophone in explicit list syntax");
        check(LocalSkills.pick("Please put milk on my checklist.").item.equals("milk"),"put alias");
        check(LocalSkills.pick("please check off milk please check off milk please check off").item.equals("milk"),"collapse repeated short transcript");
        check(LocalSkills.pick("mark milk has done").item.equals("milk"),"mark as done");
        check(LocalSkills.pick("Add eggs to the batter").kind==NONE,"don't route unrelated phrasing");
        check(LocalSkills.pick("show my checklist").kind==SHOW_LIST,"read list");
        check(LocalSkills.pick("Check off fresh milk!").item.equals("fresh milk"),"check off exact item");
        check(LocalSkills.itemIndex(List.of("Fresh milk","Cereal"),"fresh milk")==0,"case insensitive");
        check(LocalSkills.itemIndex(List.of("Fresh milk","Cereal"),"milk")==-1,"do not guess a partial item name");
        String text="Cheese is ready. Jerry was very excited! Would you like more?";
        List<CaptionText.Page> pages=CaptionText.split(text,24);
        check(pages.size()==3,"page count");
        check(pages.get(0).text.equals("Cheese is ready."),"page prefers a sentence");
        check(CaptionText.index(pages,text.indexOf("Jerry"))==1,"spoken range selects second page");
        check(CaptionText.index(pages,text.indexOf("Would"))==2,"spoken range selects third page");
        check(CaptionText.index(CaptionText.split("    ",24),0)==-1,"empty caption");
        List<CaptionText.Page> hard=CaptionText.split("1234567🐭78901234567",8);
        check(!Character.isHighSurrogate(hard.get(0).text.charAt(hard.get(0).text.length()-1)),"avoid splitting emoji");
        check(hard.get(1).text.startsWith("🐭"),"keep emoji whole");
        System.out.println("Polish: offline skills and caption pagination passed");
    }
}
