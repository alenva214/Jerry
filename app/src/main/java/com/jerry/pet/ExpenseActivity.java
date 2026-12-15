package com.jerry.pet;
import android.content.Context;
import android.content.Intent;
public final class ExpenseActivity extends LedgerActivity {
    static Intent launch(Context c,String profileId){return LocalLedger.launch(c,ExpenseActivity.class,profileId);}
    @Override LocalLedger.Table table(){return LocalLedger.Table.EXPENSE;}
}
