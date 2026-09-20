package com.gv.afterglow;

import android.content.Context;
import android.graphics.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Depth template: backdrop, minute digits, subject cutout, hour digits, then overlays. */
public final class DepthLockRenderer {
    private static final String[] FONTS={"sans-serif-condensed","sans-serif-black","sans-serif-condensed-light","monospace"};

    public static final class Settings {
        public final int clockColor,subjectScale,subjectX,subjectY,clockScale,clockY,backdropDim,font;
        public final int clockHeight,hourOffset,minuteOffset,spacing;
        public final boolean outline,showDate,showShortcuts;
        public Settings(int clockColor,int subjectScale,int subjectX,int subjectY,int clockScale,int clockY,int backdropDim,int font,boolean outline,boolean showDate,boolean showShortcuts){
            this(clockColor,subjectScale,subjectX,subjectY,clockScale,clockY,backdropDim,font,outline,showDate,showShortcuts,100,0,0,0);
        }
        public Settings(int clockColor,int subjectScale,int subjectX,int subjectY,int clockScale,int clockY,int backdropDim,int font,boolean outline,boolean showDate,boolean showShortcuts,int clockHeight,int hourOffset,int minuteOffset,int spacing){
            this.clockHeight=clockHeight;this.hourOffset=hourOffset;this.minuteOffset=minuteOffset;this.spacing=spacing;
            this.clockColor=clockColor;this.subjectScale=subjectScale;this.subjectX=subjectX;this.subjectY=subjectY;this.clockScale=clockScale;this.clockY=clockY;this.backdropDim=backdropDim;this.font=font;this.outline=outline;this.showDate=showDate;this.showShortcuts=showShortcuts;
        }
        public static Settings read(Context context){return new Settings(AodState.depthClockColor(context),AodState.depthSubjectScale(context),AodState.depthSubjectX(context),AodState.depthSubjectY(context),AodState.depthClockScale(context),AodState.depthClockY(context),AodState.depthBackdropDim(context),AodState.depthFont(context),AodState.depthOutline(context),AodState.depthDate(context),AodState.depthShortcuts(context),AodState.depthClockHeight(context),AodState.depthHourOffset(context),AodState.depthMinuteOffset(context),AodState.depthClockSpacing(context));}
        String font(){return FONTS[Math.max(0,Math.min(FONTS.length-1,font))];}
    }

    public static void draw(Canvas canvas,float width,float height,Paint paint,Bitmap background,Bitmap subject,Settings settings){
        draw(canvas,width,height,paint,background,subject,settings,1f);
    }
    public static void draw(Canvas canvas,float width,float height,Paint paint,Bitmap background,Bitmap subject,Settings settings,float dateScale){
        drawBackdrop(canvas,width,height,paint,background,settings.backdropDim);
        String time=new SimpleDateFormat("HHmm",Locale.getDefault()).format(new Date());

        // Minutes remain behind the cutout even when moved or stretched independently.
        drawDigits(canvas,width,height,paint,time.substring(2),settings,false);

        if(subject!=null){
            paint.reset();paint.setAntiAlias(true);paint.setFilterBitmap(true);
            float subjectWidth=width*settings.subjectScale/100f,subjectHeight=subjectWidth*subject.getHeight()/Math.max(1f,subject.getWidth());
            float cx=width*settings.subjectX/100f,cy=height*settings.subjectY/100f;
            RectF destination=new RectF(cx-subjectWidth/2,cy-subjectHeight/2,cx+subjectWidth/2,cy+subjectHeight/2);
            canvas.drawBitmap(subject,null,destination,paint);
        }else{
            paint.reset();paint.setAntiAlias(true);paint.setColor(settings.clockColor);paint.setAlpha(185);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));paint.setTextSize(width*.038f);canvas.drawText(background==null?"CHOOSE A PHOTO":"CREATE SUBJECT CUTOUT",width*.5f,height*.62f,paint);
        }

        // Hours are intentionally front-most, above both the minutes and the cutout.
        drawDigits(canvas,width,height,paint,time.substring(0,2),settings,true);

        paint.reset();paint.setAntiAlias(true);paint.setColor(settings.clockColor);
        if(settings.showDate){paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));paint.setTextSize(width*.033f*dateScale);canvas.drawText(new SimpleDateFormat("M/d  EEE",Locale.getDefault()).format(new Date()),width*.5f,height*.69f,paint);}
        if(settings.showShortcuts){drawShortcut(canvas,paint,width*.105f,height*.91f,width*.047f,false);drawShortcut(canvas,paint,width*.895f,height*.91f,width*.047f,true);}
    }

    // Height transforms are anchored at each digit group's center. X scale and advance widths stay fixed.
    static void drawDigits(Canvas canvas,float width,float height,Paint paint,String digits,Settings settings,boolean hours){
        float size=width*.60f*settings.clockScale/100f;
        float x=width*(hours?.27f-settings.spacing/200f:.73f+settings.spacing/200f);
        float y=height*(settings.clockY+(hours?settings.hourOffset:settings.minuteOffset))/100f;
        canvas.save();canvas.translate(x,y);canvas.scale(1,Math.max(.1f,settings.clockHeight/100f));
        paint.reset();paint.setAntiAlias(true);paint.setTypeface(Typeface.create(settings.font(),Typeface.BOLD));paint.setTextSize(size);paint.setTextScaleX(.84f);paint.setTextAlign(Paint.Align.CENTER);paint.setColor(settings.clockColor);
        paint.setAlpha(hours?255:42);canvas.drawText(digits,0,size*.35f,paint);
        if(!hours&&settings.outline){paint.setAlpha(225);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(2f,width*.009f));canvas.drawText(digits,0,size*.35f,paint);paint.setStyle(Paint.Style.FILL);}
        canvas.restore();
    }

    private static void drawBackdrop(Canvas canvas,float width,float height,Paint paint,Bitmap bitmap,int dimPercent){
        if(bitmap==null){paint.reset();paint.setShader(new RadialGradient(width*.55f,height*.25f,width*.9f,0xff123d31,0xff020706,Shader.TileMode.CLAMP));canvas.drawRect(0,0,width,height,paint);paint.setShader(null);return;}
        float sourceRatio=bitmap.getWidth()/(float)bitmap.getHeight(),targetRatio=width/height;Rect source;
        if(sourceRatio>targetRatio){int crop=Math.round(bitmap.getHeight()*targetRatio),left=(bitmap.getWidth()-crop)/2;source=new Rect(left,0,left+crop,bitmap.getHeight());}
        else{int crop=Math.round(bitmap.getWidth()/targetRatio),top=(bitmap.getHeight()-crop)/2;source=new Rect(0,top,bitmap.getWidth(),top+crop);}
        float light=Math.max(.15f,1-dimPercent/100f);ColorMatrix matrix=new ColorMatrix(new float[]{light,0,0,0,0,0,light,0,0,0,0,0,light,0,0,0,0,0,1,0});
        paint.reset();paint.setAntiAlias(true);paint.setFilterBitmap(true);paint.setColorFilter(new ColorMatrixColorFilter(matrix));canvas.drawBitmap(bitmap,source,new RectF(0,0,width,height),paint);paint.setColorFilter(null);
        paint.setShader(new RadialGradient(width*.5f,height*.35f,height*.75f,0x00000000,0xd9000000,Shader.TileMode.CLAMP));canvas.drawRect(0,0,width,height,paint);paint.setShader(null);
    }

    private static void drawShortcut(Canvas canvas,Paint paint,float x,float y,float radius,boolean camera){
        paint.setColor(0x45ffffff);paint.setStyle(Paint.Style.FILL);canvas.drawCircle(x,y,radius,paint);paint.setColor(0xddffffff);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1.5f,radius*.12f));
        if(camera){RectF body=new RectF(x-radius*.42f,y-radius*.25f,x+radius*.42f,y+radius*.32f);canvas.drawRoundRect(body,radius*.12f,radius*.12f,paint);canvas.drawCircle(x,y+radius*.03f,radius*.17f,paint);canvas.drawLine(x-radius*.2f,y-radius*.25f,x-radius*.1f,y-radius*.39f,paint);canvas.drawLine(x-radius*.1f,y-radius*.39f,x+radius*.15f,y-radius*.39f,paint);canvas.drawLine(x+radius*.15f,y-radius*.39f,x+radius*.25f,y-radius*.25f,paint);}
        else{paint.setStyle(Paint.Style.FILL);Path bolt=new Path();bolt.moveTo(x+radius*.08f,y-radius*.48f);bolt.lineTo(x-radius*.28f,y+radius*.03f);bolt.lineTo(x-radius*.02f,y+radius*.03f);bolt.lineTo(x-radius*.1f,y+radius*.48f);bolt.lineTo(x+radius*.3f,y-radius*.08f);bolt.lineTo(x+radius*.04f,y-radius*.08f);bolt.close();canvas.drawPath(bolt,paint);}
        paint.setStyle(Paint.Style.FILL);
    }

    private DepthLockRenderer(){}
}
