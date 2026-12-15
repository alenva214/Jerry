package com.jerry.pet;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.BooleanSupplier;

/** Same controls in the floating Tools panel and the in-app toolbox. */
final class AirGesturePanel extends LinearLayout {
    private final AirGestureSession session;
    private final TextView note;
    AirGesturePanel(Context c,BooleanSupplier live,Runnable capture){
        super(c);setOrientation(VERTICAL);
        note=text("Off. Choose one action to arm it.");
        session=new AirGestureSession(c,()->isAttachedToWindow()&&isShown()&&live.getAsBoolean(),note::setText);
        text("Use the sensor near the top of the phone. Cover briefly twice for a double wave, or cover for about a second and lift for a hover.");
        button("Test hover · no action",()->session.arm(AirGestureGate.Pattern.HOVER,()->note.setText("Hover detected. Nothing ran.")));
        button("Test double wave · no action",()->session.arm(AirGestureGate.Pattern.DOUBLE_WAVE,()->note.setText("Double wave detected. Nothing ran.")));
        button("Arm hover · play / pause",()->session.arm(AirGestureGate.Pattern.HOVER,()->note.setText(AirGestureSession.media(c,false))));
        button("Arm double wave · next track",()->session.arm(AirGestureGate.Pattern.DOUBLE_WAVE,()->note.setText(AirGestureSession.media(c,true))));
        if(capture!=null)button("Arm double wave · request screenshot",()->session.arm(AirGestureGate.Pattern.DOUBLE_WAVE,()->{
            note.setText("Opening Android’s capture consent. No image captured yet.");capture.run();
        }));
        button("Stop air gestures",this::stop);
        text("Stops after one match, after 45 seconds, or when you leave this panel. No mic or camera.");
    }
    private void button(String label,Runnable action){Button b=new Button(getContext());b.setAllCaps(false);b.setText(label);b.setOnClickListener(v->action.run());addView(b,new LayoutParams(-1,-2));}
    private TextView text(String value){TextView t=new TextView(getContext());t.setText(value);t.setTextColor(0xffe4edff);t.setTextSize(14);addView(t,new LayoutParams(-1,-2));return t;}
    void stop(){session.stop();note.setText("Air gestures off.");}
    @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
}
