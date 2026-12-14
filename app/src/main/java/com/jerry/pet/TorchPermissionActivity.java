package com.jerry.pet;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

/** Visible opt-in; granting permission does not run or repeat any command. */
public final class TorchPermissionActivity extends Activity {
    private static final int TORCH_PERMISSION=20;
    private boolean pending;
    private AlertDialog rationale;
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED){finish();return;}
        pending=saved!=null&&saved.getBoolean("torch_permission_pending");
        if(pending)return;
        rationale=new AlertDialog.Builder(this).setTitle("Allow the flashlight?")
            .setMessage("Friday uses the camera permission only to switch the flashlight. Friday doesn’t open the camera or take a photo for this command.")
            .setPositiveButton("Continue",(d,w)->{
                pending=true;
                requestPermissions(new String[]{Manifest.permission.CAMERA},TORCH_PERMISSION);
            }).setNegativeButton("Not now",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putBoolean("torch_permission_pending",pending);
    }
    @Override protected void onDestroy(){if(rationale!=null)rationale.dismiss();super.onDestroy();}
    @Override public void onRequestPermissionsResult(int request,String[] names,int[] result){
        super.onRequestPermissionsResult(request,names,result);
        if(request!=TORCH_PERMISSION)return;
        pending=false;
        boolean granted=result.length>0&&result[0]==PackageManager.PERMISSION_GRANTED;
        Toast.makeText(this,granted?"Ready. Say the flashlight command again.":"Flashlight permission wasn’t granted.",Toast.LENGTH_LONG).show();
        finish();
    }
}
