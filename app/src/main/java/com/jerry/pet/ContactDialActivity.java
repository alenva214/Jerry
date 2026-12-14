package com.jerry.pet;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.view.WindowManager;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** A single, explicitly reviewed outgoing call or the Android dialer. */
public final class ContactDialActivity extends Activity {
    private static final String QUERY="com.jerry.pet.CONTACT_QUERY";
    private static final int PERMISSION=1,PICK=2,CALL_PERMISSION=3;
    private int pending;
    private boolean submitted;
    private String reviewNumber,reviewLabel;
    private String name;
    private AlertDialog dialog;

    static Intent launch(Context context, ContactCommand command){
        return new Intent(context,ContactDialActivity.class).putExtra(QUERY,"Call "+command.target)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ContactCommand command=ContactCommand.parse(getIntent().getStringExtra(QUERY));
        pending=state==null?0:state.getInt("pending");
        reviewNumber=state==null?null:state.getString("review_number");
        reviewLabel=state==null?null:state.getString("review_label");
        if(pending==CALL_PERMISSION)return;
        if(reviewNumber!=null){reviewCall(reviewLabel,reviewNumber);return;}
        if(command.kind==ContactCommand.Kind.NUMBER){reviewCall(null,command.target);return;}
        if(command.kind!=ContactCommand.Kind.NAME){fail("Say Call followed by a contact name or ordinary phone number.");return;}
        name=command.target;
        if(pending!=0)return;
        if(checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED)lookup();
        else consent();
    }
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putInt("pending",pending);state.putString("review_number",reviewNumber);state.putString("review_label",reviewLabel);}
    @Override protected void onDestroy(){if(dialog!=null)dialog.dismiss();super.onDestroy();}

    private void consent(){
        dialog=new AlertDialog.Builder(this).setTitle("Find a phone number")
            .setMessage("Pick a number using Android without giving Friday access to your contacts. Or grant Contacts access so Friday can search for the exact name you asked for.")
            .setPositiveButton("Pick a contact",(d,w)->pick())
            .setNeutralButton("Allow exact lookup",(d,w)->{
                pending=PERMISSION;
                requestPermissions(new String[]{Manifest.permission.READ_CONTACTS},PERMISSION);
            }).setNegativeButton("Cancel",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }

    private void pick(){
        try{
            pending=PICK;
            startActivityForResult(new Intent(Intent.ACTION_PICK).setType(Phone.CONTENT_TYPE),PICK);
        }catch(RuntimeException e){pending=0;fail("This device couldn’t open the contact picker.");}
    }

    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==CALL_PERMISSION){
            pending=0;
            // A permission result may update the screen, but it never places a call.
            reviewCall(reviewLabel,reviewNumber);
            return;
        }
        if(request!=PERMISSION)return;
        pending=0;
        if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)lookup();
        else offerPicker("Contacts access wasn’t granted.");
    }

    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK)return;
        pending=0;
        Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
        if(uri==null){finish();return;}
        if(!"content".equals(uri.getScheme())||!ContactsContract.AUTHORITY.equals(uri.getAuthority())){
            fail("The picker didn’t return a supported contact number.");return;
        }
        new Thread(()->{
            String selected=null;
            try(Cursor cursor=getContentResolver().query(uri,new String[]{Phone.NUMBER},null,null,null)){
                if(cursor!=null&&cursor.moveToFirst()){
                    selected=ContactCommand.phoneNumber(cursor.getString(0));
                    if(cursor.moveToNext())selected=null;
                }
            }catch(RuntimeException ignored){}
            String number=selected;
            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){
                if(number==null)fail("The picker didn’t return a single ordinary phone number.");else reviewCall("Selected contact",number);
            }});
        },"Friday selected contact").start();
    }

    private static final class Match {
        final String label,number;
        Match(String label,String number){this.label=label;this.number=number;}
    }
    private void lookup(){
        new Thread(()->{
            List<Match> matches=null;
            try{
                String wanted=ContactCommand.nameKey(name);
                Uri filtered=Uri.withAppendedPath(Phone.CONTENT_FILTER_URI,Uri.encode(name));
                LinkedHashMap<String,Match> exact=new LinkedHashMap<>();
                try(Cursor db=getContentResolver().query(filtered,new String[]{
                    Phone.DISPLAY_NAME,Phone.CONTACT_ID,Phone.NUMBER,Phone.TYPE,Phone.LABEL
                },null,null,null)){
                    if(db!=null){
                        boolean tooMany=false;int inspected=0;
                        while(db.moveToNext()){
                            if(++inspected>150||exact.size()>=20){tooMany=true;break;}
                            String display=db.getString(0);
                            if(!wanted.equals(ContactCommand.nameKey(display)))continue;
                            String number=ContactCommand.phoneNumber(db.getString(2));
                            if(number==null)continue;
                            String location=Phone.getTypeLabel(getResources(),db.getInt(3),db.getString(4)).toString();
                            String last=number.substring(Math.max(0,number.length()-4));
                            exact.putIfAbsent(db.getString(1)+"|"+number,new Match(display+" · "+location+" · ending "+last,number));
                        }
                        if(!tooMany)matches=new ArrayList<>(exact.values());
                    }
                }
            }catch(RuntimeException ignored){}
            List<Match> found=matches;
            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())show(found);});
        },"Friday exact contact lookup").start();
    }

    private void show(List<Match> matches){
        if(matches==null){offerPicker("Exact lookup couldn’t safely narrow down the result.");return;}
        if(matches.isEmpty()){offerPicker("No exact contact name with an ordinary phone number was found.");return;}
        if(matches.size()==1){
            Match one=matches.get(0);
            reviewCall(one.label,one.number);
            return;
        }
        CharSequence[] labels=new CharSequence[matches.size()];
        for(int i=0;i<labels.length;i++)labels[i]=matches.get(i).label;
        dialog=new AlertDialog.Builder(this).setTitle("Choose the contact number")
            .setItems(labels,(d,i)->reviewCall(matches.get(i).label,matches.get(i).number)).setNegativeButton("Cancel",(d,w)->finish())
            .setNeutralButton("Use contacts picker",(d,w)->pick()).setOnCancelListener(d->finish()).show();
    }
    private void offerPicker(String message){
        dialog=new AlertDialog.Builder(this).setTitle("Find a phone number").setMessage(message)
            .setPositiveButton("Pick a contact",(d,w)->pick()).setNegativeButton("Cancel",(d,w)->finish())
            .setOnCancelListener(d->finish()).show();
    }

    private boolean canCall(String number){
        if(Build.VERSION.SDK_INT<29||!DirectCallPolicy.ordinary(number))return false;
        try{
            TelephonyManager telephony=getSystemService(TelephonyManager.class);
            return telephony!=null&&getSystemService(TelecomManager.class)!=null&&
                !telephony.isEmergencyNumber(number);
        }catch(RuntimeException unavailable){return false;}
    }

    private void reviewCall(String label,String value){
        String number=value==null?null:ContactCommand.phoneNumber(value);
        if(number==null){fail("There is no confirmed ordinary phone number.");return;}
        reviewNumber=number;reviewLabel=label;
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Review phone call")
            .setMessage((label==null?"":label+"\n")+number)
            .setNegativeButton("Cancel",(d,w)->finish()).setOnCancelListener(d->finish());
        if(!canCall(number)){
            b.setMessage((label==null?"":label+"\n")+number+"\n\nThis number must be called from the phone app.")
                .setPositiveButton("Open dialer",(d,w)->dial(number));
        }else if(checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED){
            b.setNeutralButton("Open dialer",(d,w)->dial(number));
            b.setPositiveButton("Allow calls",(d,w)->{
                pending=CALL_PERMISSION;
                try{requestPermissions(new String[]{Manifest.permission.CALL_PHONE},CALL_PERMISSION);}
                catch(RuntimeException e){pending=0;dial(number);}
            });
        }else{
            b.setNeutralButton("Open dialer",(d,w)->dial(number));
            b.setPositiveButton("Call now",(d,w)->placeReviewedCall(number));
        }
        dialog=b.show();
    }

    private void placeReviewedCall(String number){
        if(submitted||isFinishing())return;
        if(!number.equals(reviewNumber)||!canCall(number)||
            checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED){
            dial(number);return;
        }
        submitted=true;
        try{
            getSystemService(TelecomManager.class).placeCall(Uri.fromParts("tel",number,null),new Bundle());
            finish();
        }catch(RuntimeException unavailable){dial(number);}
    }

    private void dial(String value){
        String number=ContactCommand.phoneNumber(value);
        if(number==null){fail("Friday only opens ordinary phone numbers, not dialer codes.");return;}
        try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",number,null)));finish();}
        catch(RuntimeException e){fail("This device doesn’t have an available phone dialer.");}
    }
    private void fail(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();finish();}
}
