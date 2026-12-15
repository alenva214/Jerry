package com.jerry.pet;

import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Bitmap;
import java.io.IOException;
import java.util.function.BooleanSupplier;

final class CompanionConsultation {
    static String reply(Context scope,String question,String history,Bitmap image,BooleanSupplier stillCurrent)throws IOException {
        if(image!=null||PocketTools.parse(question)!=null||PocketTools.translationCommand(question))return GemmaBrain.ask(scope,question,history,image);
        return GraphConsultation.run(question,()->{
            KeyguardManager lock=scope.getSystemService(KeyguardManager.class);
            return lock!=null&&!lock.isKeyguardLocked()&&stillCurrent.getAsBoolean()&&
                CloudKeyVault.has(scope)&&ProfileScope.prefs(scope).getBoolean(CloudKeyVault.AUTOMATIC,false);
        },cloudEligible->GemmaBrain.consultDecision(scope,question,cloudEligible),()->GemmaBrain.localDraft(scope,question),
            text->OpenRouterCloud.send(CloudKeyVault.load(scope),text,false),
            (draft,external)->draft==null?GemmaBrain.ask(scope,question,history,null):GemmaBrain.withDraft(scope,question,history,draft,external));
    }
    static String polishCloud(Context scope,String request,OpenRouterCloud.Result result)throws IOException {
        String answer=GraphConsultation.finalAnswer(GemmaBrain.withDraft(scope,request,"",result.text,true));
        if(!answer.isEmpty())return answer;
        return GemmaBrain.ask(scope,request,"",null);
    }
    private CompanionConsultation(){}
}
