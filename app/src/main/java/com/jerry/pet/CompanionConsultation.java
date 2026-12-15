package com.jerry.pet;

import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Bitmap;
import java.io.IOException;
import java.util.function.BooleanSupplier;

final class CompanionConsultation {
    private static final java.util.concurrent.ConcurrentMap<CompanionLook,GraphConsultation.Route> ROUTES=
        new java.util.concurrent.ConcurrentHashMap<>();
    private static String mark(Context c,String answer,GraphConsultation.Route route){
        if(answer!=null&&!answer.trim().isEmpty())ROUTES.put(ProfileScope.of(c),route);
        return answer;
    }
    static String lastRoute(Context c){
        GraphConsultation.Route route=ROUTES.get(ProfileScope.of(c));
        if(route==null)return "No completed text model reply in this app session.";
        switch(route){
            case CLOUD_ASSISTED:return "OpenRouter supplied a draft · Gemma wrote the answer.";
            case CLOUD_FALLBACK:return "OpenRouter assistance didn’t finish · Gemma answered locally.";
            default:return "Gemma answered locally.";
        }
    }
    static String reply(Context scope,String question,String history,Bitmap image,BooleanSupplier stillCurrent)throws IOException {
        if(image!=null||PocketTools.parse(question)!=null||PocketTools.translationCommand(question))return GemmaBrain.ask(scope,question,history,image);
        return GraphConsultation.run(question,()->{
            KeyguardManager lock=scope.getSystemService(KeyguardManager.class);
            return lock!=null&&!lock.isKeyguardLocked()&&stillCurrent.getAsBoolean()&&
                CloudKeyVault.has(scope)&&ProfileScope.prefs(scope).getBoolean(CloudKeyVault.AUTOMATIC,false);
        },cloudEligible->GemmaBrain.consultDecision(scope,question,cloudEligible),()->GemmaBrain.localDraft(scope,question),
            text->OpenRouterCloud.send(CloudKeyVault.load(scope),text,false),
            (draft,external)->draft==null?GemmaBrain.ask(scope,question,history,null):GemmaBrain.withDraft(scope,question,history,draft,external),
            route->ROUTES.put(ProfileScope.of(scope),route));
    }
    static String polishCloud(Context scope,String request,OpenRouterCloud.Result result)throws IOException {
        String answer=GraphConsultation.finalAnswer(GemmaBrain.withDraft(scope,request,"",result.text,true));
        if(!answer.isEmpty())return mark(scope,answer,GraphConsultation.Route.CLOUD_ASSISTED);
        return mark(scope,GemmaBrain.ask(scope,request,"",null),GraphConsultation.Route.CLOUD_FALLBACK);
    }
    private CompanionConsultation(){}
}
