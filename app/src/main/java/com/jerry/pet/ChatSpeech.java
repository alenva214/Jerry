package com.jerry.pet;

/** A speech-only transformation; the original Markdown stays in chat. */
final class ChatSpeech {
    static String plain(String text,int limit){
        if(text==null||text.isEmpty()||limit<=0)return "";
        String clean=text.replaceAll("(?m)^ {0,3}(?:```|~~~)[^\\r\\n]*$","")
          .replaceAll("(?m)^[ \\t]{0,3}#{1,6}[ \\t]+","")
          .replaceAll("(?m)^[ \\t]*(?:[-+*•]|>+)[ \\t]+","")
          .replaceAll("\\[([^\\]\\r\\n]+)\\]\\([^()\\r\\n]*\\)","$1")
          .replaceAll("\\*{1,3}([^*\\r\\n]+)\\*{1,3}","$1")
          .replaceAll("(?<![\\p{L}\\p{N}_])_{1,3}([^_\\r\\n]+)_{1,3}(?![\\p{L}\\p{N}_])","$1")
          .replaceAll("`+([^`\\r\\n]+)`+","$1").trim();
        if(clean.length()<=limit)return clean;
        int end=Character.isHighSurrogate(clean.charAt(limit-1))?limit-1:limit;
        return clean.substring(0,end).trim();
    }
    private ChatSpeech(){}
}
