package com.gv.clock;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.Calendar;
import java.util.Locale;

/** Illustrated bikes behind two high-contrast clock wheels. Rear = hours, front = minutes. */
public final class BikeFaceRenderer {
 public static final class Settings {
  public final int style,bg,fg,accent;public final boolean date,hour24; public final float dateScale;
  public Settings(int style,int bg,int fg,int accent,boolean date,boolean hour24) {
   this(style,bg,fg,accent,date,hour24,1f);
  }
  public Settings(int style,int bg,int fg,int accent,boolean date,boolean hour24,float dateScale) {
   this.dateScale=dateScale;this.style=Math.max(0,Math.min(5,style));this.bg=bg;this.fg=fg;this.accent=accent;this.date=date;this.hour24=hour24;
  }
 }
 static int mix(int a,int b,float f){return Color.rgb((int)(Color.red(a)*(1-f)+Color.red(b)*f),(int)(Color.green(a)*(1-f)+Color.green(b)*f),(int)(Color.blue(a)*(1-f)+Color.blue(b)*f));}
 static String fmt(Calendar n,String format){return new java.text.SimpleDateFormat(format,Locale.US).format(n.getTime());}
 static void text(Canvas c,Paint p,String text,float x,float y,float size,int color,String font){p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTypeface(android.graphics.Typeface.create(font,android.graphics.Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(text,x,y,p);}
 public static final float REAR_X=88, FRONT_X=312, WHEEL_Y=179;
 static final String[] TITLES={"V-TWIN / CRUISER","HERITAGE / BULLET","CAFÉ / RACER","SUNDAY / CITY CYCLE","TRAIL / MOUNTAIN BIKE","LONGHAUL / CHOPPER"};
 public static int hourSpoke(Calendar time) { return time.get(Calendar.HOUR_OF_DAY)%12; }
 public static int minuteSpoke(Calendar time) { return time.get(Calendar.MINUTE)/5; }
 public static int minuteBead(Calendar time) { return time.get(Calendar.MINUTE)%5; }
 public static int markerColor(Settings t) {
  return Color.red(t.accent)*299+Color.green(t.accent)*587+Color.blue(t.accent)*114>155000?0xff10171d:Color.WHITE;
 }
 public static void draw(Canvas c,Paint p,Calendar time,Settings t) {
  int style=t.style;
  int steel=mix(t.bg,t.fg,.52f), shadow=mix(t.bg,t.fg,.17f), body=mix(t.bg,t.accent,.48f);
  text(c,p,TITLES[style],200,23,13,t.fg,"sans-serif-medium");
  text(c,p,t.date?fmt(time,"EEE, dd MMM").toUpperCase(Locale.US):"HOURS  /  MINUTES",200,40,9*t.dateScale,steel,"sans-serif");
  // Structure joins the actual axles. Dial plates mask crossing frame tubes for uninterrupted time reading.
  if(style==3 || style==4) bicycle(c,p,style,steel,shadow,body,t);
  else motorcycle(c,p,style,steel,shadow,body,t);
  wheel(c,p,t,REAR_X,hourSpoke(time),0,false,fmt(time,t.hour24?"HH":"hh"));
  wheel(c,p,t,FRONT_X,minuteSpoke(time),minuteBead(time),true,fmt(time,"mm"));
  text(c,p,"HOURS",REAR_X,267,10,t.fg,"sans-serif-medium");
  text(c,p,"MINUTES",FRONT_X,267,10,t.fg,"sans-serif-medium");
  text(c,p,t.hour24?"24H":fmt(time,"a"),200,228,10,steel,"sans-serif-medium");
  // The offset sits between the wheels and mirrors the five slots on the minute spoke.
  for(int j=0;j<5;j++) {
   p.setColor(j==minuteBead(time)?t.accent:shadow);p.setStyle(Paint.Style.FILL);
   c.drawRoundRect(181+j*8,238,186+j*8,244,2,2,p);
  }
  text(c,p,"+"+minuteBead(time)+" MIN",200,259,9,t.fg,"sans-serif-medium");
 }

 static void motorcycle(Canvas c,Paint p,int style,int steel,int shadow,int body,Settings t) {
  // Swept steel chassis, swingarm, and fork; each silhouette has its own tank, seat and engine.
  line(c,p,shadow,9,88,179,145,114,187,179,249,179,271,103,312,179);
  line(c,p,steel,3,88,179,145,114,187,179,249,179,271,103);
  line(c,p,steel,6,271,100,312,179);
  line(c,p,shadow,3,280,98,320,179);
  if(style==0) {
   // Low leather saddle, teardrop tank, two finned cylinders, stacked exhausts.
   shape(c,p,steel,"M93,99 Q103,84 125,92 L150,102 L180,101 L177,112 L109,111 Z");
   shape(c,p,shadow,"M97,97 Q112,91 132,102 L174,105 L174,109 L110,108 Z");
   shape(c,p,body,"M174,105 Q193,72 234,74 Q257,78 258,99 Q245,119 179,119 Z");
   shape(c,p,steel,"M182,103 Q204,79 238,79 Q217,83 196,99 Z");
   cylinder(c,p,194,140,-24,steel,shadow);cylinder(c,p,229,140,24,steel,shadow);
   oval(c,p,steel,196,151,232,179);oval(c,p,shadow,204,155,228,175);
   line(c,p,steel,5,234,150,242,175,184,185,136,178);
   line(c,p,shadow,3,233,157,237,170,184,180,142,173);
   line(c,p,steel,4,270,99,253,56,233,54,215,62);
   line(c,p,shadow,6,213,62,233,55);
   line(c,p,steel,2,248,57,252,45);oval(c,p,body,247,38,262,49);
  } else if(style==1) {
   // Upright roadster with bench seat, oval badge and single-cylinder engine.
   shape(c,p,steel,"M99,92 Q125,84 150,93 L178,93 L175,105 L104,104 Z");
   shape(c,p,body,"M177,97 Q185,70 214,69 Q243,68 256,97 Q234,113 186,109 Z");
   oval(c,p,steel,204,84,232,99);oval(c,p,shadow,210,88,226,95);
   cylinder(c,p,210,136,0,steel,shadow);
   oval(c,p,steel,185,152,233,180);oval(c,p,shadow,190,158,211,175);
   line(c,p,steel,5,229,131,247,152,241,178,154,185);
   line(c,p,steel,4,270,99,259,64,245,57,230,58);
   line(c,p,shadow,6,229,58,244,57);
   line(c,p,steel,2,252,62,245,44);oval(c,p,steel,235,38,250,45);
   // Rear suspension and full fender shoulders.
   line(c,p,steel,6,138,110,120,143);
   for(int y=116;y<138;y+=5)line(c,p,shadow,2,129,y,141,y-3);
  } else if(style==2) {
   // Tail cowl and long horizontal tank, clip-on bars and tucked parallel twin.
   shape(c,p,body,"M89,103 Q92,78 119,83 Q134,88 144,100 Z");
   line(c,p,steel,6,131,103,180,103);
   shape(c,p,body,"M174,99 Q184,74 220,77 L250,85 L256,106 L181,112 Z");
   shape(c,p,steel,"M184,88 Q209,78 237,88 L239,91 L185,94 Z");
   cylinder(c,p,205,141,12,steel,shadow);cylinder(c,p,225,143,12,steel,shadow);
   oval(c,p,steel,198,156,236,177);
   line(c,p,steel,5,232,148,252,162,244,181,168,184);
   line(c,p,steel,3,268,96,257,73,277,77,280,86);
   shape(c,p,body,"M272,78 Q288,60 300,85 L286,98 Z");
  } else {
   // High ape-hanger bars, a scalloped low seat, sissy bar and stretched tank.
   line(c,p,steel,4,103,105,100,70,109,67,120,105);
   shape(c,p,steel,"M105,106 Q127,95 143,110 Q154,119 180,110 L178,122 L124,120 Z");
   shape(c,p,body,"M181,113 Q204,85 249,86 Q258,94 245,107 L199,122 Z");
   shape(c,p,steel,"M198,105 L243,92 L227,102 Z");
   cylinder(c,p,195,146,-28,steel,shadow);cylinder(c,p,229,143,28,steel,shadow);
   oval(c,p,steel,195,158,232,182);
   line(c,p,steel,5,231,148,247,183,165,192);
   line(c,p,steel,4,270,101,252,53,240,49,224,55);
   line(c,p,shadow,6,224,55,237,50);
   line(c,p,steel,3,279,100,268,51,280,48,291,54);
  }
  oval(c,p,steel,273,88,289,109);oval(c,p,body,282,90,292,106);
  // Subdued fenders hug the wheels, outside the time-bearing dial surface.
  arc(c,p,steel,4,88,179,78,211,73);arc(c,p,body,5,312,179,78,224,90);
 }

 static void bicycle(Canvas c,Paint p,int style,int steel,int shadow,int body,Settings t) {
  if(style==3) {
   // Dutch step-through frame, full chain guard, swept bars, saddle and cream fenders.
   line(c,p,body,7,88,179,157,91,185,180,270,87,312,179);
   path(c,p,body,7,"M155,102 Q185,163 197,163 Q221,139 266,90");
   shape(c,p,body,"M88,170 L184,165 Q202,174 191,187 L88,187 Z");
   line(c,p,steel,4,154,93,148,72);
   shape(c,p,steel,"M133,66 Q158,60 174,67 Q177,76 141,76 Z");
   line(c,p,steel,4,270,87,258,54,279,53,284,59,272,70);
   line(c,p,shadow,5,257,54,270,54);
   arc(c,p,steel,5,88,179,79,188,153);arc(c,p,steel,5,312,179,79,201,132);
   oval(c,p,steel,175,173,190,188);line(c,p,steel,3,183,181,199,186,209,186);
  } else {
   // Angular hardtail, double diamond, suspension stanchions, knobby tires and flat bars.
   line(c,p,body,6,88,179,153,99,186,179,88,179);
   line(c,p,body,6,153,99,266,77,186,179);
   line(c,p,steel,2,160,103,252,84);
   line(c,p,steel,5,266,77,312,179);
   line(c,p,body,8,283,118,308,174);
   line(c,p,steel,2,292,123,316,174);
   line(c,p,steel,4,153,99,143,65);
   shape(c,p,steel,"M128,62 Q149,60 167,65 L165,72 L135,70 Z");
   line(c,p,steel,4,266,77,258,57,274,53,290,57);
   line(c,p,shadow,6,277,54,290,57);
   oval(c,p,steel,171,163,201,194);oval(c,p,shadow,177,169,195,188);
   line(c,p,steel,3,185,178,204,197,215,197);
   // Knobs are outside the smooth dial rim, so they cannot be mistaken for time spokes.
   for(int i=0;i<24;i++)for(float x:new float[]{REAR_X,FRONT_X}) {
    double a=i*Math.PI/12;p.setColor(shadow);p.setStyle(Paint.Style.FILL);
    c.drawCircle(x+(float)Math.cos(a)*76,WHEEL_Y+(float)Math.sin(a)*76,2,p);
   }
  }
 }

 static void wheel(Canvas c,Paint p,Settings t,float x,int active,int bead,boolean minutes,String number) {
  float y=WHEEL_Y;
  int quiet=mix(t.bg,t.fg,.20f), rim=mix(t.bg,t.fg,.34f);
  p.setStyle(Paint.Style.FILL);p.setColor(t.bg);c.drawCircle(x,y,73,p);
  arc(c,p,rim,3,x,y,72,0,360);arc(c,p,quiet,1,x,y,68,0,360);
  // Exactly twelve radial spokes. All inactive spokes remain below body brightness.
  for(int i=0;i<12;i++) {
   double a=Math.toRadians(i*30-90);float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
   line(c,p,quiet,1.3f,x+dx*25,y+dy*25,x+dx*54,y+dy*54);
   if(i%3==0)text(c,p,minutes?String.format(Locale.US,"%02d",i*5):String.valueOf(i==0?12:i),x+dx*61,y+dy*61+3,9,rim,"sans-serif-medium");
  }
  float angle=active*30-90;
  // Bright rim beacon and a broad luminous pointer provide an immediate reading at widget size.
  arc(c,p,mix(t.bg,t.accent,.3f),9,x,y,72,angle-10,20);
  arc(c,p,t.accent,4,x,y,72,angle-9,18);
  c.save();c.translate(x,y);c.rotate(active*30);
  path(c,p,mix(t.bg,t.accent,.25f),17,"M0,-25 L0,-53");
  if(minutes) {
   p.setStyle(Paint.Style.FILL);p.setColor(t.accent);c.drawRoundRect(-6,-57,6,-23,5,5,p);
   // Five high-contrast slots, innermost +0 through outermost +4. Filled slot is exact minute.
   for(int j=0;j<5;j++) {
    float r=27+j*6.5f;p.setColor(j==bead?markerColor(t):mix(t.bg,t.accent,.65f));
    c.drawRoundRect(-4,-r-2,4,-r+2,1,1,p);
   }
  } else {
   shape(c,p,t.accent,"M-5,-24 L-5,-47 L0,-58 L5,-47 L5,-24 Z");
  }
  c.restore();
  text(c,p,number,x,y+7,23,t.accent,"sans-serif-medium");
 }
 static void cylinder(Canvas c,Paint p,float x,float y,float angle,int steel,int shadow) {
  c.save();c.rotate(angle,x,y);p.setColor(steel);p.setStyle(Paint.Style.FILL);c.drawRoundRect(x-10,y-17,x+10,y+11,2,2,p);
  for(int j=-12;j<10;j+=5)line(c,p,shadow,2,x-10,y+j,x+10,y+j);c.restore();
 }
 static void oval(Canvas c,Paint p,int color,float l,float t,float r,float b) {p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawOval(l,t,r,b,p);}
 static void arc(Canvas c,Paint p,int color,float width,float x,float y,float r,float start,float sweep) {
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(color);c.drawArc(x-r,y-r,x+r,y+r,start,sweep,false,p);p.setStyle(Paint.Style.FILL);
 }
 static void path(Canvas c,Paint p,int color,float width,String data) {
  p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  c.drawPath(androidx.core.graphics.PathParser.createPathFromPathData(data),p);p.setStyle(Paint.Style.FILL);
 }
 static void line(Canvas c,Paint p,int color,float width,float... points) {
  p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  Path path=new Path();path.moveTo(points[0],points[1]);for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
 }
 static void shape(Canvas c,Paint p,int color,String data) {p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(androidx.core.graphics.PathParser.createPathFromPathData(data),p);}
}
