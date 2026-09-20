package com.gv.afterglow;

import android.content.Context;
import android.graphics.*;
import java.util.Calendar;
import java.util.Locale;

/** Photo texture clipped to chunky digits; progress is measured in vertical height. */
final class HorizonClock {
 static final String[] NAMES={"Horizon · Sunrise","Horizon · Sunset","Horizon · Stars","Horizon · Dusk","Horizon · Dawn"};
 private static Bitmap atlas;
 static synchronized void load(Context context){if(atlas!=null)return;try(java.io.InputStream in=context.getAssets().open("horizon-skies.png")){atlas=BitmapFactory.decodeStream(in);}catch(java.io.IOException ignored){}}
 static int style(String face){for(int i=0;i<NAMES.length;i++)if(NAMES[i].equals(face))return i;return -1;}
 static float minuteFill(int minute){return .01f+.99f*Math.max(0,Math.min(59,minute))/59f;}
 static float hourFill(int hour){return .01f+.99f*Math.max(0,Math.min(23,hour))/23f;}
 static void draw(Canvas c,float x,float y,float size,Paint original,int style,Calendar now){
  RectF box=new RectF(x-size,y-size*1.35f,x+size,y+size*1.35f);
  int save=c.saveLayerAlpha(box,original.getAlpha());c.translate(box.left,box.top);c.scale(size/200,size/200);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(0xff202126);c.drawRoundRect(0,0,400,540,24,24,p);
  row(c,p,String.format(Locale.US,"%02d",now.get(Calendar.HOUR_OF_DAY)),new RectF(12,12,388,260),style,hourFill(now.get(Calendar.HOUR_OF_DAY)));
  row(c,p,String.format(Locale.US,"%02d",now.get(Calendar.MINUTE)),new RectF(12,270,388,518),style,minuteFill(now.get(Calendar.MINUTE)));
  p.setColor(original.getColor()|0xff000000);p.setTextSize(9);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));c.drawText(NAMES[style].substring(10).toUpperCase(Locale.US),200,532,p);
  p.setColor(original.getColor()|0xff000000);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawRoundRect(2,2,398,538,22,22,p);
  c.restoreToCount(save);
 }
 static void row(Canvas c,Paint p,String digits,RectF box,int style,float fill){
  Path mask=new Path();p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));p.setTextSize(200);
  for(int i=0;i<2;i++){
   Path digit=new Path();p.getTextPath(digits,i,i+1,0,0,digit);RectF bounds=new RectF();digit.computeBounds(bounds,true);
   RectF target=new RectF(box.left+i*(box.width()+8)/2,box.top,box.left+i*(box.width()+8)/2+(box.width()-8)/2,box.bottom);
   Matrix m=new Matrix();m.setRectToRect(bounds,target,Matrix.ScaleToFit.FILL);digit.transform(m);mask.addPath(digit);
  }
  c.save();c.clipPath(mask);p.setColor(0xff383a3f);p.setStyle(Paint.Style.FILL);c.drawRect(box,p);
  c.clipRect(box.left,box.bottom-box.height()*fill,box.right,box.bottom);
  p.setFilterBitmap(true);
  if(atlas!=null){int left=Math.round(atlas.getWidth()*style/5f),right=Math.round(atlas.getWidth()*(style+1)/5f);RectF destination=new RectF(12,12,388,518);int cropHeight=Math.min(atlas.getHeight(),Math.round((right-left)*destination.height()/destination.width()));int top=Math.min(atlas.getHeight()-cropHeight,Math.round(atlas.getHeight()*.32f));c.drawBitmap(atlas,new Rect(left,top,right,top+cropHeight),destination,p);}
  else{int[] colors={0xffffcd78,0xffff8d42,0xff718fe9,0xffbd78c7,0xffffb5c7};p.setShader(new LinearGradient(0,box.top,0,box.bottom,colors[style],0xff172a42,Shader.TileMode.CLAMP));c.drawRect(box,p);p.setShader(null);}
  c.restore();
 }
}
