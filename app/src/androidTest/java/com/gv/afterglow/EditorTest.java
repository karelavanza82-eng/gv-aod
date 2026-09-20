package com.gv.afterglow;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class EditorTest {
    @Test public void imageImportPreservesTransparencyAndBoundsMemory() throws Exception {
        Context c=context();Bitmap source=Bitmap.createBitmap(1600,800,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(source);Paint p=new Paint();p.setColor(Color.RED);canvas.drawRect(400,200,1200,600,p);
        String original=ImageAssets.save(c,source);source.recycle();
        String imported=ImageAssets.importImage(c,android.net.Uri.fromFile(new java.io.File(c.getFilesDir(),original)));
        Bitmap result=BitmapFactory.decodeFile(new java.io.File(c.getFilesDir(),imported).getPath());
        try{assertEquals(1024,result.getWidth());assertEquals(512,result.getHeight());assertEquals(0,Color.alpha(result.getPixel(0,0)));assertEquals(255,Color.alpha(result.getPixel(512,256)));assertTrue(ImageAssets.hasTransparency(c,imported));assertTrue(new java.io.File(c.getFilesDir(),original).exists());}
        finally{result.recycle();c.deleteFile(original);c.deleteFile(imported);}
    }
    @Test public void savedLayersKeepTransformsAndOldLayoutsStayCompatible() throws Exception {
        DesignLayer old=DesignLayer.from(new JSONObject("{\"type\":\"text\",\"text\":\"hello\",\"gradient\":true}"));
        assertEquals(0,old.rotation,0);assertFalse(old.flipHorizontal);assertTrue(old.animateGradient);
        old.rotation=-73;old.flipHorizontal=true;old.flipVertical=true;old.animateGradient=false;old.originalImage="layer-original.png";
        DesignLayer restored=DesignLayer.from(old.json());
        assertEquals(-73,restored.rotation,0);assertTrue(restored.flipHorizontal);assertTrue(restored.flipVertical);assertFalse(restored.animateGradient);assertTrue(restored.gradient);assertEquals(old.originalImage,restored.originalImage);
        DesignLayer largeImage=DesignLayer.from(new JSONObject("{\"type\":\"image\",\"size\":7.5}"));assertEquals(7.5f,largeImage.size,0);
        DesignLayer boundedText=DesignLayer.from(new JSONObject("{\"type\":\"text\",\"size\":7.5}"));assertEquals(.65f,boundedText.size,0);
    }
    @Test public void firstLetterRemainsFixedForEveryRotationAndFlip() {
        Paint p=new Paint();p.setTextSize(48);p.setTextAlign(Paint.Align.CENTER);
        float[] pivot=LayerGeometry.firstLetterCenter(p,"Hello",250,300);
        assertTrue(pivot[0]<250);
        for(int angle:new int[]{-180,-90,-37,0,45,90,180})for(int flips=0;flips<4;flips++) {
            DesignLayer l=new DesignLayer("text","Hello");l.rotation=angle;l.flipHorizontal=(flips&1)>0;l.flipVertical=(flips&2)>0;
            Matrix m=LayerGeometry.transform(l,pivot[0],pivot[1]);float[] fixed=pivot.clone();m.mapPoints(fixed);
            assertArrayEquals(pivot,fixed,.001f);
            float[] point={310,340},original=point.clone();m.mapPoints(point);Matrix inv=new Matrix();assertTrue(m.invert(inv));inv.mapPoints(point);assertArrayEquals(original,point,.001f);
        }
    }
    @Test public void gradientCanBeStaticOrAnimated() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            AodCanvas view=new AodCanvas(context());view.layout(0,0,500,900);
            DesignLayer l=new DesignLayer("text","Gradient");l.gradient=true;l.animateGradient=false;l.size=.15f;
            view.setDesign(Collections.singletonList(l),true,null,null);
            assertFalse(view.hasAnimatedLayers());Bitmap first=draw(view);SystemClock.sleep(80);Bitmap second=draw(view);assertTrue(first.sameAs(second));
            l.animateGradient=true;assertTrue(view.hasAnimatedLayers());Bitmap moving=draw(view);SystemClock.sleep(150);assertFalse(moving.sameAs(draw(view)));
            l.gradient=false;assertFalse(view.hasAnimatedLayers());
        });
    }
    @Test public void rotatedTextCanBeSelectedAtItsTransformedPosition() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            AodCanvas view=new AodCanvas(context());FrameLayout parent=new FrameLayout(context());parent.addView(view);view.layout(0,0,500,900);
            DesignLayer l=new DesignLayer("text","ABCD");l.size=.1f;l.rotation=90;
            view.setDesign(Collections.singletonList(l),true,null,null);draw(view);
            Paint p=new Paint();p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(50);p.setTextAlign(Paint.Align.CENTER);
            float x=l.x*500,y=l.y*900,baseline=y+20;
            float[] pivot=LayerGeometry.firstLetterCenter(p,l.text,x,baseline);
            float[] hit={x+p.measureText(l.text)*.3f,y};LayerGeometry.transform(l,pivot[0],pivot[1]).mapPoints(hit);
            view.onTouchEvent(MotionEvent.obtain(0,0,MotionEvent.ACTION_DOWN,hit[0],hit[1],0));assertSame(l,view.selected());
        });
    }
    @Test public void clockFacesProduceDistinctVisibleDesigns() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Set<Integer> signatures=new HashSet<>();
            for(String face:ClockFaces.NAMES){AodCanvas v=new AodCanvas(context());v.layout(0,0,360,600);DesignLayer l=new DesignLayer("clock",face);l.y=.5f;l.size=.2f;l.color=0xff35d0ba;v.setDesign(Collections.singletonList(l),true,null,null);Bitmap b=draw(v);int[] pixels=new int[360*600];b.getPixels(pixels,0,360,0,0,360,600);int lit=0,colored=0;for(int color:pixels){if(color!=Color.BLACK)lit++;if(color==l.color)colored++;}assertTrue(face+" must draw",lit>100);assertTrue(face+" must use the selected color",colored>10);signatures.add(Arrays.hashCode(pixels));b.recycle();}
            assertEquals(ClockFaces.NAMES.length,signatures.size());
        });
    }
    @Test public void gScreenRendersLiveChargingComposition() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            AodCanvas view=new AodCanvas(context());view.layout(0,0,360,800);
            view.setDesign(Collections.emptyList(),true,null,null);
            view.setTemplate(AodState.TEMPLATE_GSCREEN);
            view.setBatteryInfoForTest(new GScreenRenderer.BatteryInfo(53,21,57,"Fast charging"));
            Bitmap image=draw(view);int active=0,track=0;
            for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){
                int pixel=image.getPixel(x,y);
                if(Color.red(pixel)>200&&Color.blue(pixel)>200)active++;
                if(Color.red(pixel)>35&&Color.red(pixel)<100)track++;
            }
            assertTrue("hero text and active rail must be visible",active>1000);
            assertTrue("inactive charging rail must be visible",track>300);
            assertEquals(33,GScreenRenderer.BatteryInfo.estimateTimeToTarget(53,57,80));
            assertEquals("1h 5m",GScreenRenderer.formatMinutes(65));
            assertEquals("",GScreenRenderer.formatMinutes(-1));
            assertEquals(24.48f,GScreenRenderer.timeTextSize(360),.001f);
            assertTrue("percent must end before the charging rail",GScreenRenderer.percentRight(360)<360*.9f-360*.02f);
            image.recycle();
        });
    }
    @Test public void stackedClockUsesConfiguredThemeAndContent() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Bitmap image=Bitmap.createBitmap(360,800,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);Paint paint=new Paint();
            StackedClockRenderer.Settings settings=new StackedClockRenderer.Settings(0xffa2e5e2,0xff0c6277,100,-12,80,false,true,true,true,true);
            StackedClockRenderer.draw(canvas,360,800,paint,settings,new GScreenRenderer.BatteryInfo(72,10,25,"Fast charging"),1f);
            assertEquals(0xffa2e5e2,image.getPixel(5,5));int accent=0;
            for(int y=0;y<800;y++)for(int x=0;x<360;x++)if(image.getPixel(x,y)==0xff0c6277)accent++;
            assertTrue("clock, icons, and metadata must use the accent",accent>2500);
            assertTrue(StackedClockRenderer.footer(new GScreenRenderer.BatteryInfo(72,10,25,"Fast charging"),new Date()).contains("Full by"));
            image.recycle();
        });
    }
    @Test public void depthTemplateLayersSubjectAboveClockAndBackdrop() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Bitmap backdrop=Bitmap.createBitmap(360,800,Bitmap.Config.ARGB_8888);backdrop.eraseColor(0xffd06030);
            Bitmap subject=Bitmap.createBitmap(200,300,Bitmap.Config.ARGB_8888);Canvas subjectCanvas=new Canvas(subject);Paint subjectPaint=new Paint(Paint.ANTI_ALIAS_FLAG);subjectPaint.setColor(0xff1689d4);subjectCanvas.drawOval(new RectF(25,10,175,290),subjectPaint);
            Bitmap image=Bitmap.createBitmap(360,800,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);Paint paint=new Paint();
            DepthLockRenderer.Settings settings=new DepthLockRenderer.Settings(Color.WHITE,80,50,55,100,35,58,0,true,true,true);
            DepthLockRenderer.draw(canvas,360,800,paint,backdrop,subject,settings);
            int subjectPixels=0,clockPixels=0,dimmedBackdropPixels=0;
            for(int y=0;y<800;y++)for(int x=0;x<360;x++){
                int pixel=image.getPixel(x,y);
                if(Color.blue(pixel)>160&&Color.blue(pixel)>Color.red(pixel)*2)subjectPixels++;
                if(Color.red(pixel)>225&&Color.green(pixel)>225&&Color.blue(pixel)>225)clockPixels++;
                if(Color.red(pixel)>20&&Color.red(pixel)<160&&Color.green(pixel)<90)dimmedBackdropPixels++;
            }
            assertTrue("foreground subject must remain visibly above the composition",subjectPixels>10000);
            assertTrue("filled and outlined clock must remain visible around the subject",clockPixels>500);
            assertTrue("original photo must become a darkened backdrop",dimmedBackdropPixels>1000);
            image.recycle();subject.recycle();backdrop.recycle();
        });
    }
    @Test public void depthTemplatePlacesCutoutBetweenMinutesAndHours() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Bitmap subject=Bitmap.createBitmap(10,30,Bitmap.Config.ARGB_8888);subject.eraseColor(0xff1689d4);
            Bitmap image=Bitmap.createBitmap(360,800,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);Paint paint=new Paint();
            DepthLockRenderer.Settings settings=new DepthLockRenderer.Settings(Color.WHITE,100,50,50,100,35,58,0,true,false,false);
            DepthLockRenderer.draw(canvas,360,800,paint,null,subject,settings);
            int brightHourPixels=0,brightMinutePixels=0;
            for(int y=0;y<500;y++)for(int x=0;x<360;x++){
                int pixel=image.getPixel(x,y);
                if(Color.red(pixel)>225&&Color.green(pixel)>225&&Color.blue(pixel)>225){
                    if(x<180)brightHourPixels++;else brightMinutePixels++;
                }
            }
            assertTrue("front-most hour digits must remain visible above the cutout",brightHourPixels>100);
            assertEquals("back-most minute digits must be occluded by the cutout",0,brightMinutePixels);
            image.recycle();subject.recycle();
        });
    }
    @Test public void depthHeightKeepsWidthAndOffsetsRemainIndependent() {
        DepthLockRenderer.Settings base=depthSettings(100,0,0,0),tall=depthSettings(160,0,0,0);
        for(boolean hours:new boolean[]{true,false}) {
            Rect normal=digitBounds(base,hours),stretched=digitBounds(tall,hours);
            assertEquals("Height scaling must preserve left edge",normal.left,stretched.left);
            assertEquals("Height scaling must preserve right edge",normal.right,stretched.right);
            assertEquals(normal.height()*1.6f,stretched.height(),3f);
        }
        Rect hour=digitBounds(base,true),minute=digitBounds(base,false);
        Rect hourMoved=digitBounds(depthSettings(100,-10,15,0),true),minuteMoved=digitBounds(depthSettings(100,-10,15,0),false);
        assertEquals(hour.top-80,hourMoved.top);assertEquals(minute.top+120,minuteMoved.top);
        assertEquals(minute,digitBounds(depthSettings(100,20,0,0),false));
        assertEquals(hour,digitBounds(depthSettings(100,0,-20,0),true));
        assertEquals(hour.left-36,digitBounds(depthSettings(100,0,0,20),true).left);
        assertEquals(minute.left+36,digitBounds(depthSettings(100,0,0,20),false).left);
        assertEquals(hour.left+36,digitBounds(depthSettings(100,0,0,-20),true).left);
    }
    private DepthLockRenderer.Settings depthSettings(int height,int hour,int minute,int spacing){return new DepthLockRenderer.Settings(Color.WHITE,100,50,50,70,35,58,0,true,false,false,height,hour,minute,spacing);}
    private Rect digitBounds(DepthLockRenderer.Settings settings,boolean hours){
        Bitmap b=Bitmap.createBitmap(360,800,Bitmap.Config.ARGB_8888);
        DepthLockRenderer.drawDigits(new Canvas(b),360,800,new Paint(),"08",settings,hours);
        Rect bounds=new Rect(360,800,0,0);
        for(int y=0;y<800;y++)for(int x=0;x<360;x++)if(Color.alpha(b.getPixel(x,y))>20){bounds.left=Math.min(bounds.left,x);bounds.right=Math.max(bounds.right,x+1);bounds.top=Math.min(bounds.top,y);bounds.bottom=Math.max(bounds.bottom,y+1);}
        b.recycle();return bounds;
    }
    @Test public void depthCompositionPersistsAndDefaultsRemainCompatible(){
        android.content.SharedPreferences p=AodState.prefs(context());
        String[] keys={"depth_clock_height","depth_hour_offset","depth_minute_offset","depth_clock_spacing"};
        Map<String,?> original=p.getAll();
        try {
            android.content.SharedPreferences.Editor edit=p.edit();for(String key:keys)edit.remove(key);edit.commit();
            DepthLockRenderer.Settings defaults=DepthLockRenderer.Settings.read(context());assertEquals(100,defaults.clockHeight);assertEquals(0,defaults.hourOffset);assertEquals(0,defaults.minuteOffset);assertEquals(0,defaults.spacing);
            p.edit().putInt(keys[0],165).putInt(keys[1],-12).putInt(keys[2],9).putInt(keys[3],-8).commit();
            DepthLockRenderer.Settings saved=DepthLockRenderer.Settings.read(context());assertEquals(165,saved.clockHeight);assertEquals(-12,saved.hourOffset);assertEquals(9,saved.minuteOffset);assertEquals(-8,saved.spacing);
        } finally {android.content.SharedPreferences.Editor restore=p.edit();for(String key:keys){if(original.containsKey(key))restore.putInt(key,(Integer)original.get(key));else restore.remove(key);}restore.commit();}
    }
    @Test public void bikeFacesPersistAndRespectLayerBrightness() throws Exception {
        for(String face:ClockFaces.NAMES)if(ClockFaces.bikeStyle(face)>=0){
            DesignLayer layer=new DesignLayer("clock",face);layer.size=.23f;layer.color=0xffffad91;
            assertEquals(face,DesignLayer.from(layer.json()).text);
            RectF bounds=ClockFaces.bounds(face,200,140,100);assertEquals(new RectF(0,0,400,280),bounds);
            Bitmap bright=Bitmap.createBitmap(400,280,Bitmap.Config.ARGB_8888),dim=Bitmap.createBitmap(400,280,Bitmap.Config.ARGB_8888);
            Paint paint=new Paint();paint.setColor(layer.color);ClockFaces.draw(new Canvas(bright),face,200,140,100,paint);
            paint.setAlpha(60);ClockFaces.draw(new Canvas(dim),face,200,140,100,paint);
            int brightMax=0,dimMax=0;for(int y=0;y<280;y++)for(int x=0;x<400;x++){brightMax=Math.max(brightMax,Color.alpha(bright.getPixel(x,y)));dimMax=Math.max(dimMax,Color.alpha(dim.getPixel(x,y)));}
            assertEquals(255,brightMax);assertEquals(60,dimMax);bright.recycle();dim.recycle();
        }
    }
    @Test public void horizonFillEndpointsAndEveryMinuteIncrease() throws Exception {
        HorizonClock.load(context());assertEquals(.01f,HorizonClock.minuteFill(0),.00001f);assertEquals(1f,HorizonClock.minuteFill(59),.00001f);
        assertEquals(.01f,HorizonClock.hourFill(0),.00001f);assertEquals(1f,HorizonClock.hourFill(23),.00001f);
        int previous=-1;Set<Integer> signatures=new HashSet<>();
        for(int style=0;style<5;style++) {
            Bitmap full=Bitmap.createBitmap(400,540,Bitmap.Config.ARGB_8888);HorizonClock.row(new Canvas(full),new Paint(3),"08",new RectF(12,270,388,518),style,1f);
            int[] pixels=new int[400*540];full.getPixels(pixels,0,400,0,0,400,540);signatures.add(Arrays.hashCode(pixels));full.recycle();
        }
        assertEquals("Five distinct photo textures",5,signatures.size());
        for(int minute=0;minute<60;minute++){
            Bitmap b=Bitmap.createBitmap(400,540,Bitmap.Config.ARGB_8888);HorizonClock.row(new Canvas(b),new Paint(3),"08",new RectF(12,270,388,518),0,HorizonClock.minuteFill(minute));
            int filled=0,empty=0;for(int y=270;y<518;y++)for(int x=12;x<388;x++){int color=b.getPixel(x,y);if(color==0xff383a3f)empty++;else if(Color.alpha(color)>250)filled++;}
            assertTrue("Photo area must increase at minute "+minute,filled>previous);previous=filled;
            if(minute==0){assertTrue(filled>0);assertTrue(empty>filled);}if(minute==59)assertEquals(0,empty);b.recycle();
        }
        Bitmap sheet=Bitmap.createBitmap(1200,1080,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(sheet);Paint p=new Paint(3);p.setColor(Color.WHITE);Calendar now=Calendar.getInstance();now.set(Calendar.HOUR_OF_DAY,16);now.set(Calendar.MINUTE,45);
        for(int i=0;i<5;i++)HorizonClock.draw(c,200+(i%3)*400,270+(i/3)*540,200,p,i,now);
        try(java.io.FileOutputStream out=context().openFileOutput("horizon-verification.png",0)){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}sheet.recycle();
    }
    @Test public void batteryDesignsTrackEmptyHalfAndFull() throws Exception {
        Bitmap sheet=Bitmap.createBitmap(800,600,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(sheet);c.drawColor(Color.BLACK);Paint p=new Paint(3);p.setColor(0xff9ae7d5);Set<Integer> signatures=new HashSet<>();
        for(int style=1;style<=4;style++)for(int row=0;row<3;row++){
            Bitmap b=Bitmap.createBitmap(200,200,Bitmap.Config.ARGB_8888);BatteryFaces.draw(new Canvas(b),100,100,100,p,style,row*50);
            if(style==1)assertEquals(row==0?45:255,Color.alpha(b.getPixel(100,22)));
            int[] pixels=new int[40000];b.getPixels(pixels,0,200,0,0,200,200);signatures.add(Arrays.hashCode(pixels));c.drawBitmap(b,(style-1)*200,row*200,null);b.recycle();
            DesignLayer l=new DesignLayer("battery",BatteryFaces.NAMES[style]);l.size=.17f;assertEquals(l.text,DesignLayer.from(l.json()).text);assertEquals(.17f,DesignLayer.from(l.json()).size,.001f);
        }
        assertEquals("Every style and level is visually distinct",12,signatures.size());
        try(java.io.FileOutputStream out=context().openFileOutput("battery-verification.png",0)){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}sheet.recycle();
        DesignLayer clock=new DesignLayer("clock","Petal");clock.dateScale=145;assertEquals(145,DesignLayer.from(clock.json()).dateScale);
    }
    private Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    private Bitmap draw(AodCanvas v){Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));return b;}
}
