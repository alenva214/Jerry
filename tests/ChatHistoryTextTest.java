package com.jerry.pet;
import java.util.Arrays;
class ChatHistoryTextTest {
    public static void main(String[] args){
        if(!ChatHistoryText.title("  A new\n title  ").equals("A new title"))throw new AssertionError("title");
        if(!ChatHistoryText.message(" a\n b ").equals("a\n b"))throw new AssertionError("multiline");
        if(!ChatHistoryText.take("xx🙂",3).equals("xx"))throw new AssertionError("surrogate");
        String order=ChatHistoryText.context(Arrays.asList("Assistant: hello","User: hi"));
        if(!order.equals("User: hi\nAssistant: hello"))throw new AssertionError(order);
        String payload="n".repeat(8000);
        String context=ChatHistoryText.context(Arrays.asList("latest",payload,payload,payload,payload,"very old"));
        if(context.length()>2400||!context.endsWith("latest")||context.contains("very old"))throw new AssertionError("context limit");
        System.out.println("Chat history: multiline messages, safe titles, chronological order and bounded model context passed");
    }
}
