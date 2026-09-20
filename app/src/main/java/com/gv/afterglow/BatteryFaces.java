package com.gv.afterglow;

import android.graphics.*;

final class BatteryFaces {
 static final String[] NAMES={"Percentage","Halo ring","Segmented gauge","Liquid capsule","Orbital charge"};
 static int style(String name){for(int i=0;i<NAMES.length;i++)if(NAMES[i].equals(name))return i;return 0;}
 static RectF bounds(float x,float y,float size){return new RectF(x-size,y-size,x+size,y+size);}
 static void draw(Canvas c,float x,float y,float size,Paint original,int style,int raw){
  int save=c.saveLayerAlpha(bounds(x,y,size),original.getAlpha());c.translate(x-size,y-size);c.scale(size/100,size/100);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int color=original.getColor()|0xff000000;int level=Math.max(0,Math.min(100,raw));
  p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(9);p.setColor(color);p.setAlpha(45);
  if(style==1){c.drawCircle(100,100,78,p);p.setAlpha(255);c.drawArc(22,22,178,178,-90,level*3.6f,false,p);}
  if(style==2){
   for(int i=0;i<20;i++){float start=135+i*13.5f;p.setAlpha(45);c.drawArc(22,22,178,178,start,9,false,p);float fraction=Math.max(0,Math.min(1,level/5f-i));if(fraction>0){p.setAlpha(255);c.drawArc(22,22,178,178,start,9*fraction,false,p);}}
  }
  if(style==3){
   p.setAlpha(255);p.setStrokeWidth(3);c.drawRoundRect(43,20,157,180,28,28,p);c.drawRoundRect(81,10,119,19,4,4,p);
   Path clip=new Path();clip.addRoundRect(new RectF(49,26,151,174),22,22,Path.Direction.CW);c.save();c.clipPath(clip);p.setStyle(Paint.Style.FILL);p.setAlpha(65);c.drawRect(49,26,151,174,p);p.setAlpha(200);
   float top=174-148*level/100f;c.drawRect(49,top,151,174,p);c.restore();
  }
  if(style==4){
   p.setStrokeWidth(2);c.drawOval(12,50,188,150,p);c.save();c.rotate(-48,100,100);c.drawOval(12,50,188,150,p);c.restore();
   p.setStrokeWidth(7);p.setAlpha(45);c.drawCircle(100,100,66,p);p.setAlpha(255);c.drawArc(34,34,166,166,-90,level*3.6f,false,p);
   double angle=Math.toRadians(level*3.6-90);p.setStyle(Paint.Style.FILL);c.drawCircle(100+(float)Math.cos(angle)*66,100+(float)Math.sin(angle)*66,8,p);
  }
  p.setStyle(Paint.Style.FILL);p.setAlpha(255);p.setColor(color);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(32);p.setTextAlign(Paint.Align.CENTER);
  if(style==3){p.setColor(Color.BLACK);p.setAlpha(160);c.drawRoundRect(55,77,145,119,10,10,p);p.setAlpha(255);p.setColor(color);}
  c.drawText(raw<0?"—":level+"%",100,110,p);p.setTextSize(10);c.drawText("BATTERY",100,style==2?169:style==3?194:139,p);c.restoreToCount(save);
 }
}
