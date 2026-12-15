package com.jerry.pet;
import android.content.Context;
import android.content.Intent;
public final class IntakeInboxActivity extends LedgerActivity {
    static Intent launch(Context c,String profileId){return launch(c,profileId,null);}
    static Intent launch(Context c,String profileId,String reviewedText){
        Intent i=LocalLedger.launch(c,IntakeInboxActivity.class,profileId);
        if(IntakeDraft.valid(reviewedText))i.putExtra(LocalLedger.TEXT,reviewedText);
        return i;
    }
    @Override LocalLedger.Table table(){return LocalLedger.Table.INBOX;}
}
