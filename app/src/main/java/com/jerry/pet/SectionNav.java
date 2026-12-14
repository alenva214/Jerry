package com.jerry.pet;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

/** Shared navigation with full-width targets: Home and Chats remain first-class screens. */
final class SectionNav extends LinearLayout {
    SectionNav(Context context,boolean chats,Runnable openHome,Runnable openChats){
        super(context);
        setOrientation(HORIZONTAL);setGravity(Gravity.CENTER);
        setPadding(dp(14),dp(4),dp(14),dp(6));setBackgroundColor(0xff211f1d);
        tab("Home",!chats,openHome);tab("Chats",chats,openChats);
    }
    private void tab(String name,boolean selected,Runnable action){
        Button button=new Button(getContext(),null,android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);button.setText(name);button.setTextSize(15);
        button.setTextColor(selected?0xffffc98f:0xffbab1a7);button.setSelected(selected);
        button.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(v,info);info.setSelected(selected);
            }
        });
        GradientDrawable fill=new GradientDrawable();fill.setColor(selected?0xff3c2b21:Color.TRANSPARENT);fill.setCornerRadius(dp(18));
        GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);mask.setCornerRadius(dp(18));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffbc73),fill,mask));
        button.setPadding(dp(6),0,dp(6),0);button.setOnClickListener(v->{if(!selected)action.run();});
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(49),1);
        p.setMargins(dp(3),0,dp(3),0);addView(button,p);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
