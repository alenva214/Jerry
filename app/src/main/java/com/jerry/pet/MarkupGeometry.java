package com.jerry.pet;

/** Center-fit mapping used by both the touch preview and full-size export. */
final class MarkupGeometry {
    final float x,y,width,height;
    private MarkupGeometry(float x,float y,float width,float height){
        this.x=x;this.y=y;this.width=width;this.height=height;
    }
    static MarkupGeometry fit(int w,int h,int imageW,int imageH){
        if(w<=0||h<=0||imageW<=0||imageH<=0)return null;
        float k=Math.min(w/(float)imageW,h/(float)imageH);
        float iw=imageW*k,ih=imageH*k;
        return new MarkupGeometry((w-iw)/2,(h-ih)/2,iw,ih);
    }
    boolean contains(float px,float py){return px>=x&&px<=x+width&&py>=y&&py<=y+height;}
    float nx(float px){return Math.max(0,Math.min(1,(px-x)/width));}
    float ny(float py){return Math.max(0,Math.min(1,(py-y)/height));}
}
