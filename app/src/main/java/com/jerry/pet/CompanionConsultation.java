package com.jerry.pet;

import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Bitmap;
import java.io.IOException;
import java.util.function.BooleanSupplier;

final class CompanionConsultation {
    static String reply(Context scope,String question,String history,Bitmap image,BooleanSupplier stillCurrent)throws IOException {
        if(image!=null)return GemmaBrain.ask(scope,question,history,image);
        return GraphConsultation.run(question,()->{
            KeyguardManager lock=scope.getSystemService(KeyguardManager.class);
            return lock!=null&&!lock.isKeyguardLocked()&&stillCurrent.getAsBoolean()&&
                CloudKeyVault.has(scope)&&ProfileScope.prefs(scope).getBoolean(CloudKeyVault.AUTOMATIC,false);
        },()->GemmaBrain.consultDecision(scope,question),
            text->OpenRouterCloud.send(CloudKeyVault.load(scope),text,false),
            advice->advice==null?GemmaBrain.ask(scope,question,history,null):GemmaBrain.withAdvice(scope,question,advice));
    }
    private CompanionConsultation(){}
}
