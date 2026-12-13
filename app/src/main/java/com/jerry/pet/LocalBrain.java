package com.jerry.pet;
import android.content.Context;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
final class LocalBrain {
 static synchronized String ask(Context context,String question,String history)throws Exception{
 java.io.File model=new java.io.File(context.getFilesDir(),"jerry.task");
 if(!model.isFile())throw new java.io.IOException("Import a compatible local model in Jerry settings first.");
 LlmInference.LlmInferenceOptions options=LlmInference.LlmInferenceOptions.builder().setModelPath(model.getAbsolutePath()).setMaxTokens(1024).build();
 LlmInference engine=LlmInference.createFromOptions(context,options);
 try{return engine.generateResponse("You are Jerry, a friendly mouse companion. Reply briefly. Context: "+history.substring(Math.max(0,history.length()-1000))+"\nQuestion: "+question);}finally{engine.close();}
 }
}