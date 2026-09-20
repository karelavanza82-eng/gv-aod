package com.gv.clockwidgets;
import android.graphics.*;import java.util.*;import java.text.*;
public final class Faces {
 static String fmt(Calendar n,String f){return new SimpleDateFormat(f,Locale.US).format(n.getTime());}
 public static Bitmap render(Theme t,Calendar n,int w,int h){
 Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(w/400f,h/280f);Paint p=new Paint(3);
 if(!t.transparent){p.setColor(t.bg);c.drawRoundRect(0,0,400,280,38,38,p);}
 String hh=fmt(n,t.hour24?"HH":"hh"),mm=fmt(n,"mm"),time=hh+":"+mm;
 switch(t.face){
 case 9:case 10:case 11:case 12:case 13:case 14:
 MotorcycleFace.draw(c,p,n,t);break;
 case 0:
 tube(c,p,hh,24,30,208,216,t.fg,14);tube(c,p,mm,251,30,123,112,t.accent,7);
 p.setColor(mix(t.bg,t.fg,.2f));c.drawRoundRect(263,177,366,245,23,23,p);text(c,p,fmt(n,t.hour24?"EEE":"a").toUpperCase(Locale.US),314,223,29,t.fg,"sans-serif-condensed");break;
 case 1:
 if(t.date)text(c,p,fmt(n,"EEE, dd MMM"),200,57,24,t.fg,"sans-serif");
 String all=hh+mm;for(int i=0;i<4;i++)petal(c,p,all.charAt(i)-'0',12+i*96,85,88,154,t.fg,t.accent);break;
 case 2:
 p.setColor(t.accent);c.drawOval(40,5,360,275,p);c.save();c.rotate(-25,200,140);p.setColor(t.fg);c.drawRoundRect(30,92,370,188,48,48,p);text(c,p,time,200,163,58,t.bg,"sans-serif-light");if(t.date)text(c,p,fmt(n,"EEEE"),200,75,20,t.fg,"sans-serif");text(c,p,fmt(n,"a")+"  •  "+fmt(n,"dd MMM"),200,218,17,t.fg,"sans-serif");c.restore();break;
 case 3:
 for(int i=0;i<4;i++)floral(c,p,(hh+mm).charAt(i)-'0',19+i*96,75,74,132,t.fg);
 if(t.date)text(c,p,fmt(n,"EEE, dd MMM"),200,247,20,t.fg,"serif");break;
 case 4:
 p.setColor(t.fg);c.drawCircle(200,140,122,p);p.setColor(t.accent);c.drawCircle(200,140,86,p);p.setColor(t.bg);double a=Math.toRadians(n.get(Calendar.MINUTE)*6-90);c.drawCircle(200+(float)Math.cos(a)*104,140+(float)Math.sin(a)*104,13,p);text(c,p,time,200,156,47,t.fg,"sans-serif-light");if(t.date)text(c,p,fmt(n,"EEE dd"),200,192,17,t.fg,"sans-serif");break;
 case 5:case 6:
 dial(c,p,n,t,t.face==6);break;
 case 7:
 text(c,p,hh,200,132,130,t.fg,"sans-serif-black");text(c,p,mm,200,245,130,t.accent,"sans-serif-black");break;
 default:
 text(c,p,hh,200,116,75,t.fg,"sans-serif-thin");text(c,p,mm,200,195,75,t.fg,"sans-serif-thin");if(t.date)text(c,p,fmt(n,"EEE, dd MMM"),200,240,19,t.accent,"sans-serif");
 }
 return b;
 }
 static int mix(int a,int b,float f){return Color.rgb((int)(Color.red(a)*(1-f)+Color.red(b)*f),(int)(Color.green(a)*(1-f)+Color.green(b)*f),(int)(Color.blue(a)*(1-f)+Color.blue(b)*f));}
 static void text(Canvas c,Paint p,String s,float x,float y,float size,int col,String font){p.setStyle(Paint.Style.FILL);p.setColor(col);p.setTypeface(Typeface.create(font,Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y,p);}
 static final String[] TUBE={
 "M25,0 C5,0 0,10 0,25 L0,75 C0,95 5,100 25,100 C45,100 50,95 50,75 L50,25 C50,5 45,0 25,0",
 "M8,18 L25,0 L25,100","M0,20 C0,-6 50,-6 50,20 C50,43 0,57 0,80 L0,100 L50,100",
 "M0,5 L28,0 C58,0 56,44 25,48 C58,48 58,100 28,100 L0,95",
 "M0,0 L0,50 L50,50 M40,0 L40,100",
 "M50,0 L0,0 L0,47 L27,47 C62,47 60,100 25,100 L0,96",
 "M48,3 C0,-10 0,28 0,65 C0,112 50,110 50,76 C50,44 0,44 0,69",
 "M0,0 L50,0 L15,100",
 "M25,48 C-10,48 -8,0 25,0 C58,0 60,48 25,48 C-10,48 -10,100 25,100 C60,100 60,48 25,48",
 "M50,35 C50,-12 0,-10 0,24 C0,56 50,56 50,31 M50,35 C50,72 50,110 2,97"};
 static Path digit(int n){return androidx.core.graphics.PathParser.createPathFromPathData(TUBE[n]);}
 static void tube(Canvas c,Paint p,String s,float x,float y,float w,float h,int col,float stroke){
 p.setColor(col);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
 for(int i=0;i<s.length();i++){c.save();c.translate(x+i*w/2+stroke,y+stroke);c.scale((w/2-stroke*2)/50,(h-stroke*2)/100);p.setStrokeWidth(stroke/((w/2-stroke*2)/50));c.drawPath(digit(s.charAt(i)-'0'),p);c.restore();}p.setStyle(Paint.Style.FILL);
 }
 static void petal(Canvas c,Paint p,int n,float x,float y,float w,float h,int fg,int accent){
 c.save();c.translate(x,y);c.scale(w/100,h/160);p.setColor(fg);p.setStyle(Paint.Style.FILL);
 if(n==0||n==8){c.drawOval(0,0,100,160,p);p.setColor(accent);Path cut=new Path();cut.moveTo(0,0);cut.lineTo(52,0);cut.lineTo(52,80);cut.lineTo(0,80);cut.close();c.drawPath(cut,p);p.setColor(fg);Path z=new Path();z.moveTo(50,25);z.lineTo(85,65);z.lineTo(50,105);z.lineTo(15,65);z.close();c.drawPath(z,p);if(n==8){p.setColor(accent);c.drawCircle(50,120,12,p);}}
 else if(n==3){c.drawArc(0,0,100,84,180,270,true,p);c.drawArc(0,76,100,160,270,270,true,p);p.setColor(accent);c.drawArc(0,0,100,84,180,90,true,p);}
 else if(n==2||n==5){boolean flip=n==5;if(flip){c.translate(100,0);c.scale(-1,1);}c.drawArc(0,0,100,95,180,270,true,p);p.setColor(accent);c.drawArc(0,0,100,95,180,95,true,p);p.setColor(fg);Path k=new Path();k.moveTo(52,60);k.lineTo(95,95);k.lineTo(43,145);k.lineTo(0,110);k.close();c.drawPath(k,p);c.drawRect(0,124,100,160,p);}
 else if(n==1){c.drawRoundRect(37,0,90,160,26,26,p);p.setColor(accent);c.drawArc(0,0,100,90,180,180,true,p);}
 else {p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(29);p.setStrokeCap(Paint.Cap.ROUND);c.save();c.translate(18,16);c.scale(1.25f,1.28f);c.drawPath(digit(n),p);c.restore();p.setStyle(Paint.Style.FILL);}
 c.restore();
 }
 static void floral(Canvas c,Paint p,int n,float x,float y,float w,float h,int color){
 c.save();c.translate(x,y);c.scale(w/70,h/120);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(15);p.setStrokeCap(Paint.Cap.ROUND);c.save();c.translate(10,10);c.drawPath(digit(n),p);c.restore();p.setStyle(Paint.Style.FILL);
 for(int i=0;i<3;i++){c.save();c.rotate(-30+i*55,35,60);c.drawOval(32,12,47,58,p);c.restore();}c.restore();
 }
 static void dial(Canvas c,Paint p,Calendar n,Theme t,boolean flower){
 p.setColor(t.fg);if(flower){for(int i=0;i<12;i++){double a=i*Math.PI/6;c.drawCircle(200+(float)Math.cos(a)*93,140+(float)Math.sin(a)*93,29,p);}}else c.drawCircle(200,140,124,p);
 p.setColor(flower?t.bg:t.bg);c.drawCircle(200,140,flower?96:115,p);
 for(int i=0;i<12;i++){double a=i*Math.PI/6;float x=200+(float)Math.sin(a)*96,y=140-(float)Math.cos(a)*96;if(flower){p.setColor(t.fg);c.drawCircle(x,y,3,p);}else text(c,p,String.valueOf(i==0?12:i),x,y+5,13,t.fg,"sans-serif");}
 c.save();c.rotate((n.get(Calendar.HOUR)+n.get(Calendar.MINUTE)/60f)*30,200,140);p.setColor(t.accent);Path hand=new Path();hand.moveTo(189,151);hand.lineTo(200,67);hand.lineTo(211,151);hand.close();c.drawPath(hand,p);c.restore();
 c.save();c.rotate(n.get(Calendar.MINUTE)*6,200,140);p.setColor(t.fg);p.setStrokeWidth(5);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(200,150,200,51,p);c.restore();p.setColor(t.accent);c.drawCircle(200,140,7,p);
 }
}
