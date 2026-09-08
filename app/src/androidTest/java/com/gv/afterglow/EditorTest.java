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
        try{assertEquals(1024,result.getWidth());assertEquals(512,result.getHeight());assertEquals(0,Color.alpha(result.getPixel(0,0)));assertEquals(255,Color.alpha(result.getPixel(512,256)));assertTrue(new java.io.File(c.getFilesDir(),original).exists());}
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
            for(String face:ClockFaces.NAMES){AodCanvas v=new AodCanvas(context());v.layout(0,0,360,600);DesignLayer l=new DesignLayer("clock",face);l.y=.5f;l.size=.2f;v.setDesign(Collections.singletonList(l),true,null,null);Bitmap b=draw(v);int[] pixels=new int[360*600];b.getPixels(pixels,0,360,0,0,360,600);int lit=0;for(int color:pixels)if(color!=Color.BLACK)lit++;assertTrue(face+" must draw",lit>100);signatures.add(Arrays.hashCode(pixels));b.recycle();}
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
    private Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    private Bitmap draw(AodCanvas v){Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));return b;}
}
