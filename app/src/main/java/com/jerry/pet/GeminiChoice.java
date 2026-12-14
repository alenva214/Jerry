package com.jerry.pet;

enum GeminiChoice {
    LITE("gemini-3.5-flash-lite","Gemini 3.5 Flash-Lite"),
    FLASH("gemini-3.8-flash","Gemini 3.8 Flash"),
    GROQ("openai/gpt-oss-120b","Groq · GPT-OSS 120B"),
    GROQ_LITE("llama-3.1-8b-instant","Groq · Llama 3.1 8B");
    final String id,label;
    GeminiChoice(String id,String label){this.id=id;this.label=label;}
    boolean groq(){return this==GROQ||this==GROQ_LITE;}
    String provider(){return groq()?"Groq":"Google Gemini";}
    static GeminiChoice find(String id){return GROQ.id.equals(id)?GROQ:GROQ_LITE.id.equals(id)?GROQ_LITE:FLASH.id.equals(id)?FLASH:LITE;}
}
