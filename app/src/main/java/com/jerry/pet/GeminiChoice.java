package com.jerry.pet;

enum GeminiChoice {
    LITE("gemini-3.5-flash-lite","Gemini 3.5 Flash-Lite"),
    FLASH("gemini-3.8-flash","Gemini 3.8 Flash");
    final String id,label;
    GeminiChoice(String id,String label){this.id=id;this.label=label;}
    static GeminiChoice find(String id){return FLASH.id.equals(id)?FLASH:LITE;}
}
