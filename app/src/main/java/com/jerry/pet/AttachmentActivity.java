package com.jerry.pet;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;

/** A transient, non-exported bridge to Android's consent and file pickers. */
public final class AttachmentActivity extends Activity {
    private static final int SCREEN = 1, FILE = 2;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) return;
        try {
            String action = getIntent().getAction();
            if ("screen".equals(action)) {
                startActivityForResult(getSystemService(MediaProjectionManager.class)
                        .createScreenCaptureIntent(), SCREEN);
            } else {
                Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("audio/*");
                startActivityForResult(picker, FILE);
            }
        } catch (RuntimeException e) {
            notifyPet(new Intent().setAction("attachment-cancel"));
            finish();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        Intent next = new Intent();
        if (result != RESULT_OK || data == null) {
            next.setAction("attachment-cancel");
        } else if (request == SCREEN) {
            next.setAction("capture").putExtra("consent", data);
        } else if (request == FILE && data.getData() != null) {
            next.setAction("attach").setData(data.getData())
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            next.setAction("attachment-cancel");
        }
        notifyPet(next);
        finish();
    }

    private void notifyPet(Intent intent) {
        startService(intent.setClass(this, PetService.class));
    }
}
