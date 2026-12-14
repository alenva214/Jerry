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

/** Shared top navigation: only the active tab is highlighted. */
final class SectionNav extends LinearLayout {
    static final int HOME=0, CHAT=1, DASHBOARD=2;
    private final Button[] tabs=new Button[3];
    SectionNav(Context context,int section,Runnable openHome,Runnable openChat,Runnable openDashboard){
        super(context);
        setOrientation(HORIZONTAL);setGravity(Gravity.CENTER);
        setPadding(dp(11),dp(6),dp(11),dp(8));setBackgroundColor(0xff0c1020);
        tab(HOME,"⌂  Home","Home",openHome);
        tab(CHAT,"□  Chat","Chat",openChat);
        tab(DASHBOARD,"▥  Dashboard","Dashboard",openDashboard);
        select(section);
    }
    void select(int section){
        for(int i=0;i<tabs.length;i++){
            Button b=tabs[i];boolean selected=i==section;
            b.setTextColor(selected?0xffa6f4ff:0xffaeb8db);b.setSelected(selected);
            GradientDrawable fill=new GradientDrawable();fill.setColor(selected?0xff242747:Color.TRANSPARENT);fill.setCornerRadius(dp(12));
            if(selected)fill.setStroke(dp(1),0xff545e91);
            GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);mask.setCornerRadius(dp(12));
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffbc73),fill,mask));
        }
    }
    private void tab(int index,String text,String name,Runnable action){
        Button button=new Button(getContext(),null,android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);button.setText(text);button.setTextSize(14);button.setContentDescription(name);
        button.setSingleLine(true);button.setIncludeFontPadding(false);
        button.setPadding(dp(3),0,dp(3),0);button.setMinWidth(0);button.setMinimumWidth(0);
        button.setOnClickListener(v->{if(!button.isSelected())action.run();});
        tabs[index]=button;
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(49),1);
        p.setMargins(dp(3),0,dp(3),0);addView(button,p);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
