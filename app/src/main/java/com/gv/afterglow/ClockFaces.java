package com.gv.afterglow;

import android.graphics.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class ClockFaces {
    public static final String[] NAMES = {"Digital", "Analog", "Dial", "Roman", "Stacked", "Flip", "Dots", "Orbit", "12-hour"};
    private static Bitmap dotMask;
    private static String dotTime;
    private ClockFaces() {}
    public static boolean custom(String face) { return !face.equals("Digital") && !face.equals("12-hour"); }
    public static RectF bounds(String face, float x, float y, float size) {
        if(face.equals("Stacked")) return new RectF(x-size*.85f,y-size*1.2f,x+size*.85f,y+size*1.2f);
        if(face.equals("Flip") || face.equals("Dots")) return new RectF(x-size*1.65f,y-size*.65f,x+size*1.65f,y+size*.65f);
        return new RectF(x-size,y-size,x+size,y+size);
    }
    public static void draw(Canvas c, String face, float x, float y, float s, Paint p) {
        Calendar now=Calendar.getInstance();
        String time=new SimpleDateFormat("HH:mm",Locale.getDefault()).format(now.getTime());
        p.setTextAlign(Paint.Align.CENTER);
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
    private static void hand(Canvas c,float x,float y,float r,float degrees,Paint p){double a=Math.toRadians(degrees-90);c.drawLine(x,y,x+(float)Math.cos(a)*r,y+(float)Math.sin(a)*r,p);}
    private static void dot(Canvas c,float x,float y,float r,float degrees,float radius,Paint p){double a=Math.toRadians(degrees-90);c.drawCircle(x+(float)Math.cos(a)*r,y+(float)Math.sin(a)*r,radius,p);}
}
