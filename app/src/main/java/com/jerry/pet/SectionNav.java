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
    private final ChatPalette palette;
    SectionNav(Context context,int section,Runnable openHome,Runnable openChat,Runnable openDashboard){
        super(context);palette=ChatPalette.of(context);
        setOrientation(HORIZONTAL);setGravity(Gravity.CENTER);
        setPadding(dp(11),dp(6),dp(11),dp(8));setBackgroundColor(palette.canvas);
        tab(HOME,"⌂  Home","Home",openHome);
        tab(CHAT,"□  Chat","Chat",openChat);
        tab(DASHBOARD,"▥  Dashboard","Dashboard",openDashboard);
        select(section);
    }
    void select(int section){
        for(int i=0;i<tabs.length;i++){
            Button b=tabs[i];boolean selected=i==section;
            b.setTextColor(selected?palette.accent:palette.muted);b.setSelected(selected);
            GradientDrawable fill=new GradientDrawable();fill.setColor(selected?palette.raised:Color.TRANSPARENT);fill.setCornerRadius(dp(12));
            if(selected)fill.setStroke(dp(1),palette.border);
            GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);mask.setCornerRadius(dp(12));
            b.setBackground(new RippleDrawable(ColorStateList.valueOf((palette.accent&0x00ffffff)|0x33000000),fill,mask));
        }
    }
    private void tab(int index,String text,String name,Runnable action){
        Button button=new Button(getContext(),null,android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);button.setText(text);button.setTextSize(14);button.setContentDescription(name);
        button.setMaxLines(2);button.setIncludeFontPadding(true);
        button.setMinHeight(dp(48));button.setPadding(dp(3),dp(4),dp(3),dp(4));button.setMinWidth(0);button.setMinimumWidth(0);
        button.setOnClickListener(v->{if(!button.isSelected())action.run();});
        tabs[index]=button;
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(dp(3),0,dp(3),0);addView(button,p);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
