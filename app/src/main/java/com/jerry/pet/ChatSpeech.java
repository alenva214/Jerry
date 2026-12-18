package com.jerry.pet;

import org.commonmark.node.*;
import org.commonmark.parser.Parser;

/** A local speech-only traversal. The displayed and archived Markdown is unchanged. */
final class ChatSpeech {
    private static final int MAX_MARKDOWN=24000;
    private static final Parser PARSER=Parser.builder().build();

    static String plain(String text,int limit){
        if(text==null||text.isEmpty()||limit<=0)return "";
        Node document=PARSER.parse(bounded(text,MAX_MARKDOWN));
        StringBuilder out=new StringBuilder();
        // Iterative traversal keeps deeply nested quotes and emphasis off the Java stack.
        for(Node node=document.getFirstChild();node!=null&&out.length()<=limit;){
            if(node instanceof Paragraph||node instanceof Heading||node instanceof ThematicBreak)line(out);
            if(node instanceof Text)out.append(((Text)node).getLiteral());
            else if(node instanceof Code)out.append(((Code)node).getLiteral());
            else if(node instanceof SoftLineBreak||node instanceof HardLineBreak)line(out);
            else if(node instanceof FencedCodeBlock){
                line(out);out.append(((FencedCodeBlock)node).getLiteral());line(out);
            }else if(node instanceof IndentedCodeBlock){
                line(out);out.append(((IndentedCodeBlock)node).getLiteral());line(out);
            }
            // A link or image contributes its visible label only. HTML is never evaluated.
            Node child=node.getFirstChild();
            if(child!=null){node=child;continue;}
            while(node!=null&&node!=document&&node.getNext()==null)node=node.getParent();
            node=node==null||node==document?null:node.getNext();
        }
        return bounded(out.toString().trim(),limit).trim();
    }
    private static void line(StringBuilder out){
        if(out.length()!=0&&out.charAt(out.length()-1)!='\n')out.append('\n');
    }
    private static String bounded(String text,int limit){
        if(text.length()<=limit)return text;
        return text.substring(0,Character.isHighSurrogate(text.charAt(limit-1))?limit-1:limit);
    }
    private ChatSpeech(){}
}
