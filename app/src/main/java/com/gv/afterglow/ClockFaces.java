package com.gv.afterglow;

import android.graphics.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class ClockFaces {
    public static final String[] NAMES = {"Digital", "Analog", "Dial", "Roman", "Stacked", "Flip", "Dots", "Orbit", "Tube", "Petal", "12-hour", "Bike · Cruiser", "Bike · Bullet", "Bike · Café racer", "Bike · City cycle", "Bike · Mountain bike", "Bike · Chopper", "Horizon · Sunrise", "Horizon · Sunset", "Horizon · Stars", "Horizon · Dusk", "Horizon · Dawn"};
    private static final int[][] PETAL_SEGMENTS = {
        {0,1,2,3,4,5}, {1,2}, {0,1,6,4,3}, {0,1,2,3,6}, {5,6,1,2},
        {0,5,6,2,3}, {0,5,6,4,3,2}, {0,1,2}, {0,1,2,3,4,5,6}, {0,1,2,3,5,6}
    };
    private static Bitmap dotMask;
    private static String dotTime;
    private ClockFaces() {}
    public static boolean custom(String face) { return !face.equals("Digital") && !face.equals("12-hour"); }
    public static int bikeAccent(int style) { return new int[]{0xffffa34d,0xffb4d68a,0xffef9b86,0xffffad91,0xffb7f56a,0xffc4a1ff}[style]; }
    public static int bikeStyle(String face) { for(int i=11;i<17;i++)if(NAMES[i].equals(face))return i-11;return -1; }
    public static RectF bounds(String face, float x, float y, float size) {
        if(HorizonClock.style(face)>=0)return new RectF(x-size,y-size*1.35f,x+size,y+size*1.35f);
        if(bikeStyle(face)>=0) return new RectF(x-size*2,y-size*1.4f,x+size*2,y+size*1.4f);
        if(face.equals("Tube")) return new RectF(x-size*1.28f,y-size*1.18f,x+size*1.28f,y+size*1.18f);
        if(face.equals("Petal")) return new RectF(x-size*2.05f,y-size*1.08f,x+size*2.05f,y+size*.82f);
        if(face.equals("Stacked")) return new RectF(x-size*.85f,y-size*1.2f,x+size*.85f,y+size*1.2f);
        if(face.equals("Flip") || face.equals("Dots")) return new RectF(x-size*1.65f,y-size*.65f,x+size*1.65f,y+size*.65f);
        return new RectF(x-size,y-size,x+size,y+size);
    }
    public static void draw(Canvas c, String face, float x, float y, float s, Paint p) {
        draw(c,face,x,y,s,p,1f);
    }
    public static void draw(Canvas c,String face,float x,float y,float s,Paint p,float dateScale){
        Calendar now=Calendar.getInstance();
        if(HorizonClock.style(face)>=0){HorizonClock.draw(c,x,y,s,p,HorizonClock.style(face),now);return;}
        int bike=bikeStyle(face);
        if(bike>=0) {
            RectF box=bounds(face,x,y,s);
            int save=c.saveLayerAlpha(box,p.getAlpha());
            c.translate(box.left,box.top);c.scale(s/100f,s/100f);
            com.gv.clock.BikeFaceRenderer.draw(c,new Paint(Paint.ANTI_ALIAS_FLAG),now,
                new com.gv.clock.BikeFaceRenderer.Settings(bike,Color.BLACK,0xffddd9d3,p.getColor()|0xff000000,true,false,dateScale));
            c.restoreToCount(save);return;
        }
        String time=new SimpleDateFormat("HH:mm",Locale.getDefault()).format(now.getTime());
        p.setTextAlign(Paint.Align.CENTER);
        if(face.equals("Tube")) { drawTube(c,x,y,s,p,now); return; }
        if(face.equals("Petal")) { drawPetal(c,x,y,s,p,now,dateScale); return; }
        if(face.equals("Stacked")) {
            p.setTextSize(s); c.drawText(time.substring(0,2),x,y-s*.15f,p); c.drawText(time.substring(3),x,y+s*.95f,p); return;
        }
        if(face.equals("Flip")) {
            for(int i=0;i<2;i++) {
                float cx=x+(i==0?-1:1)*s*.83f;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s*.025f);
                c.drawRoundRect(cx-s*.78f,y-s*.63f,cx+s*.78f,y+s*.63f,s*.1f,s*.1f,p); c.drawLine(cx-s*.78f,y,cx+s*.78f,y,p);
                p.setStyle(Paint.Style.FILL); p.setTextSize(s); c.drawText(i==0?time.substring(0,2):time.substring(3),cx,y+s*.35f,p);
            } return;
        }
        if(face.equals("Dots")) {
            if(!time.equals(dotTime)) {
                if(dotMask!=null) dotMask.recycle(); dotMask=Bitmap.createBitmap(100,32,Bitmap.Config.ALPHA_8);
                Paint mp=new Paint(Paint.ANTI_ALIAS_FLAG); mp.setColor(Color.WHITE);mp.setTypeface(Typeface.MONOSPACE);mp.setTextSize(30);mp.setTextAlign(Paint.Align.CENTER);
                new Canvas(dotMask).drawText(time,50,27,mp); dotTime=time;
            }
            float step=s*3.3f/100;
            for(int row=0;row<32;row+=3) for(int col=0;col<100;col+=3)
                if(Color.alpha(dotMask.getPixel(col,row))>60) c.drawCircle(x-s*1.65f+col*step,y-s*.53f+row*step,step*.95f,p);
            return;
        }
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(s*.025f);c.drawCircle(x,y,s*.96f,p);
        if(face.equals("Dial")||face.equals("Roman")) {
            for(int i=0;i<12;i++) {
                double a=Math.toRadians(i*30-90);
                if(face.equals("Roman")) {
                    p.setStyle(Paint.Style.FILL);p.setTextSize(s*.19f);
                    c.drawText(new String[]{"XII","I","II","III","IV","V","VI","VII","VIII","IX","X","XI"}[i],x+(float)Math.cos(a)*s*.76f,y+(float)Math.sin(a)*s*.76f+s*.065f,p);
                } else c.drawLine(x+(float)Math.cos(a)*s*.8f,y+(float)Math.sin(a)*s*.8f,x+(float)Math.cos(a)*s*.9f,y+(float)Math.sin(a)*s*.9f,p);
            }
        }
        if(face.equals("Orbit")) {
            p.setStyle(Paint.Style.STROKE);c.drawCircle(x,y,s*.65f,p);p.setStyle(Paint.Style.FILL);
            dot(c,x,y,s*.96f,now.get(Calendar.MINUTE)*6,s*.08f,p);dot(c,x,y,s*.65f,(now.get(Calendar.HOUR)+now.get(Calendar.MINUTE)/60f)*30,s*.12f,p);
            p.setTextSize(s*.25f);c.drawText(time,x,y+s*.09f,p);
        } else {
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(s*.045f);
            hand(c,x,y,s*.5f,(now.get(Calendar.HOUR)+now.get(Calendar.MINUTE)/60f)*30,p);hand(c,x,y,s*.72f,now.get(Calendar.MINUTE)*6,p);
            p.setStyle(Paint.Style.FILL);c.drawCircle(x,y, s*.055f,p);
        }
    }

    /** Reference face 1: one outlined and one solid hour digit, compact minutes, and a period badge. */
    private static void drawTube(Canvas c,float x,float y,float s,Paint p,Calendar now) {
        Paint original=new Paint(p);
        String hour=new SimpleDateFormat("hh",Locale.getDefault()).format(now.getTime());
        String minute=new SimpleDateFormat("mm",Locale.getDefault()).format(now.getTime());
        String period=new SimpleDateFormat("a",Locale.getDefault()).format(now.getTime()).toUpperCase(Locale.getDefault());
        p.setShader(original.getShader());p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);p.setTextScaleX(.70f);p.setTextSize(s*1.48f);
        float baseline=y+s*.55f;
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(2f,s*.115f));
        c.drawText(hour.substring(0,1),x-s*.66f,baseline,p);
        p.setStyle(Paint.Style.FILL);
        c.drawText(hour.substring(1),x+s*.06f,baseline,p);

        p.setTextScaleX(.82f);p.setTextSize(s*.46f);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1f,s*.045f));
        c.drawText(minute,x+s*.73f,y-s*.57f,p);

        int alpha=original.getAlpha();
        p.setStyle(Paint.Style.FILL);p.setAlpha(Math.max(20,Math.round(alpha*.22f)));
        c.drawRoundRect(x+s*.60f,y+s*.32f,x+s*1.19f,y+s*.83f,s*.16f,s*.16f,p);
        p.setAlpha(alpha);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextScaleX(1);p.setTextSize(s*.19f);
        c.drawText(period,x+s*.895f,y+s*.645f,p);
        p.set(original);
    }

    /** Reference face 2: date caption above four rounded, modular time digits. */
    private static void drawPetal(Canvas c,float x,float y,float s,Paint p,Calendar now,float dateScale) {
        Paint original=new Paint(p);
        p.setShader(original.getShader());p.setStyle(Paint.Style.FILL);p.setTextScaleX(1);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(s*.25f*dateScale);p.setTextAlign(Paint.Align.LEFT);
        c.drawText(new SimpleDateFormat("EEE, dd MMM",Locale.getDefault()).format(now.getTime()),x-s*1.82f,y-s*.79f,p);
        String digits=new SimpleDateFormat("HHmm",Locale.getDefault()).format(now.getTime());
        float start=x-s*1.58f,step=s*1.05f;
        for(int i=0;i<digits.length();i++)drawPetalDigit(c,start+i*step,y+s*.16f,s,Character.digit(digits.charAt(i),10),p);
        p.set(original);
    }

    private static void drawPetalDigit(Canvas c,float x,float y,float s,int digit,Paint p) {
        float left=x-s*.31f,right=x+s*.31f,top=y-s*.50f,middle=y,bottom=y+s*.50f;
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(s*.29f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        for(int segment:PETAL_SEGMENTS[Math.max(0,Math.min(9,digit))]) {
            switch(segment) {
                case 0:c.drawLine(left+s*.08f,top,right-s*.08f,top,p);break;
                case 1:c.drawLine(right,top+s*.08f,right,middle-s*.08f,p);break;
                case 2:c.drawLine(right,middle+s*.08f,right,bottom-s*.08f,p);break;
                case 3:c.drawLine(left+s*.08f,bottom,right-s*.08f,bottom,p);break;
                case 4:c.drawLine(left,middle+s*.08f,left,bottom-s*.08f,p);break;
                case 5:c.drawLine(left,top+s*.08f,left,middle-s*.08f,p);break;
                case 6:c.drawLine(left+s*.08f,middle,right-s*.08f,middle,p);break;
            }
        }
    }
    private static void hand(Canvas c,float x,float y,float r,float degrees,Paint p){double a=Math.toRadians(degrees-90);c.drawLine(x,y,x+(float)Math.cos(a)*r,y+(float)Math.sin(a)*r,p);}
    private static void dot(Canvas c,float x,float y,float r,float degrees,float radius,Paint p){double a=Math.toRadians(degrees-90);c.drawCircle(x+(float)Math.cos(a)*r,y+(float)Math.sin(a)*r,radius,p);}
}
